package it.maicol07.gamerlogue.ui.views.library

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.mohamedrejeb.richeditor.model.RichTextState
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.ai__correct
import gamerlogue.sharedui.generated.resources.ai__find_spoilers
import gamerlogue.sharedui.generated.resources.ai__mark_spoiler
import gamerlogue.sharedui.generated.resources.ai__use_proposal
import gamerlogue.sharedui.generated.resources.common_cancel
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.core.AppPreferences
import it.maicol07.gamerlogue.ui.FakeLocalAi
import it.maicol07.gamerlogue.ui.WithTestKoin
import it.maicol07.gamerlogue.ui.aiPreferences
import it.maicol07.gamerlogue.ui.components.layout.AppSnackbar
import it.maicol07.gamerlogue.ui.components.layout.LocalAppSnackbar
import it.maicol07.gamerlogue.ui.defaultPreferences
import it.maicol07.gamerlogue.ui.string
import org.jetbrains.compose.resources.StringResource

private const val REVIEW = "The king is your father."

@OptIn(ExperimentalTestApi::class)
class ReviewAiActionsTest : StringSpec({
    "a corrected review replaces the text only once accepted" {
        val review = RichTextState().apply { setMarkdown("Grate game.") }
        val preferences = aiPreferences()
        runComposeUiTest {
            showActions(review, FakeLocalAi { "Great game." }, preferences)

            tap(Res.string.ai__correct)
            tap(Res.string.common_cancel)
            waitForIdle()
            review.toMarkdown() shouldBe "Grate game."

            tap(Res.string.ai__correct)
            tap(Res.string.ai__use_proposal)
            waitForIdle()
            review.toMarkdown() shouldBe "Great game."
        }
    }

    "found spoilers propose marking the review" {
        val review = RichTextState().apply { setMarkdown(REVIEW) }
        var marked = false
        val preferences = aiPreferences()
        runComposeUiTest {
            showActions(review, FakeLocalAi { REVIEW }, preferences) { marked = true }

            tap(Res.string.ai__find_spoilers)
            waitUntil { onAllNodesWithText(string(Res.string.ai__mark_spoiler)).fetchSemanticsNodes().isNotEmpty() }
            marked shouldBe false
            tap(Res.string.ai__mark_spoiler)
            waitUntil { marked }
        }
    }

    "with AI off there is no action" {
        runComposeUiTest {
            showActions(RichTextState(), FakeLocalAi(), defaultPreferences())
            onNodeWithText(string(Res.string.ai__correct)).assertDoesNotExist()
        }
    }
})

@OptIn(ExperimentalTestApi::class)
private fun ComposeUiTest.showActions(
    review: RichTextState,
    ai: FakeLocalAi,
    preferences: AppPreferences,
    onMarkAsSpoiler: () -> Unit = {},
) = setContent {
    WithTestKoin(preferences, ai) {
        val scope = rememberCoroutineScope()
        CompositionLocalProvider(LocalAppSnackbar provides remember { AppSnackbar(SnackbarHostState(), scope) }) {
            Column { ReviewAiActions(review, wholeReview = { review.toMarkdown() }, isMarkedAsSpoiler = false, onMarkAsSpoiler) }
        }
    }
}

@OptIn(ExperimentalTestApi::class)
private fun ComposeUiTest.tap(label: StringResource) {
    waitUntil { onAllNodesWithText(string(label)).fetchSemanticsNodes().isNotEmpty() }
    onNodeWithText(string(label)).performClick()
}
