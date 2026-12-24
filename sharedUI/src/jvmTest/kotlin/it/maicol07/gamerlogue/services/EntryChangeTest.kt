package it.maicol07.gamerlogue.services

import at.released.igdbclient.model.Game
import at.released.igdbclient.model.Platform
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.data.LibraryEntry
import it.maicol07.gamerlogue.services.connectors.SteamConnector
import it.maicol07.gamerlogue.ui.views.library.GameLibraryStatus

private const val WINDOWS = 6

private fun entry(block: LibraryEntry.() -> Unit = {}) = LibraryEntry().apply {
    gameId = 1
    status = GameLibraryStatus.COMPLETED
    owned = true
    ownedOn = listOf("STEAM")
    playedTime = 100
    block()
}

class EntryChangeTest : StringSpec({
    val steam = SteamConnector()
    val game = Game(id = 1, name = "Game", platforms = listOf(Platform(id = WINDOWS.toLong())))
    val ref = ExternalGameRef("10", "Game", playedMinutes = 100)

    "an entry already owned on the service has nothing to update" {
        entryChanges(entry(), game, ref, steam, asOwned = true, listOf(WINDOWS)).shouldBeEmpty()
    }

    "a game known from elsewhere becomes owned, with the store's platforms" {
        val known = entry {
            owned = false
            ownedOn = emptyList()
        }
        entryChanges(known, game, ref, steam, asOwned = true, listOf(WINDOWS)) shouldBe listOf(
            EntryChange.Owned(null, ExternalService.STEAM),
            EntryChange.OwnedPlatforms(emptyList(), listOf(WINDOWS)),
            EntryChange.Platforms(listOf(WINDOWS)),
        )
        // Only an owned import writes the ownership.
        entryChanges(known, game, ref, steam, asOwned = false, listOf(WINDOWS)).shouldBeEmpty()
    }

    "a higher play time alone doesn't save the entry itself" {
        val changes = entryChanges(entry(), game, ref.copy(playedMinutes = 150), steam, asOwned = true, listOf(WINDOWS))
        changes shouldBe listOf(EntryChange.PlayedTime(100, 150))
        changes.any { it.savesEntry } shouldBe false
    }

    "an edition the entry lacks is a change" {
        val edition = Game(id = 5, name = "Game GOTY", version_parent = game)
        entryChanges(entry(), edition, ref, steam, asOwned = true, emptyList()) shouldBe listOf(EntryChange.Edition("Game GOTY"))
        entryChanges(entry { editionsIds = listOf(5) }, edition, ref, steam, asOwned = true, emptyList()).shouldBeEmpty()
    }
})
