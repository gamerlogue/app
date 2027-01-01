package it.maicol07.gamerlogue.services

import at.released.igdbclient.model.Game
import at.released.igdbclient.model.Platform
import at.released.igdbclient.model.PlatformFamily
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.ktor.client.HttpClient
import it.maicol07.gamerlogue.data.GameLibraryStatus
import it.maicol07.gamerlogue.data.LibraryEntry
import it.maicol07.gamerlogue.services.connectors.BackloggdConnector
import it.maicol07.gamerlogue.services.connectors.SteamConnector
import it.maicol07.gamerlogue.services.connectors.XboxConnector

private const val PC = 6
private const val XBOX = 169

private val game = Game(
    id = 1,
    platforms = listOf(Platform(id = PC.toLong()), Platform(id = XBOX.toLong(), platform_family = PlatformFamily(id = 2))),
)

private fun entry(vararg platforms: Int, owned: Boolean = false) = LibraryEntry().apply {
    gameId = 1
    status = GameLibraryStatus.BACKLOG
    this.owned = owned
    platformsIds = platforms.toList()
}

private fun outgoing(wanted: Boolean) = LibrarySync.OutgoingGame(1, "1", "Game", null, null, wanted = wanted)

class WishlistWantedPlatformTest : StringSpec({
    val steam = SteamConnector()
    val xbox = XboxConnector(XboxApi(HttpClient()))

    fun additions(entry: LibraryEntry, placed: Set<Int> = emptySet()) =
        wantedPlatformAdditions(xbox, listOf(game), listOf(entry), placed) { listOf(XBOX) }

    "a game is wanted only on the stores of its chosen platforms" {
        steam.wants(game, listOf(PC)) shouldBe true
        xbox.wants(game, listOf(PC)) shouldBe false
    }

    "no chosen platform, a tracker or an unknown release rules nothing out" {
        xbox.wants(game, emptyList()) shouldBe true
        BackloggdConnector().wants(game, listOf(PC)) shouldBe true
        xbox.wants(Game(id = 1), listOf(PC)) shouldBe true
    }

    "a game added on a store gains its platform, unless the user took it off" {
        additions(entry(PC)) shouldBe mapOf(1 to listOf(PC, XBOX))
        additions(entry(PC), placed = setOf(1)) shouldBe emptyMap()
        additions(entry(XBOX)) shouldBe emptyMap()
        additions(entry()) shouldBe emptyMap()
        additions(entry(PC, owned = true)) shouldBe emptyMap()
    }

    "a game no longer wanted stays placed until it leaves the store, then is forgotten" {
        val state = WishlistSyncState(testSyncStorage())
        val entries = listOf(entry(PC))
        val service = xbox.service
        state.record(service, setOf(1), entries, listOf(outgoing(wanted = true)))
        state.placed(service) shouldBe setOf(1)
        state.record(service, setOf(1), entries, listOf(outgoing(wanted = false)))
        state.placed(service) shouldBe setOf(1)
        state.base(service) shouldBe setOf(1)
        state.record(service, emptySet(), entries, listOf(outgoing(wanted = false)))
        state.placed(service) shouldBe emptySet()
        state.base(service) shouldBe emptySet()
    }
})
