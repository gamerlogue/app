package it.maicol07.gamerlogue.ui.views.userlist

import at.released.igdbclient.IgdbClient
import at.released.igdbclient.IgdbEndpoint
import at.released.igdbclient.IgdbResult
import at.released.igdbclient.IgdbWebhookApi
import at.released.igdbclient.apicalypse.ApicalypseQuery
import at.released.igdbclient.error.IgdbHttpErrorResponse
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpMethod
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import it.maicol07.gamerlogue.auth.AuthTokenProvider
import it.maicol07.gamerlogue.core.ExceptionReporter
import it.maicol07.gamerlogue.data.IgdbLookup
import it.maicol07.gamerlogue.data.ProfileApi
import it.maicol07.gamerlogue.services.TestSession
import it.maicol07.gamerlogue.ui.defaultPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okio.Buffer
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.qualifier.named
import org.koin.dsl.module

private object NoGamesIgdb : IgdbClient {
    override val webhookApi: IgdbWebhookApi get() = error("Unexpected webhook")

    override suspend fun <T : Any> execute(endpoint: IgdbEndpoint<T>, query: ApicalypseQuery): IgdbResult<T, IgdbHttpErrorResponse> =
        IgdbResult.Success(endpoint.resultParser(query, Buffer()))
}

/** A tier list (S, A) holding games 1 (S), 2 (A) and 3 (unranked) as items 11, 12 and 13; keeps the orders sent. */
private fun tierListClient(orders: MutableList<String>) = HttpClient(
    MockEngine { request ->
        val path = request.url.encodedPath
        val body = when {
            request.method == HttpMethod.Post -> {
                orders += (request.body as TextContent).text
                "{}"
            }
            "list_items" in path ->
                """
                {"data":[
                  {"type":"ListItem","id":"11","attributes":{"list_id":7,"game_id":1,"position":0,"tier":"s","note":null}},
                  {"type":"ListItem","id":"12","attributes":{"list_id":7,"game_id":2,"position":1,"tier":"a","note":null}},
                  {"type":"ListItem","id":"13","attributes":{"list_id":7,"game_id":3,"position":2,"tier":null,"note":null}}
                ],"meta":{"totalItems":3}}
                """.trimIndent()
            else ->
                """
                {"data":{"type":"List","id":"7","attributes":{"name":"Tiers","user_id":"9","is_ranked":false,"tiers":[
                  {"id":"s","label":"S","color":"#FF7F7F"},{"id":"a","label":"A","color":"#FFBF7F"}]}}}
                """.trimIndent()
        }
        respond(body, headers = headersOf("Content-Type", "application/vnd.api+json"))
    }
)

@OptIn(ExperimentalCoroutinesApi::class)
class UserListArrangementTest : StringSpec({
    "several games change tier together, at its end, and go back where they were" {
        runTest {
            Dispatchers.setMain(StandardTestDispatcher(testScheduler))
            val orders = mutableListOf<String>()
            startKoin {
                modules(
                    module {
                        single(named("JsonApiHttpClient")) { tierListClient(orders) }
                        single { defaultPreferences() }
                        single { ExceptionReporter() }
                        single { ProfileApi() }
                        single { IgdbLookup(NoGamesIgdb) }
                        single<AuthTokenProvider> { TestSession("9") }
                    }
                )
            }
            try {
                val viewModel = UserListDetailViewModel("7")
                viewModel.load().join()
                viewModel.uiState.value.isOwner shouldBe true

                val before = viewModel.setTier(listOf(3, 1), "a")
                viewModel.uiState.first { !it.reordering }
                testScheduler.advanceUntilIdle()
                viewModel.uiState.first { !it.reordering }
                viewModel.uiState.value.items.map { it.gameId } shouldBe listOf(2, 1, 3)

                viewModel.arrange(before)
                testScheduler.advanceUntilIdle()
                viewModel.uiState.first { !it.reordering && orders.size == 2 }
                orders shouldBe listOf(
                    """{"ids":[12,11,13],"tiers":["a","a","a"]}""",
                    """{"ids":[11,12,13],"tiers":["s","a",null]}""",
                )
            } finally {
                stopKoin()
                Dispatchers.resetMain()
            }
        }
    }
})
