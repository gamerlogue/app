package it.maicol07.gamerlogue.services.ai

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.ints.shouldBeLessThanOrEqual

class SplitForModelTest : StringSpec({
    "a text that fits stays whole" {
        val text = listOf("One.", "Two.").joinToString(PARAGRAPH_SEPARATOR)
        splitForModel(text, 100) shouldContainExactly listOf(text)
    }

    "whole paragraphs go together while they fit" {
        val (first, second, third) = listOf("aaaa", "bbbb", "cccc")
        val text = listOf(first, second, third).joinToString(PARAGRAPH_SEPARATOR)
        splitForModel(text, 10) shouldContainExactly listOf(first + PARAGRAPH_SEPARATOR + second, third)
    }

    "a paragraph too long is cut after a sentence" {
        splitForModel("First one. Second one.", 15) shouldContainExactly listOf("First one.", "Second one.")
    }

    "without sentences it is cut at a space, and without spaces anywhere" {
        splitForModel("aaa bbb ccc", 8) shouldContainExactly listOf("aaa bbb", "ccc")
        splitForModel("aaaaaa", 4) shouldContainExactly listOf("aaaa", "aa")
    }

    "no piece is over the limit and no word is lost" {
        val text = List(200) { "Word$it is here${if (it % 7 == 0) ".\n\n" else "."}" }.joinToString(" ")
        val pieces = splitForModel(text, 120)
        pieces.forEach { it.length shouldBeLessThanOrEqual 120 }
        pieces.flatMap(::words) shouldContainExactly words(text)
    }

    "HTML is cut between lines only" {
        val lines = listOf("<ul>", "<li>One</li>", "", "<li>Two</li>", "</ul>")
        splitHtml(lines.joinToString("\n"), 18).map { it.lines() } shouldContainExactly
            listOf(listOf("<ul>", "<li>One</li>"), listOf("<li>Two</li>", "</ul>"))
    }
})

private fun words(text: String) = text.split(Regex("\\s+")).filter { it.isNotEmpty() }
