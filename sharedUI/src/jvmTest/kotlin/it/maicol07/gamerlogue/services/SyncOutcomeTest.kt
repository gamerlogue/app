package it.maicol07.gamerlogue.services

import io.kotest.matchers.shouldBe
import kotlin.test.Test

class SyncOutcomeTest {
    private fun outcome(vararg reasons: SkipReason) =
        SyncOutcome.WishlistSynced(0, 0, reasons.map { SkippedWrite("Game", it) }, 0)

    @Test
    fun ownedAndDelistedGamesAreNoWishlistFailure() {
        outcome(SkipReason.ALREADY_PRESENT, SkipReason.DELISTED).hasFailures shouldBe false
        outcome(SkipReason.DELISTED, SkipReason.UNCONFIRMED).hasFailures shouldBe true
    }
}
