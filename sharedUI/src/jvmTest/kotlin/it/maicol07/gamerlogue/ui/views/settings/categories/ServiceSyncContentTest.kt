package it.maicol07.gamerlogue.ui.views.settings.categories

import androidx.compose.material3.Text
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.common_close
import gamerlogue.sharedui.generated.resources.library__add_to_backlog
import gamerlogue.sharedui.generated.resources.library__add_to_playing
import gamerlogue.sharedui.generated.resources.settings__library_sync_conflicts_left
import gamerlogue.sharedui.generated.resources.settings__service_phase_logged_in
import gamerlogue.sharedui.generated.resources.settings__service_phase_reading
import gamerlogue.sharedui.generated.resources.settings__service_progress_batch
import gamerlogue.sharedui.generated.resources.settings__service_progress_count
import gamerlogue.sharedui.generated.resources.settings__service_progress_of
import gamerlogue.sharedui.generated.resources.settings__service_sync_library
import gamerlogue.sharedui.generated.resources.settings__service_sync_skipped
import gamerlogue.sharedui.generated.resources.settings__service_sync_skipped_list
import gamerlogue.sharedui.generated.resources.settings__service_technical_details
import gamerlogue.sharedui.generated.resources.settings__sync_removed_one_side
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.services.SkipReason
import it.maicol07.gamerlogue.services.SkippedWrite
import it.maicol07.gamerlogue.ui.components.BatchProgress
import it.maicol07.gamerlogue.ui.components.StepProgress
import it.maicol07.gamerlogue.ui.components.SyncPhase
import it.maicol07.gamerlogue.ui.pluralString
import it.maicol07.gamerlogue.ui.string
import java.util.concurrent.atomic.AtomicInteger

@OptIn(ExperimentalTestApi::class)
class ServiceSyncContentTest : StringSpec({
    "a phase logged again by each step is listed once" {
        runComposeUiTest {
            val log = listOf(SyncPhase.LOGGED_IN, SyncPhase.READING, SyncPhase.READING, SyncPhase.READING)
            setContent { LoadingContent(log, progress = null, batch = null) }

            onAllNodesWithText(string(Res.string.settings__service_phase_reading)).fetchSemanticsNodes().size shouldBe 1
            onAllNodesWithText(string(Res.string.settings__service_phase_logged_in)).fetchSemanticsNodes().size shouldBe 1
        }
    }

    "the progress counts against the total once it is known" {
        runComposeUiTest {
            setContent { LoadingContent(emptyList(), StepProgress(done = 3, total = 10), batch = null) }

            onNodeWithText(pluralString(Res.plurals.settings__service_progress_of, 10, 3, 10)).assertExists()
        }
    }

    "before the total is known the progress only counts" {
        runComposeUiTest {
            setContent { LoadingContent(emptyList(), StepProgress(done = 3, total = 0), batch = null) }

            onNodeWithText(pluralString(Res.plurals.settings__service_progress_count, 3, 3)).assertExists()
        }
    }

    "a batched write shows which batch is running" {
        runComposeUiTest {
            val batch = BatchProgress(index = 2, count = 5, completed = 10, total = 50, step = StepProgress(4, 10))
            setContent { LoadingContent(emptyList(), progress = null, batch = batch) }

            onNodeWithText(string(Res.string.settings__service_progress_batch, 2, 5)).assertExists()
            onNodeWithText(pluralString(Res.plurals.settings__service_progress_of, 10, 4, 10)).assertExists()
        }
    }

    "a report with nothing left out and no logs is just the summary" {
        runComposeUiTest {
            setContent { SyncReport(leftOut = emptyList(), console = emptyList()) { Text("summary") } }

            onNodeWithText("summary").assertExists()
            onNodeWithText(string(Res.string.settings__service_sync_skipped_list)).assertDoesNotExist()
            onNodeWithText(string(Res.string.settings__service_technical_details)).assertDoesNotExist()
        }
    }

    "the games left out stay collapsed until asked for, each with its reason" {
        runComposeUiTest {
            val leftOut = listOf(SkippedWrite("Hades", SkipReason.NO_PLATFORM))
            setContent { SyncReport(leftOut = leftOut, console = listOf("log line")) { Text("summary") } }

            onNodeWithText(string(Res.string.settings__service_technical_details)).assertExists()
            onNodeWithText("Hades").assertDoesNotExist()
            onNodeWithText(string(Res.string.settings__service_sync_skipped_list)).performClick()

            onNodeWithText("Hades").assertExists()
            onNodeWithText(string(SkipReason.NO_PLATFORM.label)).assertExists()
        }
    }

    "the summary mentions only what happened" {
        runComposeUiTest {
            setContent { Summary(skipped = 0, conflicts = 0, removedOnOneSide = 0) }

            onNodeWithText(pluralString(Res.plurals.settings__service_sync_skipped, 0, 0)).assertDoesNotExist()
            onNodeWithText(pluralString(Res.plurals.settings__library_sync_conflicts_left, 0, 0)).assertDoesNotExist()
            onNodeWithText(pluralString(Res.plurals.settings__sync_removed_one_side, 0, 0)).assertDoesNotExist()
        }

        runComposeUiTest {
            setContent { Summary(skipped = 2, conflicts = 1, removedOnOneSide = 3) }

            onNodeWithText(pluralString(Res.plurals.settings__service_sync_skipped, 2, 2)).assertExists()
            onNodeWithText(pluralString(Res.plurals.settings__library_sync_conflicts_left, 1, 1)).assertExists()
            onNodeWithText(pluralString(Res.plurals.settings__sync_removed_one_side, 3, 3)).assertExists()
        }
    }

    "closing the summary finishes the sync" {
        runComposeUiTest {
            val finished = AtomicInteger()
            setContent { Summary(skipped = 0, conflicts = 0, removedOnOneSide = 0, onFinish = { finished.incrementAndGet() }) }

            onNodeWithText(string(Res.string.common_close)).performClick()

            finished.get() shouldBe 1
        }
    }
})

@androidx.compose.runtime.Composable
private fun Summary(skipped: Int, conflicts: Int, removedOnOneSide: Int, onFinish: () -> Unit = {}) = SyncSummary(
    title = Res.string.settings__service_sync_library,
    added = 4,
    addedLabel = Res.string.library__add_to_backlog,
    pushed = 1,
    pushedLabel = Res.string.library__add_to_playing,
    skipped = skipped,
    conflicts = conflicts,
    removedOnOneSide = removedOnOneSide,
    onFinish = onFinish,
)
