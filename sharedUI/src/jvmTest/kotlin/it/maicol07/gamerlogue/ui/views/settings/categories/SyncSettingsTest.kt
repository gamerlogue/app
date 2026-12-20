package it.maicol07.gamerlogue.ui.views.settings.categories

import androidx.compose.runtime.remember
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.sync__history
import gamerlogue.sharedui.generated.resources.sync__period_hours
import gamerlogue.sharedui.generated.resources.sync__period_off
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.ui.WithTestKoin
import it.maicol07.gamerlogue.ui.defaultPreferences
import it.maicol07.gamerlogue.ui.string
import java.util.concurrent.atomic.AtomicInteger

@OptIn(ExperimentalTestApi::class)
class SyncSettingsTest : StringSpec({
    "picking a period reports its hours, and off is zero" {
        runComposeUiTest {
            val picked = mutableListOf<Int>()
            setContent {
                WithTestKoin(remember { defaultPreferences() }) {
                    SyncSettings(periodHours = 6, onPeriodSelect = { picked += it }, onOpenHistory = {})
                }
            }

            onNodeWithText(string(Res.string.sync__period_hours, 12)).performClick()
            onNodeWithText(string(Res.string.sync__period_off)).performClick()

            picked shouldBe listOf(12, 0)
        }
    }

    "the history row opens the history" {
        runComposeUiTest {
            val opened = AtomicInteger()
            setContent {
                WithTestKoin(remember { defaultPreferences() }) {
                    SyncSettings(periodHours = 0, onPeriodSelect = {}, onOpenHistory = { opened.incrementAndGet() })
                }
            }

            onNodeWithText(string(Res.string.sync__history)).performClick()

            opened.get() shouldBe 1
        }
    }
})
