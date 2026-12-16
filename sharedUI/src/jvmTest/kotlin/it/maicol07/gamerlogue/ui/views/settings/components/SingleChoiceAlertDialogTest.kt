package it.maicol07.gamerlogue.ui.views.settings.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.common_cancel
import gamerlogue.sharedui.generated.resources.common_clear
import gamerlogue.sharedui.generated.resources.common_select
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.ui.string

@OptIn(ExperimentalTestApi::class)
class SingleChoiceAlertDialogTest : StringSpec({
    "select reports the item picked in the dialog" {
        runComposeUiTest {
            val events = mutableListOf<String>()
            setContent { Dialog(selected = "a", onEvent = { events += it }) }

            onNodeWithText("b").performClick()
            onNodeWithText(string(Res.string.common_select)).performClick()

            events shouldBe listOf("select b")
        }
    }

    "clear unsets the choice without selecting anything" {
        runComposeUiTest {
            val events = mutableListOf<String>()
            setContent { Dialog(selected = "a", onEvent = { events += it }) }

            onNodeWithText(string(Res.string.common_clear)).performClick()

            events shouldBe listOf("clear")
        }
    }

    "with nothing selected, cancel only closes the dialog" {
        runComposeUiTest {
            val events = mutableListOf<String>()
            setContent { Dialog(selected = null, onEvent = { events += it }) }

            onNodeWithText(string(Res.string.common_clear)).assertDoesNotExist()
            onNodeWithText(string(Res.string.common_cancel)).performClick()

            events shouldBe listOf("dismiss")
        }
    }
})

@Composable
private fun Dialog(selected: String?, onEvent: (String) -> Unit) = SingleChoiceAlertDialog(
    dialogTitle = "Pick",
    selectedItem = selected,
    items = listOf("a", "b"),
    onItemSelect = { onEvent("select $it") },
    onClear = { onEvent("clear") },
    onDismiss = { onEvent("dismiss") },
    itemTitle = { it },
)
