package it.maicol07.gamerlogue.services.backup

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.data.LibraryEntry
import it.maicol07.gamerlogue.data.LibraryEntrySchema.CompletionStatus
import it.maicol07.gamerlogue.ui.views.library.GameLibraryStatus

class ServerBackupTest : StringSpec({
    "a library entry survives the round trip through the backup" {
        val entry = LibraryEntry().apply {
            gameId = 1942
            status = GameLibraryStatus.COMPLETED
            completionStatus = CompletionStatus.FULL_100
            owned = true
            editionsIds = listOf(9)
            platformsIds = listOf(6, 48)
            startDate = "2026-01-02"
            endDate = "2026-03-04"
            playedTime = 1234
            rating = 85
            review = "Bellissimo"
            reviewSpoiler = true
        }

        val restored = LibraryEntry().apply { gameId = 1942 }
        entry.toBackup().applyTo(restored)

        restored.toBackup() shouldBe entry.toBackup()
        restored.status shouldBe GameLibraryStatus.COMPLETED
        restored.platformsIds shouldBe listOf(6, 48)
        restored.playedTime shouldBe 1234
        restored.reviewSpoiler shouldBe true
    }

    "a detailed review's sections are written in the shape the app reads back" {
        val entry = LibraryEntry().apply {
            gameId = 7
            status = GameLibraryStatus.PLAYING
            ratingDetails = mapOf(
                "GAMEPLAY" to mapOf("rating" to 90, "review" to "Solido"),
                "Colonna sonora" to mapOf("rating" to 70, "review" to ""),
            )
        }

        val restored = LibraryEntry().apply { gameId = 7 }
        entry.toBackup().applyTo(restored)

        restored.reviewSections.associate { it.key to (it.rating to it.review) } shouldBe mapOf(
            "GAMEPLAY" to (90.0 to "Solido"),
            "Colonna sonora" to (70.0 to ""),
        )
    }

    "an entry with no review keeps no rating details" {
        val entry = LibraryEntry().apply {
            gameId = 3
            status = GameLibraryStatus.BACKLOG
        }

        val restored = LibraryEntry().apply { gameId = 3 }
        entry.toBackup().applyTo(restored)

        restored.ratingDetails shouldBe null
        restored.reviewSections.shouldBeEmpty()
    }

    "list attributes the server left out read as empty instead of throwing" {
        val entry = LibraryEntry().apply {
            gameId = 5
            status = GameLibraryStatus.BACKLOG
        }

        entry.toBackup().editionsIds.shouldBeEmpty()
        entry.toBackup().platformsIds.shouldBeEmpty()
    }

    "a restored list whose name is taken gets a numbered suffix" {
        val taken = mutableSetOf("Top", "Top (2)")

        freeName("Top", taken) shouldBe "Top (3)"
        freeName("Top", taken) shouldBe "Top (4)"
        freeName("Altra", taken) shouldBe "Altra"
    }
})
