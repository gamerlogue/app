package it.maicol07.gamerlogue.services

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.data.LibraryEntry

class ReviewImportsTest : StringSpec({
    fun entry(id: Int, rating: Int? = null, review: String? = null) = LibraryEntry().apply {
        gameId = id
        this.rating = rating
        this.review = review
        ratingDetails = null
    }

    "only entries with no review take a service rating or text" {
        val entries = listOf(entry(1), entry(2, rating = 80), entry(3, review = "mine"), entry(4), entry(5))
        val refs = mapOf(
            1 to ExternalGameRef("a", rating = 70),
            2 to ExternalGameRef("b", rating = 10),
            3 to ExternalGameRef("c", review = "theirs"),
            4 to ExternalGameRef("d", review = " "),
            5 to ExternalGameRef("e", rating = 150),
        )

        reviewImports(entries, refs).map { (e, ref) -> e.gameId to ref.uid } shouldBe listOf(1 to "a")
    }
})
