package it.maicol07.gamerlogue.services

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class SyncQueueTest : StringSpec({
    val steam = DueSync(ExternalService.STEAM, SyncKind.LIBRARY)
    val psn = DueSync(ExternalService.PLAYSTATION, SyncKind.WISHLIST)

    "counts X of N over a batch and a second one queued meanwhile, then starts over" {
        var queue = SyncQueue(waiting = listOf(steam, psn)).next(steam)
        (queue.done + 1 to queue.total) shouldBe (1 to 2)
        queue = queue.copy(waiting = queue.waiting + steam) // a second trigger while the first runs
        queue = queue.next(psn)
        (queue.done + 1 to queue.total) shouldBe (2 to 3)
        queue = queue.next(null) // first batch ends, the second still waits for the lock
        queue.isEmpty shouldBe false
        queue = queue.next(steam)
        (queue.done + 1 to queue.total) shouldBe (3 to 3)
        queue.next(null) shouldBe SyncQueue()
    }

    "counts a script's own progress, within the batch it writes" {
        var report: (Int, Int) -> Unit = { _, _ -> }
        val web = object : WebSession {
            override val currentUrl: String? = null
            override fun onScriptProgress(listener: (Int, Int) -> Unit) {
                report = listener
            }
            override suspend fun awaitLogin(connector: ServiceConnector) = Unit
            override fun reportProgress(done: Int, total: Int) = Unit
            override suspend fun run(step: WebStep): List<ExternalGameRef> = emptyList()
            override suspend fun <T> read(source: DataSource<T>, phase: SyncPhase): T = error("No reads expected")
            override suspend fun confirmPush(games: List<LibrarySync.OutgoingGame>) = games
        }
        var step: SyncStep? = null
        val session = UnattendedSession(web) { step = it }

        report(37, 0)
        step shouldBe SyncStep(SyncStage.READING, 37, 0)
        session.beginBatch(index = 2, count = 4, completed = 10, total = 40, size = 10)
        report(3, 10)
        step shouldBe SyncStep(SyncStage.WRITING, 13, 40)
        session.endBatch()
        report(1, 2)
        step shouldBe SyncStep(SyncStage.WRITING, 1, 2)
    }

    "the bar never goes back from reading to writing" {
        SyncStep(SyncStage.READING, 40, 40).fraction shouldBe SyncStep(SyncStage.WRITING, 0, 10).fraction
        SyncStep(SyncStage.WRITING, 10, 10).fraction shouldBe 1f
    }
})
