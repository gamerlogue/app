package it.maicol07.gamerlogue.ui.components.social

import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.social__spoiler_reveal
import io.kotest.core.spec.style.StringSpec
import it.maicol07.gamerlogue.ui.string

@OptIn(ExperimentalTestApi::class)
class SpoilerContentTest : StringSpec({
    "text that is no spoiler is shown at once" {
        runComposeUiTest {
            setContent { SpoilerContent("a", spoiler = false, Modifier) { Text("the ending") } }

            onNodeWithText("the ending").assertExists()
            onNodeWithText(string(Res.string.social__spoiler_reveal)).assertDoesNotExist()
        }
    }

    "a spoiler stays hidden until it is revealed" {
        runComposeUiTest {
            setContent { SpoilerContent("a", spoiler = true, Modifier) { Text("the ending") } }

            onNodeWithText("the ending").assertDoesNotExist()
            onNodeWithText(string(Res.string.social__spoiler_reveal)).performClick()

            onNodeWithText("the ending").assertExists()
        }
    }

    "another spoiler in the same place starts hidden again" {
        runComposeUiTest {
            var key by mutableStateOf("first")
            setContent { SpoilerContent(key, spoiler = true, Modifier) { Text(key) } }

            onNodeWithText(string(Res.string.social__spoiler_reveal)).performClick()
            onNodeWithText("first").assertExists()
            key = "second"
            waitForIdle()

            onNodeWithText("second").assertDoesNotExist()
            onNodeWithText(string(Res.string.social__spoiler_reveal)).assertExists()
        }
    }
})
