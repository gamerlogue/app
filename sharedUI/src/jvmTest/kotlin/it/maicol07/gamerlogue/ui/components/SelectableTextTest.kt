package it.maicol07.gamerlogue.ui.components

import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.game__show_less
import gamerlogue.sharedui.generated.resources.game__show_more
import io.kotest.core.spec.style.StringSpec
import it.maicol07.gamerlogue.ui.components.social.HtmlContent
import it.maicol07.gamerlogue.ui.string
import it.maicol07.gamerlogue.ui.views.list.GameListHeader

/** Selectable text must not take the mouse clicks of the controls around it. */
@OptIn(ExperimentalTestApi::class)
class SelectableTextTest : StringSpec({
    "a mouse click on the title of a collapsible section opens it" {
        runComposeUiTest {
            setContent { HtmlContent("<p>Intro</p><details><summary>More</summary><p>Hidden</p></details>") }
            onNodeWithText("Hidden").assertDoesNotExist()

            onNodeWithText("More").performMouseInput { click() }

            onNodeWithText("Hidden").assertExists()
        }
    }

    "a long header description opens and closes with its button" {
        runComposeUiTest {
            setContent {
                GameListHeader("Studio", null, "word ".repeat(200), null, emptyList(), Modifier.width(300.dp))
            }

            onNodeWithText(string(Res.string.game__show_more)).performMouseInput { click() }
            onNodeWithText(string(Res.string.game__show_less)).performMouseInput { click() }

            onNodeWithText(string(Res.string.game__show_more)).assertExists()
        }
    }

    "a short header description has no button" {
        runComposeUiTest {
            setContent { GameListHeader("Studio", null, "Short", null, emptyList()) }

            onNodeWithText(string(Res.string.game__show_more)).assertDoesNotExist()
        }
    }
})
