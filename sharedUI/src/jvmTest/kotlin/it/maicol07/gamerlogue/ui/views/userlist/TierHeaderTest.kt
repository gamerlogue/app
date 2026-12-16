package it.maicol07.gamerlogue.ui.views.userlist

import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.lists__count_games
import gamerlogue.sharedui.generated.resources.lists__unranked
import io.kotest.core.spec.style.StringSpec
import it.maicol07.gamerlogue.data.ListTier
import it.maicol07.gamerlogue.ui.pluralString
import it.maicol07.gamerlogue.ui.string

@OptIn(ExperimentalTestApi::class)
class TierHeaderTest : StringSpec({
    "a tier shows its label and how many games it holds" {
        runComposeUiTest {
            setContent { TierHeader(ListTier.at(0, "s", "S"), count = 3, modifier = Modifier) }

            onNodeWithText("S").assertExists()
            onNodeWithText(pluralString(Res.plurals.lists__count_games, 3, 3)).assertExists()
        }
    }

    "games in no tier sit under the unranked header" {
        runComposeUiTest {
            setContent { TierHeader(tier = null, count = 1, modifier = Modifier) }

            onNodeWithText(string(Res.string.lists__unranked)).assertExists()
            onNodeWithText(pluralString(Res.plurals.lists__count_games, 1, 1)).assertExists()
        }
    }

    "a tier with a color that is not hex still renders on the fallback color" {
        runComposeUiTest {
            setContent { TierHeader(ListTier("x", "X", "not-a-color"), count = 0, modifier = Modifier) }

            onNodeWithText("X").assertExists()
        }
    }
})
