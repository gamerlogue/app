package it.maicol07.gamerlogue.services

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.data.LibraryEntry
import it.maicol07.gamerlogue.data.LibraryEntrySchema.CompletionStatus.FULL_100
import it.maicol07.gamerlogue.data.LibraryEntrySchema.CompletionStatus.MAIN_STORY
import it.maicol07.gamerlogue.ui.views.library.GameLibraryStatus

class MetadataImportsTest : StringSpec({
    "imports raise the play time and fill the completion of completed games only" {
        fun entry(id: Int, minutes: Int?, status: GameLibraryStatus) = LibraryEntry().apply {
            gameId = id
            playedTime = minutes
            this.status = status
            completionStatus = null
        }
        val entries = listOf(
            entry(1, 30, GameLibraryStatus.COMPLETED),
            entry(2, 500, GameLibraryStatus.BACKLOG),
            entry(3, null, GameLibraryStatus.PLAYING),
        )
        val refs = mapOf(
            1 to ExternalGameRef("a", playedMinutes = 90, completion = FULL_100),
            2 to ExternalGameRef("b", playedMinutes = 120),
            3 to ExternalGameRef("c", playedMinutes = 15, completion = MAIN_STORY),
        )

        val completions = completionImports(entries, refs)
        completions shouldBe mapOf(1 to FULL_100)
        metadataImports(entries, refs, emptyMap(), completions).mapValues { it.value.playedMinutes } shouldBe
            mapOf(1 to 90, 3 to 15)
    }

    "metadata fills only what the entry lacks, and never replaces it" {
        val entry = LibraryEntry().apply {
            gameId = 1
            status = GameLibraryStatus.COMPLETED
            completionStatus = null
            playedTime = 600
            startDate = "2026-01-02T00:00:00+01:00"
            endDate = null
        }
        val refs = mapOf(1 to ExternalGameRef("a", playedMinutes = 60, startDate = "2020-01-01", endDate = "2026-03-04"))

        metadataImports(listOf(entry), refs, emptyMap(), emptyMap()) shouldBe mapOf(1 to EntryMetadata(endDate = "2026-03-04"))
    }

    "the earliest added date and the latest service change win, compared as instants" {
        earlierDate("2024-05-01", null) shouldBe "2024-05-01"
        earlierDate("2024-05-01", "2025-01-01T00:00:00+00:00") shouldBe "2024-05-01"
        earlierDate("2025-02-01", "2025-01-01T00:00:00+00:00") shouldBe null
        // The same instant in two notations is no change: it would be saved again at every sync.
        earlierDate("2024-05-01", "2024-05-01T02:00:00+02:00") shouldBe null
        laterDate("2024-05-01T10:00:00.000Z", "2024-05-01T11:00:00+02:00") shouldBe "2024-05-01T10:00:00.000Z"
        // Nor are the milliseconds the server doesn't keep.
        laterDate("2024-05-01T10:00:00.500Z", "2024-05-01T12:00:00+02:00") shouldBe null
        laterDate("not a date", null) shouldBe null
    }

    "the dates of an already imported entry are filled at the next sync" {
        val entry = LibraryEntry().apply {
            gameId = 1
            status = GameLibraryStatus.BACKLOG
            addedAt = null
            serviceUpdatedAt = null
        }
        val refs = mapOf(1 to ExternalGameRef("a", addedDate = "2020-01-01", updatedDate = "2021-01-01"))

        metadataImports(listOf(entry), refs, emptyMap(), emptyMap()) shouldBe
            mapOf(1 to EntryMetadata(addedAt = "2020-01-01", serviceUpdatedAt = "2021-01-01"))
    }
})
