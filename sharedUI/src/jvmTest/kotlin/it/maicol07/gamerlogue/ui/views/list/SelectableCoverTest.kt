package it.maicol07.gamerlogue.ui.views.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.bulk__select_game
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.ui.string

@OptIn(ExperimentalTestApi::class)
class SelectableCoverTest : StringSpec({
    "the check of a hovered cover selects it, and another click there reaches the cover" {
        runComposeUiTest {
            var selected by mutableStateOf(false)
            var coverClicks = 0
            setContent {
                SelectableCover(selected, onSelect = { selected = true }) {
                    Box(Modifier.size(150.dp).testTag("cover").clickable { coverClicks++ })
                }
            }
            val check = onNodeWithContentDescription(string(Res.string.bulk__select_game))
            check.assertDoesNotExist()

            onNodeWithTag("cover").performMouseInput { moveTo(center) }
            check.performMouseInput { click() }

            selected shouldBe true
            coverClicks shouldBe 0
            check.assertDoesNotExist()

            onNodeWithTag("cover").performMouseInput { click(topRight.copy(x = right - 24f, y = 24f)) }
            coverClicks shouldBe 1
        }
    }

    "a cover that cannot start a selection shows no check on hover" {
        runComposeUiTest {
            setContent {
                SelectableCover(selected = false, onSelect = null) { Box(Modifier.size(150.dp).testTag("cover")) }
            }

            onNodeWithTag("cover").performMouseInput { moveTo(center) }

            onNodeWithContentDescription(string(Res.string.bulk__select_game)).assertDoesNotExist()
        }
    }
})
