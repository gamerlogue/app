package it.maicol07.gamerlogue.extensions

import at.released.igdbclient.model.Game
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.data.LibraryEntry
import it.maicol07.gamerlogue.ui.views.library.GameLibraryStatus
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject

class LibraryEntryTest : StringSpec({
    "editions share their base entry and keep previously selected editions" {
        val base = Game(id = 7L)
        val entry = LibraryEntry.quickDraft(Game(id = 70L, version_parent = base), GameLibraryStatus.BACKLOG)
        entry.gameId shouldBe 7
        entry.editionsIds shouldBe listOf(70)
        LibraryEntry.quickDraft(Game(id = 71L, version_parent = base), GameLibraryStatus.PLAYING, entry)
        entry.gameId shouldBe 7
        entry.editionsIds shouldBe listOf(70, 71)
        LibraryEntry.quickDraft(Game(id = 71L, version_parent = base), GameLibraryStatus.PLAYING, entry)
        entry.editionsIds shouldBe listOf(70, 71)
    }

    "quickDraft builds entry from game and status" {
        val entry = LibraryEntry.quickDraft(Game(id = 7L), GameLibraryStatus.PLAYING)

        entry.gameId shouldBe 7
        entry.status shouldBe GameLibraryStatus.PLAYING
        entry.owned shouldBe false
        entry.user.shouldBeNull()
    }

    "create payload never carries the user relationship" {
        val entry = LibraryEntry.quickDraft(Game(id = 52189L), GameLibraryStatus.BACKLOG)

        val data = Json.parseToJsonElement(entry.toJsonApiString()).jsonObject.getValue("data").jsonObject
        data["relationships"]?.jsonObject?.keys.orEmpty() shouldNotContain "user"
    }

    "quickDraft reuses the existing entry id" {
        val existing = LibraryEntry().apply { id = "42" }
        val draft = LibraryEntry.quickDraft(Game(id = 1L), GameLibraryStatus.BACKLOG, existing = existing)

        draft.id shouldBe "42"
        draft.status shouldBe GameLibraryStatus.BACKLOG
    }

    "quickDraft keeps the existing entry's ownership" {
        val existing = LibraryEntry().apply { owned = true }

        LibraryEntry.quickDraft(Game(id = 1L), GameLibraryStatus.BACKLOG, existing = existing).owned shouldBe true
        LibraryEntry.quickDraft(Game(id = 1L), GameLibraryStatus.BACKLOG).owned shouldBe false
    }

    "entries of several games are filtered as an indexed game_id array" {
        val scope = LibraryEntry.currentUserEntriesForGames(listOf(1942L, 7L))

        // Sent as filter[game_id][0]=1942&filter[game_id][1]=7, a list the backend reads as `whereIn`.
        scope.filter shouldBe mapOf("game_id][0" to "1942", "game_id][1" to "7")
        scope.params["current_user"] shouldBe "true"
    }

    "dates keep the calendar day the backend sent, whatever its offset" {
        val entry = LibraryEntry().apply {
            startDate = "2026-01-01T00:00:00+01:00"
            endDate = "2026-01-20"
        }

        entry.startLocalDate shouldBe LocalDate(2026, 1, 1)
        entry.endLocalDate shouldBe LocalDate(2026, 1, 20)
    }
})
