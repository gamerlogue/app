package it.maicol07.gamerlogue.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.comments__delete
import gamerlogue.sharedui.generated.resources.comments__delete_confirm_message
import gamerlogue.sharedui.generated.resources.comments__delete_confirm_title
import gamerlogue.sharedui.generated.resources.common_cancel
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.DeleteW500Rounded
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.ui.string

@OptIn(ExperimentalTestApi::class)
class ConfirmDialogTest : StringSpec({
    "confirming closes the dialog before running the action" {
        runComposeUiTest {
            val events = mutableListOf<String>()
            setContent { Dialog(onConfirm = { events += "confirm" }, onDismiss = { events += "dismiss" }) }

            onNodeWithText(string(Res.string.comments__delete)).performClick()

            events shouldBe listOf("dismiss", "confirm")
        }
    }

    "cancelling closes the dialog without confirming" {
        runComposeUiTest {
            val events = mutableListOf<String>()
            setContent { Dialog(onConfirm = { events += "confirm" }, onDismiss = { events += "dismiss" }) }

            onNodeWithText(string(Res.string.common_cancel)).performClick()

            events shouldBe listOf("dismiss")
        }
    }

    "the question and its explanation are both shown" {
        runComposeUiTest {
            setContent { Dialog(onConfirm = {}, onDismiss = {}) }

            onNodeWithText(string(Res.string.comments__delete_confirm_title)).assertExists()
            onNodeWithText(string(Res.string.comments__delete_confirm_message)).assertExists()
        }
    }
})

@Composable
private fun Dialog(onConfirm: () -> Unit, onDismiss: () -> Unit) = ConfirmDialog(
    icon = Icons.DeleteW500Rounded,
    title = Res.string.comments__delete_confirm_title,
    message = Res.string.comments__delete_confirm_message,
    confirmLabel = Res.string.comments__delete,
    destructive = true,
    onConfirm = onConfirm,
    onDismiss = onDismiss,
)
