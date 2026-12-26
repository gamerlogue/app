package it.maicol07.gamerlogue.services.ai

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class TextMarkupTest : StringSpec({
    val upper: suspend (List<String>) -> List<String> = { words -> words.map(String::uppercase) }

    "Markdown keeps its lines and what starts them" {
        val news = """
            # News

            - one
            - two *bold*
            1. three

            9/10
        """.trimIndent()
        TextMarkup.MARKDOWN.translateWords(news, upper) shouldBe news.uppercase()
    }

    "only the words are translated" {
        val asked = mutableListOf<String>()
        TextMarkup.MARKDOWN.translateWords("# News") { words -> words.also(asked::addAll) }
        asked shouldBe listOf("News")
    }

    "HTML keeps its tags and their attributes" {
        TextMarkup.HTML.translateWords("""<p>Hi <a href="https://x.y">you</a></p>""", upper) shouldBe
            """<p>HI <a href="https://x.y">YOU</a></p>"""
    }
})
