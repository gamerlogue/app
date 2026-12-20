package it.maicol07.gamerlogue.data

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class ReviewSectionsTest : StringSpec({
    "rating_details values in another shape are skipped" {
        val entry = LibraryEntry().apply {
            ratingDetails = mapOf(
                "gameplay" to mapOf("rating" to 80, "review" to "Tight"),
                "Soundtrack" to mapOf("review" to "Great"),
                "legacy" to 7
            )
        }

        entry.reviewSections shouldBe listOf(
            ReviewSection("gameplay", 80.0, "Tight"),
            ReviewSection("Soundtrack", null, "Great")
        )
    }

    "a section's weight is read when it is there" {
        val entry = LibraryEntry().apply {
            ratingDetails = mapOf("gameplay" to mapOf("rating" to 80, "review" to "", "weight" to 70))
        }

        entry.reviewSections shouldBe listOf(ReviewSection("gameplay", 80.0, "", 70))
    }

    "the overall rating weighs each section by its weight" {
        weightedRating(listOf(90f to 80f, 60f to 40f)) shouldBe 80f
        weightedRating(listOf(90f to 0f, 60f to 0f)) shouldBe 75f
        weightedRating(emptyList()) shouldBe null
    }

    "an empty rating_details sent as a JSON array yields no sections" {
        LibraryEntry().apply { ratingDetails = emptyList<Any>() }.reviewSections shouldBe emptyList()
    }
})
