package it.maicol07.gamerlogue.services

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.maps.shouldBeEmpty
import io.kotest.matchers.shouldBe

class PlanReviewSyncTest : StringSpec({
    fun local(rating: Int? = null, text: String? = null, detailed: Boolean = false) =
        LocalReview(ReviewValue(rating, text), detailed)
    fun ref(rating: Int? = null, text: String? = null) = ExternalGameRef("u", "Game", rating = rating, review = text)
    fun plan(
        local: LocalReview,
        remote: ExternalGameRef,
        base: SyncedReview? = null,
        step: Int? = 10,
        canWrite: Boolean = true,
    ) = planReviewSync(
        mapOf(1 to local),
        mapOf(1 to remote),
        listOfNotNull(base).associateBy { 1 },
        step,
        canWrite,
        canAdd = false,
    )
    fun ReviewPlan.winners() = changes.map { it.winner }

    "with no earlier sync, a review on one side fills the other and two different ones conflict" {
        plan(local(), ref(80, "good")).winners() shouldBe listOf(SyncSide.REMOTE)
        plan(local(70, "fine"), ref()).winners() shouldBe listOf(SyncSide.LOCAL)
        plan(local(70, "fine"), ref(80, "good")).winners() shouldBe listOf(null)
        plan(local(), ref()).changes.shouldBeEmpty()
    }

    "the same review on both sides is recorded as agreed, compared at the service's rating step" {
        val agreed = plan(local(73, "ok\r\n"), ref(80, "ok"), step = 20)
        agreed.changes.shouldBeEmpty()
        agreed.agreed.getValue(1).remote shouldBe ReviewValue(80, "ok")
    }

    "against the baseline, the side that changed wins and both changing conflicts" {
        val base = SyncedReview("u", ReviewValue(70, "fine"), ReviewValue(70, "fine"))
        plan(local(90, "great"), ref(70, "fine"), base).winners() shouldBe listOf(SyncSide.LOCAL)
        plan(local(70, "fine"), ref(50, "meh"), base).winners() shouldBe listOf(SyncSide.REMOTE)
        plan(local(90, "great"), ref(50, "meh"), base).winners() shouldBe listOf(null)
        plan(local(90, "great"), ref(90, "great"), base).changes.shouldBeEmpty()
        plan(local(70, "fine"), ref(70, "fine"), base).agreed.shouldBeEmpty()
    }

    "after a push, the service's own form of it becomes the baseline instead of a change" {
        val pushed = SyncedReview("u", ReviewValue(73, "**bold**"), remote = null)
        val next = plan(local(73, "**bold**"), ref(80, "bold"), pushed, step = 20)
        next.changes.shouldBeEmpty()
        next.agreed.getValue(1) shouldBe SyncedReview("u", ReviewValue(73, "**bold**"), ReviewValue(80, "bold"))
    }

    "a cleared review isn't propagated" {
        val base = SyncedReview("u", ReviewValue(70, "fine"), ReviewValue(70, "fine"))
        plan(local(), ref(70, "fine"), base).changes.shouldBeEmpty()
        plan(local(70, "fine"), ref(), base).changes.shouldBeEmpty()
    }

    "a pull over a review with sections waits for the user" {
        plan(
            local(detailed = true, rating = 60, text = "**Story**"),
            ref(80, "good"),
            SyncedReview(
                "u",
                ReviewValue(60, "**Story**"),
                ReviewValue(70, "old"),
            )
        ).changes.single().let {
            it.winner shouldBe null
            it.detailed shouldBe true
        }
    }

    "an import-only service is only pulled from, and one with no rating compares the text alone" {
        plan(local(70, "fine"), ref(), canWrite = false).changes.shouldBeEmpty()
        val base = SyncedReview("u", ReviewValue(70, "fine"), ReviewValue(70, "fine"))
        plan(local(90, "great"), ref(70, "fine"), base, canWrite = false).changes.shouldBeEmpty()
        plan(local(70, "fine"), ref(50, "meh"), base, canWrite = false).winners() shouldBe listOf(SyncSide.REMOTE)
        plan(local(), ref(80, "good"), canWrite = false).winners() shouldBe listOf(SyncSide.REMOTE)
        plan(local(90, "same"), ref(text = "same"), step = null).changes.shouldBeEmpty()
    }

    "a service that adds reviews gets the local ones it doesn't list, but not one cleared there since a sync" {
        val reviews = mapOf(1 to local(70, "fine"), 2 to local(), 3 to local(80, "good"), 4 to local(90))
        val base = mapOf(3 to SyncedReview("u3", ReviewValue(80, "good"), ReviewValue(80, "good")))
        val added = planReviewSync(reviews, emptyMap(), base, step = 10, canWrite = true, canAdd = true).changes
        added.map { it.gameId to it.winner } shouldBe listOf(1 to SyncSide.LOCAL, 4 to SyncSide.LOCAL)
        added.first().uid shouldBe ""
        planReviewSync(reviews, emptyMap(), base, step = 10, canWrite = true, canAdd = false).changes.shouldBeEmpty()
    }
})
