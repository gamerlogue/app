package it.maicol07.gamerlogue.desktop

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import it.maicol07.gamerlogue.ui.components.layout.AdaptiveModalSheet
import it.maicol07.gamerlogue.ui.components.layout.AppAlertDialog
import it.maicol07.gamerlogue.ui.components.layout.LocalWindowTitleBar
import it.maicol07.gamerlogue.ui.components.layout.WindowTitleBarState
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class, ExperimentalMaterial3Api::class)
class ModalWindowChromeTest {
    @Test
    fun `window controls stay clickable above nested modals`() = runComposeUiTest {
        val titleBar = WindowTitleBarState().apply { contentTop = 40.dp }
        var sheet by mutableStateOf(false)
        var dialog by mutableStateOf(false)
        var clicks = 0
        var dismissals = 0
        setContent {
            CompositionLocalProvider(LocalWindowTitleBar provides titleBar) {
                Box(Modifier.fillMaxSize()) {
                    if (sheet) AdaptiveModalSheet({ dismissals++ }) { Text("sheet") }
                    if (dialog) AppAlertDialog({ dismissals++ }, confirmButton = {}, text = { Text("dialog") })
                    ModalTitleBarLayer(titleBar) {
                        Box(Modifier.size(40.dp).testTag("control").clickable { clicks++ })
                    }
                }
            }
        }
        onNodeWithTag("control").assertDoesNotExist()

        sheet = true
        waitForIdle()
        onNodeWithTag("control").performClick()
        dialog = true
        waitForIdle()
        onNodeWithTag("control").performClick()
        waitForIdle()

        assertEquals(2, clicks)
        assertEquals(0, dismissals)
        onNodeWithText("dialog").assertIsDisplayed()

        dialog = false
        sheet = false
        waitForIdle()
        onNodeWithTag("control").assertDoesNotExist()
    }
}
