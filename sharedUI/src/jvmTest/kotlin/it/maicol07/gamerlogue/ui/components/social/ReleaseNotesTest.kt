package it.maicol07.gamerlogue.ui.components.social

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.translation__translate
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.string.shouldContain
import it.maicol07.gamerlogue.ui.FakeLocalAi
import it.maicol07.gamerlogue.ui.WithTestKoin
import it.maicol07.gamerlogue.ui.aiPreferences
import it.maicol07.gamerlogue.ui.components.layout.AppSnackbar
import it.maicol07.gamerlogue.ui.components.layout.LocalAppSnackbar
import it.maicol07.gamerlogue.ui.string

@OptIn(ExperimentalTestApi::class)
class ReleaseNotesTest : StringSpec({
    "release notes are translated as HTML" {
        val preferences = aiPreferences()
        val ai = FakeLocalAi { "<p>Tradotto</p>" }
        runComposeUiTest {
            setContent {
                WithTestKoin(preferences, ai) {
                    val scope = rememberCoroutineScope()
                    CompositionLocalProvider(LocalAppSnackbar provides remember { AppSnackbar(SnackbarHostState(), scope) }) {
                        ReleaseNotesContent("<p>Fixed a crash</p>")
                    }
                }
            }
            waitUntil { onAllNodesWithText(string(Res.string.translation__translate)).fetchSemanticsNodes().isNotEmpty() }
            onNodeWithText(string(Res.string.translation__translate)).performClick()
            waitUntil { onAllNodesWithText("Tradotto").fetchSemanticsNodes().isNotEmpty() }
        }
        ai.prompts.last() shouldContain "<p>Fixed a crash</p>"
    }
})
