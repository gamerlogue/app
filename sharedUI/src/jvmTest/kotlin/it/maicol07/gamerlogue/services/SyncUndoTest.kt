package it.maicol07.gamerlogue.services

import at.released.igdbclient.IgdbClient
import at.released.igdbclient.IgdbEndpoint
import at.released.igdbclient.IgdbResult
import at.released.igdbclient.IgdbWebhookApi
import at.released.igdbclient.apicalypse.ApicalypseQuery
import at.released.igdbclient.error.IgdbHttpErrorResponse
import at.released.igdbclient.model.Game
import at.released.igdbclient.model.GameResult
import com.russhwolf.settings.MapSettings
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import it.maicol07.gamerlogue.core.AppPreferences
import it.maicol07.gamerlogue.core.ExceptionReporter
import it.maicol07.gamerlogue.core.LibraryChanges
import it.maicol07.gamerlogue.data.LibraryEntry
import it.maicol07.gamerlogue.data.ProfileApi
import it.maicol07.gamerlogue.extensions.detachedCopy
import it.maicol07.gamerlogue.services.connectors.BackloggeryConnector
import it.maicol07.gamerlogue.ui.components.SyncPhase
import it.maicol07.gamerlogue.ui.components.WebSession
import it.maicol07.gamerlogue.ui.defaultPreferences
import it.maicol07.gamerlogue.ui.views.library.GameLibraryStatus
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import okio.Buffer
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.qualifier.named
import org.koin.dsl.module

private val Service = ExternalService.BACKLOGGERY

private class UndoIgdb : IgdbClient {
    override val webhookApi: IgdbWebhookApi get() = error("No webhooks expected")
    override suspend fun <T : Any> execute(
        endpoint: IgdbEndpoint<T>,
        query: ApicalypseQuery,
    ): IgdbResult<T, IgdbHttpErrorResponse> {
        val buffer = Buffer()
        if (endpoint == IgdbEndpoint.GAME) {
            buffer.write(GameResult.ADAPTER.encode(GameResult(games = (1L..6L).map { Game(id = it, name = "Game $it") })))
        }
        return IgdbResult.Success(endpoint.resultParser(query, buffer))
    }
}

/** A tracker holding [games], as its script reads them; every write is confirmed and its script kept in [writes]. */
private class TrackerSession(private val games: String) : WebSession {
    val writes = mutableListOf<String>()
    override val currentUrl: String = "https://backloggery.com/"
    override suspend fun awaitLogin(connector: ServiceConnector) = Unit
    override fun reportProgress(done: Int, total: Int) = Unit
    override suspend fun run(step: WebStep): List<ExternalGameRef> {
        writes += step.script
        return (1..6).filter { "\"bg-$it\"" in step.script }.map { ExternalGameRef("bg-$it", gameId = it) }
    }

    override suspend fun <T> read(source: DataSource<T>, phase: SyncPhase): T = when (source) {
        is DataSource.Web -> source.parse(games)
        is DataSource.Api -> error("No API reads expected")
    }

    override suspend fun confirmPush(games: List<LibrarySync.OutgoingGame>) = games
}

private fun entry(game: Int, status: GameLibraryStatus, minutes: Int? = null) = LibraryEntry().apply {
    id = "$game"
    isPersisted = true
    gameId = game
    this.status = status
    owned = false
    playedTime = minutes
}

private fun undoOf(before: LibraryEntry?, after: LibraryEntry) = checkNotNull(EntryUndo.of(before, after))

private fun run(undo: RunUndo) = SyncRun(
    id = "run",
    service = Service,
    kind = SyncKind.LIBRARY,
    trigger = SyncTrigger.MANUAL,
    startedAt = 0,
    endedAt = 1,
    result = SyncResult.OK,
    undo = undo,
)

class SyncUndoTest : StringSpec({
    "restores only the fields still as the sync left them" {
        val before = entry(1, GameLibraryStatus.PLAYING)
        val after = before.detachedCopy(::LibraryEntry).apply {
            status = GameLibraryStatus.COMPLETED
            playedTime = 90
            platformsIds = listOf(6)
        }
        val undo = undoOf(before, after)
        // The user edited the play time since.
        val now = after.detachedCopy(::LibraryEntry).apply { playedTime = 120 }

        undo.restore(now) shouldBe true
        now.status shouldBe GameLibraryStatus.PLAYING
        now.playedTime shouldBe 120
        now.platformsIds shouldBe emptyList()
    }

    "two saves of a game in one run undo to the state before the first" {
        val journal = SyncJournal()
        val first = entry(1, GameLibraryStatus.PLAYING)
        val second = first.detachedCopy(::LibraryEntry).apply { status = GameLibraryStatus.COMPLETED }
        val third = second.detachedCopy(::LibraryEntry).apply { playedTime = 60 }
        journal.entrySaved(first, second)
        journal.entrySaved(second, third)

        journal.undo.entries.single().restore(third) shouldBe true
        third.status shouldBe GameLibraryStatus.PLAYING
        third.playedTime shouldBe null
    }

    "a save that changes nothing leaves nothing to undo" {
        val same = entry(1, GameLibraryStatus.PLAYING)
        EntryUndo.of(same, same.detachedCopy(::LibraryEntry)) shouldBe null
    }

    "only writes with a way back are undoable" {
        val playing = GameLibraryStatus.PLAYING
        val done = GameLibraryStatus.COMPLETED
        val written = listOf(
            StatusChange(1, "added", null, null, playing),
            StatusChange(2, "changed", "b", playing, done),
            StatusChange(3, "play time", "c", playing, playing, playedMinutes = 5),
        )
        undoable(written, emptyMap(), canRemove = true).map { it.gameId } shouldBe listOf(1, 2)
        undoable(written, emptyMap(), canRemove = false).map { it.gameId } shouldBe listOf(2)
    }

    "a failed undo stays to try again and a settled one is marked" {
        val history = SyncHistory(testSyncStorage())
        val undo = RunUndo(sent = listOf(SentUndo(1, "One"), SentUndo(2, "Two"), SentUndo(3, "Three")))
        history.add(run(undo))
        history.settleUndo("run", sent = mapOf(1 to UndoResult.DONE, 2 to UndoResult.FAILED, 3 to UndoResult.CHANGED))
        val stored = history.runs.first().single()
        stored.undo.sent.map { it.gameId } shouldBe listOf(2)
        stored.undone shouldBe setOf(1)
    }

    "an ignored game keeps its name and can be asked about again" {
        val history = SyncHistory(testSyncStorage())
        history.add(run(RunUndo()).copy(toConfirm = listOf(PendingMatch("bg-1", "Some game"))))
        history.settleMatch(Service, "bg-1", ignore = true)
        history.ignored(Service).first() shouldBe mapOf("bg-1" to "Some game")
        history.unignore(Service, "bg-1")
        history.ignored(Service).first() shouldBe emptyMap()
    }

    "undoing a run takes back both sides, but for what changed since" {
        val requests = mutableListOf<Pair<HttpMethod, String>>()
        val playing = GameLibraryStatus.PLAYING
        val done = GameLibraryStatus.COMPLETED
        // 1 and 2: created by the sync, 2 finished since; 3 updated by it; 4 and 5: sent to the tracker.
        val library = listOf(1 to playing, 2 to done, 3 to done, 4 to playing, 5 to done)
        val client = HttpClient(
            MockEngine { request ->
                if (request.method == HttpMethod.Get) {
                    val data = library.joinToString(",") { (id, status) ->
                        """{"type":"LibraryEntry","id":"$id","attributes":{"game_id":$id,"status":"$status","owned":false}}"""
                    }
                    respond(
                        """{"data":[$data],"meta":{"totalItems":${library.size}}}""",
                        headers = headersOf("Content-Type", "application/vnd.api+json"),
                    )
                } else {
                    val attributes = (request.body as? TextContent)?.text?.let { text ->
                        val data = Json.parseToJsonElement(text).jsonObject.getValue("data").jsonObject
                        data.getValue("attributes").toString()
                    }
                    requests += request.method to (request.url.encodedPath.substringAfterLast('/') + attributes.orEmpty())
                    respond("", HttpStatusCode.NoContent)
                }
            },
        )
        val settings = MapSettings()
        startKoin {
            modules(
                module {
                    single(named("JsonApiHttpClient")) { client }
                    single { AppPreferences(settings) }
                },
            )
        }
        try {
            val reporter = ExceptionReporter()
            val changes = LibraryChanges()
            val matcher = GameMatcher(UndoIgdb(), reporter, MatchMemory(testSyncStorage()))
            val wishlist = WishlistSyncState(testSyncStorage())
            val librarySync = LibrarySync(matcher, reporter, changes, ProfileApi(), wishlist, defaultPreferences())
            val tracker = TrackerSync(testSyncStorage(), matcher, librarySync)
            val reviews = ReviewSyncState(testSyncStorage())
            val connectors = mapOf<ExternalService, ServiceConnector>(Service to BackloggeryConnector())
            val runner = SyncRunner(connectors, settings, librarySync, tracker, matcher, reviews)
            val history = SyncHistory(testSyncStorage())
            val session = TrackerSession(
                """[{"uid":"bg-4","gameId":4,"status":"PLAYING"},{"uid":"bg-5","gameId":5,"status":"COMPLETED"}]""",
            )
            val host = object : BackgroundWebHost {
                override suspend fun <T> withSession(block: suspend (WebSession) -> T): T = block(session)
            }
            val coordinator = SyncCoordinator(settings, runner, history, host, changes, signedOutAccountSettings())
            val undoer = SyncUndoer(
                connectors, coordinator, runner, librarySync, tracker, reviews, matcher, history, ProfileApi(), reporter, changes,
            )
            val undo = RunUndo(
                entries = listOf(
                    undoOf(null, entry(1, playing)),
                    undoOf(null, entry(2, playing)),
                    undoOf(entry(3, playing), entry(3, done)),
                ),
                sent = listOf(SentUndo(4, "Added", null, playing), SentUndo(5, "Changed", playing, done)),
            )
            val recorded = history.add(run(undo))

            // One game first, then the rest.
            undoer.undo(recorded, gameId = 3) shouldBe UndoReport(changed = 0, failed = 0)
            requests shouldBe listOf(HttpMethod.Patch to """3{"status":"PLAYING"}""")
            session.writes shouldBe emptyList()

            undoer.undo(recorded, gameId = null) shouldBe UndoReport(changed = 1, failed = 0)
            requests.drop(1) shouldBe listOf(HttpMethod.Delete to "1")
            session.writes.size shouldBe 2
            val stored = history.runs.first().single()
            stored.undone shouldContainExactlyInAnyOrder setOf(1, 3, 4, 5)
            stored.undo shouldBe RunUndo()
            reporter.state.value shouldBe null
        } finally {
            stopKoin()
            client.close()
        }
    }

    "a forgotten match is asked for again, and a tracker's old game counts as removed there" {
        val matcher = GameMatcher(UndoIgdb(), ExceptionReporter(), MatchMemory(testSyncStorage()))
        val wishlist = WishlistSyncState(testSyncStorage())
        val librarySync =
            LibrarySync(matcher, ExceptionReporter(), LibraryChanges(), ProfileApi(), wishlist, defaultPreferences())
        val tracker = TrackerSync(testSyncStorage(), matcher, librarySync)
        val playing = GameLibraryStatus.PLAYING
        tracker.record(Service, mapOf(1 to SyncedGame("bg-1", playing), 2 to SyncedGame("bg-2", playing)))
        tracker.unlink(Service, "bg-1")
        tracker.matches(Service).first() shouldBe mapOf("bg-2" to 2)
        // Matched to 3 now: 1, still in the library, isn't sent to the tracker as a new game.
        val remote = mapOf(3 to ExternalGameRef("bg-1", status = playing), 2 to ExternalGameRef("bg-2", status = playing))
        val plan = planSync(mapOf(1 to playing, 2 to playing), remote, tracker.base(Service), setOf(playing))
        plan.changes.map { it.gameId to it.winner } shouldBe listOf(3 to SyncSide.REMOTE)
        plan.removedOnOneSide shouldBe setOf(1)

        tracker.record(ExternalService.STEAM, mapOf(1 to SyncedGame("10", playing)))
        tracker.unlink(ExternalService.STEAM, "10")
        tracker.base(ExternalService.STEAM) shouldBe emptyMap()
    }
})
