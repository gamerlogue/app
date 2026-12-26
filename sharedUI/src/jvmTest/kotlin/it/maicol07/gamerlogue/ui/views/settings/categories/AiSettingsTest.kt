package it.maicol07.gamerlogue.ui.views.settings.categories

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.ai__delete
import gamerlogue.sharedui.generated.resources.ai__download
import gamerlogue.sharedui.generated.resources.ai__downloading
import gamerlogue.sharedui.generated.resources.ai__enable
import gamerlogue.sharedui.generated.resources.common_cancel
import io.kotest.core.spec.style.StringSpec
import it.maicol07.gamerlogue.services.ai.LocalModel
import it.maicol07.gamerlogue.ui.WithTestKoin
import it.maicol07.gamerlogue.ui.aiPreferences
import it.maicol07.gamerlogue.ui.defaultPreferences
import it.maicol07.gamerlogue.ui.string

@OptIn(ExperimentalTestApi::class)
class AiSettingsTest : StringSpec({
    "nothing but the switch shows until AI is turned on" {
        val preferences = defaultPreferences()
        runComposeUiTest {
            setContent { WithTestKoin(preferences) { Column { AiSettings() } } }

            onNodeWithText(LocalModel.GEMMA_4_12B.title).assertDoesNotExist()
            onNodeWithText(string(Res.string.ai__enable)).performClick()
            waitUntil { preferences.aiEnabled.value }
            onNodeWithText(LocalModel.GEMMA_4_12B.title).performClick()
            waitUntil { preferences.aiEngine.value == LocalModel.GEMMA_4_12B }

            onNodeWithText(string(Res.string.ai__enable)).performClick()
            waitUntil { !preferences.aiEnabled.value }
            onNodeWithText(LocalModel.GEMMA_4_12B.title).assertDoesNotExist()
        }
    }

    "deleting the chosen model leaves none chosen, and downloading it again chooses it" {
        val preferences = aiPreferences()
        runComposeUiTest {
            setContent { WithTestKoin(preferences) { Column { AiSettings() } } }

            onAllNodesWithContentDescription(string(Res.string.ai__delete)).onFirst().performClick()
            onNode(hasText(string(Res.string.ai__delete)) and hasClickAction()).performClick()
            waitUntil { preferences.aiEngine.value == null }

            onNodeWithContentDescription(string(Res.string.ai__download)).performClick()
            waitUntil { preferences.aiEngine.value == LocalModel.GEMMA_4_E4B }
            onNodeWithText(string(Res.string.ai__downloading, 0)).assertExists()

            onNodeWithContentDescription(string(Res.string.common_cancel)).performClick()
            waitForIdle()
            onNodeWithContentDescription(string(Res.string.ai__download)).assertExists()
        }
    }
})
