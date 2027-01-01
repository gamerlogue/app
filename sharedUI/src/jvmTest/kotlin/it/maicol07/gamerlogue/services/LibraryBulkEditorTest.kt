package it.maicol07.gamerlogue.services

import at.released.igdbclient.IgdbClient
import at.released.igdbclient.IgdbEndpoint
import at.released.igdbclient.IgdbResult
import at.released.igdbclient.IgdbWebhookApi
import at.released.igdbclient.apicalypse.ApicalypseQuery
import at.released.igdbclient.error.IgdbHttpErrorResponse
import at.released.igdbclient.model.Game
import at.released.igdbclient.model.GameResult
import at.released.igdbclient.model.Platform
import com.squareup.wire.Instant
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import it.maicol07.gamerlogue.core.ExceptionReporter
import it.maicol07.gamerlogue.core.LibraryChange
import it.maicol07.gamerlogue.core.LibraryChanges
import it.maicol07.gamerlogue.data.GameLibraryStatus
import it.maicol07.gamerlogue.data.IgdbLookup
import it.maicol07.gamerlogue.data.ProfileApi
import it.maicol07.gamerlogue.ui.defaultPreferences
import it.maicol07.gamerlogue.ui.views.bulk.BulkEditViewModel.ConfirmationReason
import it.maicol07.gamerlogue.ui.views.bulk.confirmationReason
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okio.Buffer
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.qualifier.named
import org.koin.dsl.module
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicInteger

private val Released = Instant.ofEpochSecond(1_000_000_000L, 0)
private val Games = listOf(
    Game(id = 1, name = "Reviewed", first_release_date = Released, platforms = listOf(Platform(id = 6), Platform(id = 48))),
    Game(id = 2, name = "New", first_release_date = Released),
    Game(id = 3, name = "Unreleased"),
    Game(id = 4, name = "Edition", first_release_date = Released, version_parent = Game(id = 2)),
    Game(id = 5, name = "Backlog", first_release_date = Released, platforms = listOf(Platform(id = 6))),
)

private class BulkFixtureIgdb : IgdbClient {
    override val webhookApi: IgdbWebhookApi get() = error("Unexpected webhook")

    override suspend fun <T : Any> execute(endpoint: IgdbEndpoint<T>, query: ApicalypseQuery): IgdbResult<T, IgdbHttpErrorResponse> =
        IgdbResult.Success(endpoint.resultParser(query, Buffer().write(GameResult.ADAPTER.encode(GameResult(games = Games)))))
}

/** A backend holding library entries by id, which refuses to write the ones in [failing]. */
private class FakeLibrary(private val failing: Set<String> = emptySet()) {
    val entries = ConcurrentHashMap(
        mapOf(
            "10" to entry(1, """"status":"COMPLETED","rating":80,"review":"Great","played_time":600,"platforms_ids":[6]"""),
            "50" to entry(5, """"status":"BACKLOG","platforms_ids":[6]"""),
        )
    )
    val writes = ConcurrentLinkedQueue<HttpMethod>()
    val batches = ConcurrentLinkedQueue<String>()
    var readable = true
    private val nextId = AtomicInteger(100)

    val client = HttpClient(
        MockEngine { request ->
            val headers = headersOf("Content-Type", "application/vnd.api+json")
            val id = request.url.segments.last()
            if (request.method == HttpMethod.Get) {
                val data = entries.map { (id, attributes) -> resource(id, attributes) }
                return@MockEngine respond(
                    """{"data":$data,"meta":{"totalItems":${data.size}}}""",
                    if (readable) HttpStatusCode.OK else HttpStatusCode.Forbidden,
                    headers,
                )
            }
            if (id in failing) return@MockEngine respond("""{"errors":[]}""", HttpStatusCode.UnprocessableEntity, headers)
            writes += request.method
            request.headers["X-Library-Import"]?.let(batches::add)
            if (request.method == HttpMethod.Delete) {
                entries.remove(id)
                return@MockEngine respond("", HttpStatusCode.NoContent)
            }
            val sent = Json.parseToJsonElement((request.body as TextContent).text)
                .jsonObject.getValue("data").jsonObject.getValue("attributes").jsonObject
            val savedId = if (request.method == HttpMethod.Post) "${nextId.incrementAndGet()}" else id
            val saved = JsonObject(entries[savedId].orEmpty() + sent)
            entries[savedId] = saved
            respond("""{"data":${resource(savedId, saved)}}""", HttpStatusCode.OK, headers)
        }
    )

    /** The attributes held for [gameId]. */
    fun of(gameId: Int): JsonObject? = entries.values.firstOrNull { it.getValue("game_id") == JsonPrimitive(gameId) }

    fun statusOf(gameId: Int): String? = of(gameId)?.getValue("status")?.jsonPrimitive?.content

    private fun resource(id: String, attributes: JsonObject) = """{"type":"LibraryEntry","id":"$id","attributes":$attributes}"""

    private companion object {
        fun entry(gameId: Int, attributes: String) = Json.parseToJsonElement(
            """{"game_id":$gameId,"owned":false,"editions_ids":[],"owned_platforms_ids":[],$attributes}"""
        ).jsonObject
    }
}

private suspend fun withEditor(library: FakeLibrary, changes: LibraryChanges = LibraryChanges(), test: suspend LibraryBulkEditor.() -> Unit) {
    startKoin {
        modules(
            module {
                single(named("JsonApiHttpClient")) { library.client }
                single { defaultPreferences() }
            }
        )
    }
    try {
        LibraryBulkEditor(IgdbLookup(BulkFixtureIgdb()), ProfileApi(), ExceptionReporter(), changes).test()
    } finally {
        stopKoin()
    }
}

class LibraryBulkEditorTest : StringSpec({
    "a status goes to released games only, once per base game, and undoing it puts everything back" {
        val library = FakeLibrary()
        val before = library.entries.toMap()
        withEditor(library) {
            val plan = plan(BulkEdit.SetStatus(GameLibraryStatus.PLAYING), listOf(1, 2, 3, 4)).shouldNotBeNull()
            plan.changes.map { it.gameId } shouldContainExactlyInAnyOrder listOf(1, 2)
            plan.losesReviews shouldBe true

            val report = apply(plan)
            report.done.size shouldBe 2
            report.unchanged shouldBe 2
            library.statusOf(1) shouldBe "PLAYING"
            library.statusOf(2) shouldBe "PLAYING"
            library.of(1)?.get("review")?.jsonPrimitive?.content shouldBe ""
            library.batches.toSet().size shouldBe 1

            report.canUndo shouldBe true
            undo(report)
            library.of(2).shouldBeNull()
            for (field in listOf("status", "rating", "review", "played_time")) library.of(1)?.get(field) shouldBe before.getValue("10")[field]
        }
    }

    "a bulk edit and its undo tell the new status of the games they changed, and of no other" {
        val changes = LibraryChanges()
        val sent = mutableListOf<LibraryChange>()
        withEditor(FakeLibrary(failing = setOf("50")), changes) {
            coroutineScope {
                val collector = launch(Dispatchers.Unconfined) { changes.changes.collect(sent::add) }
                val report = apply(plan(BulkEdit.SetStatus(GameLibraryStatus.PLAYING), listOf(1, 2, 5)).shouldNotBeNull())
                undo(report)
                collector.cancel()
            }
        }
        sent.map { it.statuses } shouldBe listOf(
            mapOf(1 to GameLibraryStatus.PLAYING, 2 to GameLibraryStatus.PLAYING),
            mapOf(1 to GameLibraryStatus.COMPLETED, 2 to null),
        )
    }

    "a failed write is left out of the report" {
        val library = FakeLibrary(failing = setOf("10"))
        withEditor(library) {
            val report = apply(plan(BulkEdit.SetStatus(GameLibraryStatus.ABANDONED), listOf(1, 5)).shouldNotBeNull())
            report.done.map { it.gameId } shouldBe listOf(5)
            report.unchanged shouldBe 1
            library.statusOf(1) shouldBe "COMPLETED"
        }
    }

    "nothing is written when the entries can't be read" {
        val library = FakeLibrary().apply { readable = false }
        withEditor(library) {
            plan(BulkEdit.SetStatus(GameLibraryStatus.BACKLOG), listOf(1, 2)).shouldBeNull()
            library.writes.shouldBeEmpty()
        }
    }

    "removing can be undone only when no review went with it" {
        val library = FakeLibrary()
        withEditor(library) {
            val report = apply(plan(BulkEdit.Remove, listOf(5)).shouldNotBeNull())
            library.of(5).shouldBeNull()
            report.canUndo shouldBe true
            undo(report)
            library.statusOf(5) shouldBe "BACKLOG"

            val reviewed = plan(BulkEdit.Remove, listOf(1)).shouldNotBeNull()
            confirmationReason(reviewed) { false } shouldBe ConfirmationReason.REMOVES_REVIEWS
            apply(reviewed).canUndo shouldBe false
        }
    }

    "platforms are added only where the game runs, and owning a one-platform game owns it there" {
        val library = FakeLibrary()
        withEditor(library) {
            val platforms = plan(BulkEdit.AddPlatforms(setOf(6, 48)), listOf(1, 2, 5)).shouldNotBeNull()
            platforms.changes.map { it.gameId to it.after?.platformsIds } shouldBe listOf(1 to listOf(6, 48))
            val owned = plan(BulkEdit.SetOwned(true), listOf(2, 5)).shouldNotBeNull()
            owned.changes.map { it.gameId to it.after?.ownedPlatformsIds } shouldBe listOf(5 to listOf(6))
        }
    }

    "a large move to the backlog asks only when it reaches a wishlist" {
        val changes = List(11) { BulkChange(null, null) }
        val plan = BulkPlan(BulkEdit.SetStatus(GameLibraryStatus.BACKLOG), changes, selected = 11)
        confirmationReason(plan) { true } shouldBe ConfirmationReason.FILLS_WISHLISTS
        confirmationReason(plan) { false }.shouldBeNull()
        confirmationReason(BulkPlan(plan.edit, changes.take(3), selected = 3)) { true }.shouldBeNull()
    }
})
