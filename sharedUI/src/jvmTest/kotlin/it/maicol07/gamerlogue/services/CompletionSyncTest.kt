package it.maicol07.gamerlogue.services

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.data.LibraryEntrySchema.CompletionStatus
import it.maicol07.gamerlogue.data.LibraryEntrySchema.CompletionStatus.FULL_100
import it.maicol07.gamerlogue.data.LibraryEntrySchema.CompletionStatus.MAIN_PLUS_SIDES
import it.maicol07.gamerlogue.data.LibraryEntrySchema.CompletionStatus.MAIN_STORY
import it.maicol07.gamerlogue.ui.views.library.GameLibraryStatus

class CompletionSyncTest : StringSpec({
    val levels = setOf(MAIN_STORY, FULL_100)
    fun done(uid: String, completion: CompletionStatus) =
        ExternalGameRef(uid, status = GameLibraryStatus.COMPLETED, completion = completion)

    "a level the tracker lacks is stored as the next lower one" {
        storedCompletion(MAIN_PLUS_SIDES, levels) shouldBe MAIN_STORY
        storedCompletion(FULL_100, levels) shouldBe FULL_100
    }

    "with no baseline: a missing level is filled, a lossy match agrees, a disagreement keeps the higher level" {
        val plan = planCompletionSync(
            local = mapOf(1 to null, 2 to MAIN_PLUS_SIDES, 3 to FULL_100, 4 to MAIN_STORY),
            remote = mapOf(1 to done("a", FULL_100), 2 to done("b", MAIN_STORY), 3 to done("c", MAIN_STORY), 4 to done("d", FULL_100)),
            base = emptyMap(),
            levels = levels,
            canWrite = true,
        )

        plan.changes.map { it.gameId to it.winner } shouldBe listOf(1 to SyncSide.REMOTE, 3 to SyncSide.LOCAL, 4 to SyncSide.REMOTE)
        plan.agreed shouldBe mapOf(2 to SyncedCompletion(MAIN_PLUS_SIDES, MAIN_STORY))
    }

    "the side that changed since the last sync wins, even downwards; a level cleared here stays cleared" {
        val plan = planCompletionSync(
            local = mapOf(1 to MAIN_STORY, 2 to FULL_100, 3 to null),
            remote = mapOf(1 to done("a", FULL_100), 2 to done("b", MAIN_STORY), 3 to done("c", FULL_100)),
            base = mapOf(
                1 to SyncedCompletion(FULL_100, FULL_100),
                2 to SyncedCompletion(FULL_100, FULL_100),
                3 to SyncedCompletion(FULL_100, FULL_100),
            ),
            levels = levels,
            canWrite = true,
        )

        plan.changes.map { it.gameId to it.winner } shouldBe listOf(1 to SyncSide.LOCAL, 2 to SyncSide.REMOTE)
    }

    "only games completed on both sides take part, and a tracker only pulled from is never written" {
        val plan = planCompletionSync(
            local = mapOf(1 to FULL_100, 2 to FULL_100),
            remote = mapOf(1 to done("a", MAIN_STORY).copy(status = GameLibraryStatus.PLAYING), 2 to done("b", MAIN_STORY)),
            base = emptyMap(),
            levels = levels,
            canWrite = false,
        )

        plan.changes shouldBe emptyList()
    }
})
