package it.maicol07.gamerlogue.ui.views.list

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.home__empty_section
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldNotBeEmpty
import it.maicol07.gamerlogue.ui.string

@OptIn(ExperimentalTestApi::class)
class GameListResultsTest : StringSpec({
    "an empty list that is still loading shows the loading indicator, not the empty state" {
        runComposeUiTest {
            setContent { Results(GameListViewModel.UiState(loading = true)) }

            onAllNodes(Indeterminate).fetchSemanticsNodes().shouldNotBeEmpty()
            onNodeWithText(string(Res.string.home__empty_section)).assertDoesNotExist()
        }
    }

    "an empty list that finished loading says it found nothing" {
        runComposeUiTest {
            setContent { Results(GameListViewModel.UiState(loading = false)) }

            onNodeWithText(string(Res.string.home__empty_section)).assertExists()
            onAllNodes(Indeterminate).fetchSemanticsNodes().shouldBeEmpty()
        }
    }

    "the header stays above a scope with no games" {
        runComposeUiTest {
            setContent { Results(GameListViewModel.UiState(loading = false)) { Text("The event") } }

            onNodeWithText("The event").assertExists()
            onNodeWithText(string(Res.string.home__empty_section)).assertExists()
        }
    }
})

private val Indeterminate = SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, ProgressBarRangeInfo.Indeterminate)

@Composable
private fun Results(state: GameListViewModel.UiState, header: (@Composable () -> Unit)? = null) = GameListResults(
    uiState = state,
    cardMetadata = { emptyList() },
    showStatus = true,
    onGameClick = {},
    onLoadMore = {},
    header = header,
)
