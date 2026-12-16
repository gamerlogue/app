package it.maicol07.gamerlogue.ui.views.settings.categories

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.backup__folder
import gamerlogue.sharedui.generated.resources.backup__folder_forget
import gamerlogue.sharedui.generated.resources.backup__folder_none
import gamerlogue.sharedui.generated.resources.backup__interval
import gamerlogue.sharedui.generated.resources.backup__interval_weekly
import gamerlogue.sharedui.generated.resources.backup__last_error
import gamerlogue.sharedui.generated.resources.backup__last_never
import gamerlogue.sharedui.generated.resources.backup__now
import gamerlogue.sharedui.generated.resources.common_cancel
import gamerlogue.sharedui.generated.resources.common_clear
import gamerlogue.sharedui.generated.resources.common_select
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.services.backup.BackupRun
import it.maicol07.gamerlogue.ui.string

@OptIn(ExperimentalTestApi::class)
class AutomaticBackupSettingsTest : StringSpec({
    "without a folder nothing can run and there is nothing to forget" {
        runComposeUiTest {
            setContent { Settings(folderName = null) }

            onNodeWithText(string(Res.string.backup__folder_none)).assertExists()
            onNodeWithText(string(Res.string.backup__folder)).assertIsEnabled()
            onNodeWithText(string(Res.string.backup__interval)).assertIsNotEnabled()
            onNodeWithText(string(Res.string.backup__now)).assertIsNotEnabled()
            onNodeWithContentDescription(string(Res.string.backup__folder_forget)).assertDoesNotExist()
        }
    }

    "with a folder the backup can run and the folder can be forgotten" {
        runComposeUiTest {
            val events = mutableListOf<String>()
            setContent { Settings(folderName = "Backups", onEvent = { events += it }) }

            onNodeWithText("Backups").assertExists()
            onNodeWithText(string(Res.string.backup__now)).assertIsEnabled().performClick()
            onNodeWithContentDescription(string(Res.string.backup__folder_forget)).performClick()

            events shouldBe listOf("now", "forget")
        }
    }

    "while a backup runs the folder and the run are locked" {
        runComposeUiTest {
            setContent { Settings(folderName = "Backups", busy = true) }

            onNodeWithText(string(Res.string.backup__folder)).assertIsNotEnabled()
            onNodeWithText(string(Res.string.backup__now)).assertIsNotEnabled()
            onNodeWithContentDescription(string(Res.string.backup__folder_forget)).assertIsNotEnabled()
        }
    }

    "the last run reports its error first" {
        runComposeUiTest {
            setContent { Settings(folderName = "Backups", lastRun = BackupRun(atEpochMillis = 1L, error = "disk full")) }

            onNodeWithText(string(Res.string.backup__last_error, "disk full")).assertExists()
        }
    }

    "a backup that never ran says so" {
        runComposeUiTest {
            setContent { Settings(folderName = "Backups", lastRun = null) }

            onNodeWithText(string(Res.string.backup__last_never)).assertExists()
        }
    }

    "picking an interval reports its hours" {
        runComposeUiTest {
            val events = mutableListOf<String>()
            setContent { Settings(folderName = "Backups", intervalHours = 24, onEvent = { events += it }) }

            onNodeWithText(string(Res.string.backup__interval)).performClick()
            onNodeWithText(string(Res.string.backup__interval_weekly)).performClick()
            onNodeWithText(string(Res.string.common_select)).performClick()

            events shouldBe listOf("interval 168")
            onNodeWithText(string(Res.string.common_select)).assertDoesNotExist()
        }
    }

    "an interval cannot be cleared, and cancelling keeps it as it was" {
        runComposeUiTest {
            val events = mutableListOf<String>()
            setContent { Settings(folderName = "Backups", intervalHours = 24, onEvent = { events += it }) }

            onNodeWithText(string(Res.string.backup__interval)).performClick()
            onNodeWithText(string(Res.string.common_clear)).assertDoesNotExist()
            onNodeWithText(string(Res.string.common_cancel)).performClick()

            events shouldBe emptyList()
            onNodeWithText(string(Res.string.common_select)).assertDoesNotExist()
        }
    }
})

@Composable
private fun Settings(
    folderName: String?,
    intervalHours: Int = 24,
    lastRun: BackupRun? = null,
    busy: Boolean = false,
    onEvent: (String) -> Unit = {},
) = Column {
    AutomaticBackupSettings(
        folderName = folderName,
        intervalHours = intervalHours,
        lastRun = lastRun,
        busy = busy,
        onPickFolder = { onEvent("pick") },
        onForgetFolder = { onEvent("forget") },
        onIntervalSelect = { onEvent("interval $it") },
        onBackupNow = { onEvent("now") },
    )
}
