package it.maicol07.gamerlogue.ui.views.userlist

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.data.ListTier

class TierRowsTest : StringSpec({
    val tiers = listOf(ListTier("s", "S", "#FF7F7F"), ListTier("a", "A", "#FFBF7F"))
    val rows = tierRows(tiers, listOf("1", "2", "3"), mapOf("1" to "a", "2" to "s", "3" to "gone"))

    "items sit under their tier, an unknown tier counts as unranked" {
        rows.map { it.key } shouldBe listOf("tier-s", "item-2", "tier-a", "item-1", "tier-", "item-3")
        rows.assignment() shouldBe listOf("2" to "s", "1" to "a", "3" to null)
    }

    "moving across a header changes the tier" {
        rows.moved("item-3", "item-2").assignment() shouldBe listOf("3" to "s", "2" to "s", "1" to "a")
        rows.movedBy("item-2", 1).assignment() shouldBe listOf("2" to "a", "1" to "a", "3" to null)
    }

    "nothing moves above the first tier, and headers never move" {
        rows.moved("item-2", "tier-s") shouldBe rows
        rows.movedBy("item-2", -1) shouldBe rows
        rows.moved("tier-a", "item-3") shouldBe rows
    }
})
