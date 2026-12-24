package it.maicol07.gamerlogue.services

import at.released.igdbclient.IgdbClient
import at.released.igdbclient.IgdbEndpoint
import at.released.igdbclient.IgdbResult
import at.released.igdbclient.IgdbWebhookApi
import at.released.igdbclient.apicalypse.ApicalypseQuery
import at.released.igdbclient.error.IgdbHttpErrorResponse
import at.released.igdbclient.model.ExternalGame
import at.released.igdbclient.model.ExternalGameResult
import at.released.igdbclient.model.Game
import at.released.igdbclient.model.GameResult
import at.released.igdbclient.model.GameTimeToBeat
import at.released.igdbclient.model.GameTimeToBeatResult
import at.released.igdbclient.model.GameType
import at.released.igdbclient.model.Platform
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.core.ExceptionReporter
import it.maicol07.gamerlogue.services.connectors.SteamConnector
import okio.Buffer

private const val BUNDLE = 100L

/** App 10 is a bundle of games 1 and 2, the second taking three times as long; game 3 is its DLC. */
internal class BundleFixtureIgdb : IgdbClient {
    override val webhookApi: IgdbWebhookApi get() = error("Unexpected webhook")
    private val bundle = Game(id = BUNDLE, game_type = GameType(id = 3))
    private val games = listOf(
        Game(
            id = 1,
            name = "One",
            game_type = GameType(id = 0),
            bundles = listOf(Game(id = BUNDLE)),
            platforms = listOf(Platform(id = 6), Platform(id = 3)),
        ),
        Game(id = 2, name = "Two", game_type = GameType(id = 9), bundles = listOf(Game(id = BUNDLE))),
        Game(id = 3, name = "Two: DLC", game_type = GameType(id = 1), bundles = listOf(Game(id = BUNDLE))),
    )
    private val times = listOf(GameTimeToBeat(game_id = 1, normally = 10), GameTimeToBeat(game_id = 2, normally = 30))
    private val apps = listOf(ExternalGame(url = "https://store.steampowered.com/app/10", game = bundle))

    override suspend fun <T : Any> execute(
        endpoint: IgdbEndpoint<T>,
        query: ApicalypseQuery,
    ): IgdbResult<T, IgdbHttpErrorResponse> {
        val bytes = when (endpoint) {
            IgdbEndpoint.EXTERNAL_GAME -> ExternalGameResult.ADAPTER.encode(ExternalGameResult(externalgames = apps))
            IgdbEndpoint.GAME_TIME_TO_BEAT -> GameTimeToBeatResult.ADAPTER.encode(GameTimeToBeatResult(gametimetobeats = times))
            else -> GameResult.ADAPTER.encode(GameResult(games = games))
        }
        return IgdbResult.Success(endpoint.resultParser(query, Buffer().write(bytes)))
    }
}

class BundleSplitTest : StringSpec({
    "a store bundle matches each of its games, with its play time shared out by how long they take" {
        val matcher = GameMatcher(BundleFixtureIgdb(), ExceptionReporter(), MatchMemory(testSyncStorage()))
        val ref = ExternalGameRef("10", "Pack", playedMinutes = 100, review = "Both great")
        val matches = matcher.match(SteamConnector(), listOf(ref))
        matches.map { it.game?.name } shouldContainExactly listOf("One", "Two")
        matches.all { it.confident && it.ref.bundleUid == "10" && it.ref.review == null } shouldBe true
        matches.map { it.ref.playedMinutes } shouldContainExactly listOf(25, 75)
        matches.map { it.ref.gameId } shouldContainExactly listOf(1, 2)
    }

    "a pick the user made for one game of the bundle, or for the whole of it, is kept" {
        val memory = MatchMemory(testSyncStorage())
        memory.remember(ExternalService.STEAM, mapOf("10#2" to 1))
        val matcher = GameMatcher(BundleFixtureIgdb(), ExceptionReporter(), memory)
        matcher.match(SteamConnector(), listOf(ExternalGameRef("10"))).map { it.game?.id } shouldContainExactly listOf(1L, 1L)
        memory.remember(ExternalService.STEAM, mapOf("10" to 2))
        matcher.match(SteamConnector(), listOf(ExternalGameRef("10"))).map { it.game?.id } shouldContainExactly listOf(2L)
    }

    "shares add up to the total, an unknown length counting as the average" {
        splitMinutes(100, listOf(null, null, null)).sum() shouldBe 100
        splitMinutes(90, listOf(10, 20, null)) shouldContainExactly listOf(20, 40, 30)
        splitMinutes(0, listOf(5, 5)) shouldContainExactly listOf(0, 0)
    }
})
