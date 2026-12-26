package it.maicol07.gamerlogue.ui.views.library

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.translation__approve
import gamerlogue.sharedui.generated.resources.translation__not_now
import gamerlogue.sharedui.generated.resources.translation__use_original
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.services.ExternalService
import it.maicol07.gamerlogue.services.PendingTranslation
import it.maicol07.gamerlogue.services.ai.TranslationLanguage
import it.maicol07.gamerlogue.ui.FakeLocalAi
import it.maicol07.gamerlogue.ui.WithTestKoin
import it.maicol07.gamerlogue.ui.aiPreferences
import it.maicol07.gamerlogue.ui.string

@OptIn(ExperimentalTestApi::class)
class ReviewTranslationDialogTest : StringSpec({
    val pending = PendingTranslation(1, TranslationLanguage.ENGLISH, "Bel gioco.", listOf(ExternalService.STEAM))

    "the translation can be edited, approved, replaced by the original or left for later" {
        val preferences = aiPreferences()
        val settled = mutableListOf<String?>()
        runComposeUiTest {
            setContent {
                WithTestKoin(preferences, FakeLocalAi { "Good game." }) { ReviewTranslationDialog(pending) { settled += it } }
            }
            waitUntil { onAllNodesWithText("Good game.").fetchSemanticsNodes().isNotEmpty() }
            onNodeWithText(string(Res.string.translation__approve)).performClick()

            onNode(hasSetTextAction()).performTextReplacement("Great game.")
            onNodeWithText(string(Res.string.translation__approve)).performClick()

            onNodeWithText(string(Res.string.translation__use_original)).performClick()
            onNodeWithText(string(Res.string.translation__approve)).performClick()

            onNodeWithText(string(Res.string.translation__not_now)).performClick()
            waitForIdle()
            settled shouldBe listOf("Good game.", "Great game.", "Bel gioco.", null)
        }
    }
})
