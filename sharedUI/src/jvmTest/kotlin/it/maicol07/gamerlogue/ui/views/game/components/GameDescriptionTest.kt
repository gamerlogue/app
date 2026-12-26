package it.maicol07.gamerlogue.ui.views.game.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import at.released.igdbclient.model.Game
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.game__description_title
import gamerlogue.sharedui.generated.resources.game__no_description
import gamerlogue.sharedui.generated.resources.game__show_less
import gamerlogue.sharedui.generated.resources.game__show_more
import gamerlogue.sharedui.generated.resources.game__storyline_title
import gamerlogue.sharedui.generated.resources.translation__show_original
import gamerlogue.sharedui.generated.resources.translation__translate
import io.kotest.core.spec.style.StringSpec
import it.maicol07.gamerlogue.core.AppPreferences
import it.maicol07.gamerlogue.services.ai.TranslationLanguage
import it.maicol07.gamerlogue.ui.WithTestKoin
import it.maicol07.gamerlogue.ui.aiPreferences
import it.maicol07.gamerlogue.ui.components.layout.AppSnackbar
import it.maicol07.gamerlogue.ui.components.layout.LocalAppSnackbar
import it.maicol07.gamerlogue.ui.defaultPreferences
import it.maicol07.gamerlogue.ui.string

@OptIn(ExperimentalTestApi::class)
class GameDescriptionTest : StringSpec({
    "a game with no text says it has no description" {
        runComposeUiTest {
            setContent { Description(Game(id = 1)) }

            onNodeWithText(string(Res.string.game__no_description)).assertExists()
            onNodeWithText(string(Res.string.game__storyline_title)).assertDoesNotExist()
        }
    }

    "a game with only a storyline shows it without an empty description" {
        runComposeUiTest {
            setContent { Description(Game(id = 1, storyline = "Zagreus escapes.")) }

            onNodeWithText("Zagreus escapes.").assertExists()
            onNodeWithText(string(Res.string.game__description_title)).assertDoesNotExist()
            onNodeWithText(string(Res.string.game__no_description)).assertDoesNotExist()
        }
    }

    "a short text has no toggle" {
        runComposeUiTest {
            setContent { Description(Game(id = 1, summary = "Short.")) }

            onNodeWithText(string(Res.string.game__show_more)).assertDoesNotExist()
        }
    }

    "without a translation engine no translation is offered" {
        runComposeUiTest {
            setContent { Description(Game(id = 1, summary = "Short.")) }

            onNodeWithText(string(Res.string.translation__translate)).assertDoesNotExist()
        }
    }

    "a description is translated, and back" {
        val preferences = aiPreferences()
        preferences.setTranslationLanguage(TranslationLanguage.ITALIAN)
        runComposeUiTest {
            setContent { Description(Game(id = 1, summary = "Short."), preferences) }

            waitUntil { onAllNodesWithText(string(Res.string.translation__translate)).fetchSemanticsNodes().isNotEmpty() }
            onNodeWithText(string(Res.string.translation__translate)).performClick()
            waitUntil { onAllNodesWithText("AI: Short.").fetchSemanticsNodes().isNotEmpty() }
            onNodeWithText(string(Res.string.translation__show_original)).performClick()

            onNodeWithText("Short.").assertExists()
        }
    }

    "a long text is clamped and can be expanded and collapsed again" {
        runComposeUiTest {
            setContent { Description(Game(id = 1, summary = List(15) { "A long line of text." }.joinToString(" "))) }

            onNodeWithText(string(Res.string.game__show_more)).performClick()
            // The card grows with an animation: the toggle moves with it, so let it settle before tapping it again.
            mainClock.advanceTimeBy(AnimationSettleMillis)
            onNodeWithText(string(Res.string.game__show_less)).performScrollTo().performClick()
            mainClock.advanceTimeBy(AnimationSettleMillis)

            onNodeWithText(string(Res.string.game__show_more)).assertExists()
        }
    }
})

private const val AnimationSettleMillis = 2_000L

/** Narrow, so a long text overflows its collapsed lines whatever the test window. */
@Composable
private fun Description(game: Game, preferences: AppPreferences = remember { defaultPreferences() }) = WithTestKoin(preferences) {
    val scope = rememberCoroutineScope()
    CompositionLocalProvider(LocalAppSnackbar provides remember { AppSnackbar(SnackbarHostState(), scope) }) {
        Column(Modifier.width(320.dp).verticalScroll(rememberScrollState())) { GameDescription(game) }
    }
}
