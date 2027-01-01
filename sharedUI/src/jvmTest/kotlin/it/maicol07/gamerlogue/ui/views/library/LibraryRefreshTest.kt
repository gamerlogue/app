package it.maicol07.gamerlogue.ui.views.library

import at.released.igdbclient.IgdbClient
import at.released.igdbclient.IgdbEndpoint
import at.released.igdbclient.IgdbResult
import at.released.igdbclient.IgdbWebhookApi
import at.released.igdbclient.apicalypse.ApicalypseQuery
import at.released.igdbclient.error.IgdbHttpErrorResponse
import at.released.igdbclient.model.Game
import at.released.igdbclient.model.GameResult
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import it.maicol07.gamerlogue.auth.AuthTokenProvider
import it.maicol07.gamerlogue.core.ExceptionReporter
import it.maicol07.gamerlogue.core.LibraryChange
import it.maicol07.gamerlogue.core.LibraryChanges
import it.maicol07.gamerlogue.data.GameLibraryStatus
import it.maicol07.gamerlogue.services.LibraryStatuses
import it.maicol07.gamerlogue.ui.defaultPreferences
import it.maicol07.gamerlogue.ui.views.list.GameListFilterState
import it.maicol07.gamerlogue.ui.views.list.GameListViewModel
import it.maicol07.gamerlogue.ui.views.list.LibraryFilterState
import it.maicol07.gamerlogue.ui.views.list.LibrarySortField
import it.maicol07.gamerlogue.ui.views.list.SortDirection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import okio.Buffer
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.qualifier.named
import org.koin.dsl.module
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration.Companion.seconds

/** Knows every game, and gives the ones whose id is asked for. */
private object AnyGameIgdb : IgdbClient {
    override val webhookApi: IgdbWebhookApi get() = error("Unexpected webhook")

    override suspend fun <T : Any> execute(endpoint: IgdbEndpoint<T>, query: ApicalypseQuery): IgdbResult<T, IgdbHttpErrorResponse> {
        val ids = query.toString().substringAfter("where").substringAfter('(').substringBefore(')').split(',')
        val games = GameResult(games = ids.map { Game(id = it.trim().toLong(), name = "Game $it") })
        return IgdbResult.Success(endpoint.resultParser(query, Buffer().write(GameResult.ADAPTER.encode(games))))
    }
}

private class FakeAuth : AuthTokenProvider() {
    init {
        restore()
    }

    override fun loadPersistedSession() = PersistedSession("access", "refresh", "1", Long.MAX_VALUE, Long.MAX_VALUE)
    override fun savePersistedSession(persisted: PersistedSession) = Unit
}

/** The screens that list the library stay alive while an entry changes from a menu on them, or from another screen. */
@OptIn(ExperimentalCoroutinesApi::class)
class LibraryRefreshTest : StringSpec({
    val statuses = ConcurrentHashMap<Int, GameLibraryStatus>()
    val changes = LibraryChanges()

    @Suppress("CanBeVal")
    var readable = true
    // Gives the entries whose status is among the values asked for.
    val client = HttpClient(
        MockEngine { request ->
            val asked = request.url.parameters.entries().flatMap { it.value }.flatMap { it.split(",") }
            val anyStatus = GameLibraryStatus.entries.none { it.name in asked }
            val data = statuses.filterValues { anyStatus || it.name in asked }.keys.sorted().map {
                """{"type":"LibraryEntry","id":"$it","attributes":{"game_id":$it,"status":"${statuses[it]}","owned":false,""" +
                    """"editions_ids":[],"platforms_ids":[],"owned_platforms_ids":[]}}"""
            }
            respond(
                """{"data":$data,"meta":{"totalItems":${data.size}}}""",
                if (readable) HttpStatusCode.OK else HttpStatusCode.Forbidden,
                headersOf("Content-Type", "application/vnd.api+json"),
            )
        }
    )

    beforeTest {
        readable = true
        statuses.putAll((1..3).associateWith { GameLibraryStatus.BACKLOG })
        Dispatchers.setMain(Dispatchers.Unconfined)
        startKoin {
            modules(
                module {
                    single(named("JsonApiHttpClient")) { client }
                    single { defaultPreferences() }
                    single { ExceptionReporter() }
                    single { changes }
                    single<IgdbClient> { AnyGameIgdb }
                }
            )
        }
    }
    afterTest {
        stopKoin()
        Dispatchers.resetMain()
    }

    "a game leaves its section's list once its status changes" {
        val viewModel = GameListViewModel(null, null, null, GameLibraryStatus.BACKLOG, null)
        suspend fun shows(vararg ids: Long) = withTimeout(5.seconds) {
            viewModel.uiState.first { !it.loading && it.games.map(Game::id) == ids.toList() }
        }
        shows(1, 2, 3)

        statuses[2] = GameLibraryStatus.PLAYING
        changes.notifyChanged(LibraryChange.Saved(2, GameLibraryStatus.PLAYING))
        shows(1, 3).libraryEntries.keys shouldBe setOf(1L, 3L)

        statuses[2] = GameLibraryStatus.BACKLOG
        changes.notifyChanged(LibraryChange.Saved(2, GameLibraryStatus.BACKLOG))
        shows(1, 2, 3)

        // A failed refresh leaves the list as it was.
        readable = false
        changes.notifyChanged(LibraryChange.Other)
        shows(1, 2, 3)
    }

    "the library can be sorted by what only IGDB knows" {
        val viewModel = GameListViewModel(null, null, null, GameLibraryStatus.BACKLOG, null)
        withTimeout(5.seconds) { viewModel.uiState.first { !it.loading && it.games.size == 3 } }

        viewModel.updateFilter(
            GameListFilterState(library = LibraryFilterState(LibrarySortField.GAME_NAME, SortDirection.DESC))
        )

        withTimeout(5.seconds) { viewModel.uiState.first { !it.loading && it.games.map(Game::id) == listOf(3L, 2L, 1L) } }
    }

    "the statuses on the covers follow the library, and go at sign-out" {
        val auth = FakeAuth()
        val statusesShown = LibraryStatuses(auth, changes, ExceptionReporter()).statuses
        suspend fun shows(vararg expected: Pair<Int, GameLibraryStatus?>) =
            withTimeout(5.seconds) { statusesShown.first { it == expected.toMap() } }
        val backlog = GameLibraryStatus.BACKLOG
        shows(1 to backlog, 2 to backlog, 3 to backlog)

        // Each change says what it did: nothing is read again.
        readable = false
        changes.notifyChanged(LibraryChange.Saved(2, GameLibraryStatus.PLAYING))
        shows(1 to backlog, 2 to GameLibraryStatus.PLAYING, 3 to backlog)
        changes.notifyChanged(LibraryChange.Removed(1, restorable = null))
        shows(1 to null, 2 to GameLibraryStatus.PLAYING, 3 to backlog)

        // Unless it can't.
        readable = true
        changes.notifyChanged(LibraryChange.Other)
        shows(1 to backlog, 2 to backlog, 3 to backlog)

        auth.clearSession()
        shows()
    }

    "the library previews move a game to its new status" {
        val viewModel = LibraryViewModel()
        suspend fun shows(status: GameLibraryStatus, vararg ids: Long) = withTimeout(5.seconds) {
            viewModel.uiState.first { state ->
                state.sections.getValue(status).let { !it.loading && it.entries.keys.map(Game::id) == ids.toList() }
            }
        }
        viewModel.loadPreviews()
        shows(GameLibraryStatus.BACKLOG, 1, 2, 3)

        statuses[2] = GameLibraryStatus.PLAYING
        changes.notifyChanged(LibraryChange.Saved(2, GameLibraryStatus.PLAYING))

        shows(GameLibraryStatus.BACKLOG, 1, 3)
        shows(GameLibraryStatus.PLAYING, 2)
    }
})
