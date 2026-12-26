package it.maicol07.gamerlogue.services.ai

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly

class PromptsTest : StringSpec({
    val review = "Great combat. In the end the king is your father. I liked it."

    "only sentences that are in the review count as spoilers" {
        val answer = """
            - "In the end the king is your father."
            * The princess dies.
        """.trimIndent()
        spoilersIn(answer, review) shouldContainExactly listOf("In the end the king is your father.")
    }

    "an answer of none finds none" {
        spoilersIn("NONE", review).shouldBeEmpty()
    }
})
