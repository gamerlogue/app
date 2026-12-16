package it.maicol07.gamerlogue.ui.views.settings.categories

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.settings__service_connect
import gamerlogue.sharedui.generated.resources.settings__service_handle_label
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.ui.string

@OptIn(ExperimentalTestApi::class)
class HandleDialogTest : StringSpec({
    "a blank handle cannot connect" {
        runComposeUiTest {
            setContent { HandleDialog(onConfirm = {}, onDismiss = {}) }

            onNodeWithText(string(Res.string.settings__service_connect)).assertIsNotEnabled()
            onNodeWithText(string(Res.string.settings__service_handle_label)).performTextInput("   ")
            onNodeWithText(string(Res.string.settings__service_connect)).assertIsNotEnabled()
        }
    }

    "the handle is sent without the spaces around it" {
        runComposeUiTest {
            val handles = mutableListOf<String>()
            setContent { HandleDialog(onConfirm = { handles += it }, onDismiss = {}) }

            onNodeWithText(string(Res.string.settings__service_handle_label)).performTextInput("  player_one ")
            onNodeWithText(string(Res.string.settings__service_connect)).assertIsEnabled().performClick()

            handles shouldBe listOf("player_one")
        }
    }
})
