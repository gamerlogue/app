package it.maicol07.gamerlogue.ui.components.layout

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.gamelist__resize_panel
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.ui.string

@OptIn(ExperimentalTestApi::class)
class SidePanelWidthTest : StringSpec({
    "the handle switches between narrow and wide, and a drag sets any width within the window" {
        val settled = mutableListOf<Dp>()
        val width = SidePanelWidth(0.dp) { settled += it }
        val max = 900.dp
        runComposeUiTest {
            setContent {
                Row(Modifier.fillMaxWidth()) {
                    Spacer(Modifier.weight(1f))
                    SidePanelHandle(width, max)
                    Spacer(Modifier.width(width.within(max)).fillMaxHeight())
                }
            }
            val handle = onNodeWithContentDescription(string(Res.string.gamelist__resize_panel))
            width.within(max) shouldBe 400.dp

            handle.performClick()
            waitForIdle()
            width.within(max) shouldBe 720.dp
            handle.performClick()
            waitForIdle()
            width.within(max) shouldBe 400.dp
            settled shouldBe listOf(720.dp, 400.dp)

            handle.performMouseInput {
                moveTo(center)
                press()
                repeat(10) { moveBy(Offset(-20f, 0f)) }
                release()
            }
            waitForIdle()
            // The touch slop is not part of the drag.
            width.within(max).value.toInt() shouldBeInRange 560..600
            settled.last() shouldBe width.within(max)
        }
        width.within(500.dp) shouldBe 500.dp
    }
})
