package it.maicol07.gamerlogue.ui.views.list

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class ItemKeysTest : StringSpec({
    fun after(start: String, vararg changes: String) = ItemKeys(start.toList()).apply { changes.forEach { follow(it.toList()) } }.ids

    "the others keep their id when an item is added or removed anywhere" {
        after("abc", "axbc") shouldBe listOf(0, 3, 1, 2)
        after("abc", "ac") shouldBe listOf(0, 2)
        after("abc", "abc", "abcd") shouldBe listOf(0, 1, 2, 3)
    }

    "an edited item keeps its id, a different list has none of the old ones" {
        after("abc", "axc") shouldBe listOf(0, 1, 2)
        after("abc", "z") shouldBe listOf(3)
    }

    "the one of two equal items that leaves is the one removed" {
        ItemKeys(listOf('a', 'a')).apply {
            leaving = 0
            follow(listOf('a'))
        }.ids shouldBe listOf(1)
    }
})
