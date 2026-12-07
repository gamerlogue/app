package it.maicol07.gamerlogue.services

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.data.LibraryEntry
import it.maicol07.gamerlogue.data.LibraryEntrySchema.CompletionStatus
import it.maicol07.gamerlogue.ui.views.library.GameLibraryStatus

class MetadataPushTest : StringSpec({
    fun entry(id: Int, minutes: Int?, start: String? = null, end: String? = null) = LibraryEntry().apply {
        gameId = id
        status = GameLibraryStatus.COMPLETED
        playedTime = minutes
        startDate = start
        endDate = end
    }
    val done = GameLibraryStatus.COMPLETED

    "only what the tracker lacks goes out, and the tracker keeps its status" {
        val entries = listOf(
            entry(1, 120, start = "2026-01-02T00:00:00+01:00", end = "2026-02-03T00:00:00+01:00"),
            entry(2, 30),
            entry(3, 60),
        )
        val remote = mapOf(
            1 to ExternalGameRef("a", status = GameLibraryStatus.PLAYING, playedMinutes = 90, startDate = "2025-12-31"),
            2 to ExternalGameRef("b", status = done, playedMinutes = 45),
            // On a list with no status of ours: nothing to write it with.
            3 to ExternalGameRef("c", playedMinutes = 0),
        )

        metadataPushes(entries, remote, MetadataField.entries.toSet()) shouldBe listOf(
            StatusChange(1, "", "a", GameLibraryStatus.PLAYING, GameLibraryStatus.PLAYING, playedMinutes = 120, endDate = "2026-02-03"),
        )
    }

    "a field the tracker can't write is never sent, or it would go out again every sync" {
        val entries = listOf(entry(1, 120, start = "2026-01-02T00:00:00+01:00"))
        val remote = mapOf(1 to ExternalGameRef("a", status = done, playedMinutes = 60))

        metadataPushes(entries, remote, setOf(MetadataField.PLAY_TIME)) shouldBe
            listOf(StatusChange(1, "", "a", done, done, playedMinutes = 120))
        metadataPushes(entries, remote, emptySet()) shouldBe emptyList()
    }

    "a game's changes fold into one write that keeps the status change" {
        val merged = listOf(
            StatusChange(1, "g", "a", done, done, playedMinutes = 120),
            StatusChange(1, "g", "a", GameLibraryStatus.PLAYING, done, completion = CompletionStatus.FULL_100),
            StatusChange(2, "h", "b", done, done, completion = CompletionStatus.MAIN_STORY),
        ).mergedByGame()

        merged shouldBe listOf(
            StatusChange(1, "g", "a", GameLibraryStatus.PLAYING, done, completion = CompletionStatus.FULL_100, playedMinutes = 120),
            StatusChange(2, "h", "b", done, done, completion = CompletionStatus.MAIN_STORY),
        )
    }
})
