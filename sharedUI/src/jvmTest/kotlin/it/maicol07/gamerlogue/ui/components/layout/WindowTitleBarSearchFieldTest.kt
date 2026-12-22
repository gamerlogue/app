package it.maicol07.gamerlogue.ui.components.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.nucleusframework.window.noWindowDrag
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class WindowTitleBarSearchFieldTest {
    // Nucleus wraps the title bar like this on Windows and Linux.
    @Test
    fun `accepts typing inside a title bar that blocks focus`() = runComposeUiTest {
        val state = WindowTitleBarState()
        setContent {
            Box(Modifier.focusProperties { canFocus = false }) {
                WindowTitleBarSearchField(state, onOpenGlobalSearch = {}, modifier = Modifier.noWindowDrag())
            }
        }

        onNode(hasSetTextAction()).performClick()
        onNode(hasSetTextAction()).assertIsFocused().performTextInput("zelda")

        runOnIdle { assertEquals("zelda", state.query) }
    }
}
