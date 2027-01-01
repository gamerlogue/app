package it.maicol07.gamerlogue.ui.components.social

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.services.ai.AiException

class TranslatableTextsTest : StringSpec({
    "the texts turn into their translation as it is written" {
        val shown = mutableListOf<List<String>>()
        var current: () -> List<String> = { emptyList() }
        val texts = TranslatableTexts(listOf("One", "", "Two")) { text, onPartial ->
            onPartial("$text…")
            shown += current()
            "$text!"
        }
        current = { texts.texts }
        texts.toggle()

        shown shouldBe listOf(listOf("One…", "", "Two"), listOf("One!", "", "Two…"))
        texts.texts shouldBe listOf("One!", "", "Two!")
        texts.toggle()
        texts.texts shouldBe listOf("One", "", "Two")
    }

    "a translation that fails halfway brings the originals back" {
        val texts = TranslatableTexts(listOf("One")) { _, onPartial ->
            onPartial("Un")
            throw AiException("Broken")
        }
        shouldThrow<AiException> { texts.toggle() }

        texts.texts shouldBe listOf("One")
        texts.isTranslated shouldBe false
    }
})
