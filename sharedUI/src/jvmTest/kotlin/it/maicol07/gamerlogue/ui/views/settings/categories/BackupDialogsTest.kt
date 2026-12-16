package it.maicol07.gamerlogue.ui.views.settings.categories

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.backup__account_overwrite
import gamerlogue.sharedui.generated.resources.backup__encrypt
import gamerlogue.sharedui.generated.resources.backup__import_confirm
import gamerlogue.sharedui.generated.resources.backup__password
import gamerlogue.sharedui.generated.resources.backup__password_change
import gamerlogue.sharedui.generated.resources.backup__password_confirm
import gamerlogue.sharedui.generated.resources.backup__password_mismatch
import gamerlogue.sharedui.generated.resources.backup__password_wrong
import gamerlogue.sharedui.generated.resources.backup__section_library
import gamerlogue.sharedui.generated.resources.backup__section_settings
import gamerlogue.sharedui.generated.resources.common_ok
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.services.backup.BackupSection
import it.maicol07.gamerlogue.ui.string
import java.util.concurrent.atomic.AtomicInteger
import kotlin.time.Instant

@OptIn(ExperimentalTestApi::class)
class BackupDialogsTest : StringSpec({
    "the password can be changed only once encryption is on" {
        runComposeUiTest {
            setContent { Column { EncryptionRows(encrypted = false, busy = false, onToggle = {}, onChange = {}) } }

            onNodeWithText(string(Res.string.backup__encrypt)).assertExists()
            onNodeWithText(string(Res.string.backup__password_change)).assertDoesNotExist()
        }

        runComposeUiTest {
            val changes = AtomicInteger()
            setContent { Column { EncryptionRows(encrypted = true, busy = false, onToggle = {}, onChange = { changes.incrementAndGet() }) } }

            onNodeWithText(string(Res.string.backup__password_change)).performClick()

            changes.get() shouldBe 1
        }
    }

    "a password must be typed twice alike" {
        runComposeUiTest {
            setContent { PasswordDialog(onConfirm = {}, onDismiss = {}) }

            onNodeWithText(string(Res.string.common_ok)).assertIsNotEnabled()
            onNodeWithText(string(Res.string.backup__password)).performTextInput("secret")
            onNodeWithText(string(Res.string.common_ok)).assertIsNotEnabled()
            onNodeWithText(string(Res.string.backup__password_confirm)).performTextInput("secrex")

            onNodeWithText(string(Res.string.backup__password_mismatch)).assertExists()
            onNodeWithText(string(Res.string.common_ok)).assertIsNotEnabled()
        }
    }

    "matching passwords are confirmed" {
        runComposeUiTest {
            val passwords = mutableListOf<String>()
            setContent { PasswordDialog(onConfirm = { passwords += it }, onDismiss = {}) }

            onNodeWithText(string(Res.string.backup__password)).performTextInput("secret")
            onNodeWithText(string(Res.string.backup__password_confirm)).performTextInput("secret")
            onNodeWithText(string(Res.string.backup__password_mismatch)).assertDoesNotExist()
            onNodeWithText(string(Res.string.common_ok)).performClick()

            passwords shouldBe listOf("secret")
        }
    }

    "nothing can be restored without a section" {
        runComposeUiTest {
            setContent { Restore(chosen = emptySet(), encrypted = false) }

            onNodeWithText(string(Res.string.backup__import_confirm)).assertIsNotEnabled()
        }
    }

    "restoring an account section warns that it overwrites the library" {
        runComposeUiTest {
            setContent { Restore(chosen = setOf(BackupSection.SETTINGS), encrypted = false) }

            onNodeWithText(string(Res.string.backup__account_overwrite)).assertDoesNotExist()
            onNodeWithText(string(Res.string.backup__section_library)).performClick()

            onNodeWithText(string(Res.string.backup__account_overwrite)).assertExists()
        }
    }

    "an encrypted backup needs its password" {
        runComposeUiTest {
            setContent { Restore(chosen = setOf(BackupSection.SETTINGS), encrypted = true) }

            onNodeWithText(string(Res.string.backup__import_confirm)).assertIsNotEnabled()
            onNodeWithText(string(Res.string.backup__password)).performTextInput("secret")
            onNodeWithText(string(Res.string.backup__import_confirm)).assertIsEnabled()
        }
    }

    "a wrong password keeps the dialog open with the error and an empty field" {
        runComposeUiTest {
            val attempts = mutableListOf<String?>()
            setContent {
                Restore(
                    chosen = setOf(BackupSection.SETTINGS),
                    encrypted = true,
                    onConfirm = {
                        attempts += it
                        false
                    },
                )
            }

            onNodeWithText(string(Res.string.backup__password)).performTextInput("wrong")
            onNodeWithText(string(Res.string.backup__import_confirm)).performClick()
            waitForIdle()

            attempts shouldBe listOf("wrong")
            onNodeWithText(string(Res.string.backup__password_wrong)).assertExists()
            onNodeWithText(string(Res.string.backup__import_confirm)).assertIsNotEnabled()
        }
    }

    "an unencrypted backup is restored without a password" {
        runComposeUiTest {
            val attempts = mutableListOf<String?>()
            setContent {
                Restore(
                    chosen = setOf(BackupSection.SETTINGS),
                    encrypted = false,
                    onConfirm = {
                        attempts += it
                        true
                    },
                )
            }

            onNodeWithText(string(Res.string.backup__import_confirm)).performClick()
            waitForIdle()

            attempts shouldBe listOf(null)
            onNodeWithText(string(Res.string.backup__section_settings)).assertExists()
        }
    }
})

/** [chosen] starts as given and follows the checkboxes, as the screen's state does. */
@Composable
private fun Restore(
    chosen: Set<BackupSection>,
    encrypted: Boolean,
    onConfirm: suspend (String?) -> Boolean = { true },
) {
    var picked by remember { mutableStateOf(chosen) }
    RestoreDialog(
        createdAt = Instant.fromEpochMilliseconds(0),
        sections = BackupSection.entries.toSet(),
        chosen = picked,
        encrypted = encrypted,
        busy = false,
        onToggle = { picked = if (it in picked) picked - it else picked + it },
        onConfirm = onConfirm,
        onDismiss = {},
    )
}
