package it.maicol07.gamerlogue.extensions

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

@OptIn(ExperimentalTestApi::class)
class PlayedTimeTextTest : StringSpec({
    "a play time leaves out the parts that are zero" {
        runComposeUiTest {
            var texts = emptyList<String>()
            setContent { texts = listOf(0, 45, 120, 750).map { playedTimeText(it) } }
            waitForIdle()

            texts shouldBe listOf("0 min", "45 min", "2 h", "12 h 30 min")
        }
    }
})
