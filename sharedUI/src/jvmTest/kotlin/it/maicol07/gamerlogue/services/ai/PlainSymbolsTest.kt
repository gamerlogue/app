package it.maicol07.gamerlogue.services.ai

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class PlainSymbolsTest : StringSpec({
    "the engine never gets an emoji, and its answer has them back" {
        var asked = ""
        val partials = mutableListOf<String>()
        val answer = withPlainSymbols("① Bug 🐛 fixed 👨‍👩‍👧 caffè ✨ 🐛", partials::add) { prompt, onPartial ->
            asked = prompt
            onPartial("① Bug ②")
            prompt
        }
        asked shouldBe "① Bug ② fixed ③ caffè ✨ ②"
        partials shouldBe listOf("① Bug 🐛")
        answer shouldBe "① Bug 🐛 fixed 👨‍👩‍👧 caffè ✨ 🐛"
    }

    "half an emoji left by a cut and those past the symbols never reach it" {
        val many = (0..40).joinToString(" ") { String(Character.toChars(0x1F400 + it)) }
        listOf("Cut 🐛".dropLast(1), many).forEach { text ->
            withPlainSymbols(text, {}) { prompt, _ -> prompt.also { it.any(Char::isSurrogate) shouldBe false } }
        }
    }
})
