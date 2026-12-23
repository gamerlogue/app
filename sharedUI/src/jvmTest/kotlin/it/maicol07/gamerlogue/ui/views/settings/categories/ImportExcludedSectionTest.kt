package it.maicol07.gamerlogue.ui.views.settings.categories

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.settings__import_group_excluded
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.services.ExternalGameRef
import it.maicol07.gamerlogue.services.ExternalService
import it.maicol07.gamerlogue.services.SkipReason
import it.maicol07.gamerlogue.services.SkippedWrite
import it.maicol07.gamerlogue.ui.string

@OptIn(ExperimentalTestApi::class)
class ImportExcludedSectionTest : StringSpec({
    val demo = SkippedWrite("Narvas Demo", SkipReason.TEST_VERSION)

    "the excluded games are listed with their reason once the section is opened" {
        runComposeUiTest {
            setContent {
                var expanded by remember { mutableStateOf(false) }
                LazyColumn { excludedSection(listOf(demo), expanded) { expanded = !expanded } }
            }

            onNodeWithText(demo.name).assertDoesNotExist()
            onNodeWithText(string(Res.string.settings__import_group_excluded, 1)).performClick()
            onNodeWithText(demo.name).assertExists()
            onNodeWithText(string(SkipReason.TEST_VERSION.label)).assertExists()
        }
    }

    "a hand-off without exclusions drops the ones of the read before" {
        val service = ExternalService.STEAM
        ImportHandoff.put(service, listOf(ExternalGameRef("1")), listOf(demo))
        ImportHandoff.put(service, listOf(ExternalGameRef("2")))
        ImportHandoff.take(service) shouldBe listOf(ExternalGameRef("2"))
        ImportHandoff.takeExcluded(service) shouldBe emptyList()
    }
})
