package it.maicol07.gamerlogue.ui.views.list

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.gamelist__release_year
import gamerlogue.sharedui.generated.resources.gamelist__reset
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.ui.WithTestKoin
import it.maicol07.gamerlogue.ui.defaultPreferences
import it.maicol07.gamerlogue.ui.string
import java.util.concurrent.atomic.AtomicInteger

@OptIn(ExperimentalTestApi::class)
class ActiveFilterChipsTest : StringSpec({
    "the default filters show no chips" {
        runComposeUiTest {
            setContent { Chips(GameListFilterState()) }

            onAllNodes(hasClickAction()).fetchSemanticsNodes().shouldBeEmpty()
        }
    }

    "a single filter gets its chip but no reset" {
        runComposeUiTest {
            setContent { Chips(GameListFilterState(companyIds = setOf(7))) }

            onNodeWithText("Nintendo").assertExists()
            onNodeWithText(string(Res.string.gamelist__reset)).assertDoesNotExist()
        }
    }

    "with more than one filter a reset chip clears them all" {
        runComposeUiTest {
            val resets = AtomicInteger()
            setContent { Chips(GameListFilterState(companyIds = setOf(7), franchiseIds = setOf(3)), onReset = { resets.incrementAndGet() }) }

            onNodeWithText(string(Res.string.gamelist__reset)).performClick()

            resets.get() shouldBe 1
        }
    }

    "removing a company drops its roles and keeps the other filters" {
        runComposeUiTest {
            val changes = mutableListOf<GameListFilterState>()
            val filter = GameListFilterState(
                companyIds = setOf(7),
                companyRoles = mapOf(7 to setOf(CompanyRole.PUBLISHER)),
                franchiseIds = setOf(3),
            )
            setContent { Chips(filter, onFilterChange = { changes += it }) }

            onNodeWithText("Nintendo").performClick()

            changes shouldBe listOf(filter.copy(companyIds = emptySet(), companyRoles = emptyMap()))
        }
    }

    "an option the sheet never showed is named by its id" {
        runComposeUiTest {
            setContent { Chips(GameListFilterState(keywordIds = setOf(42))) }

            onNodeWithText("42").assertExists()
        }
    }

    "a platform the list was opened on is named by its preset" {
        runComposeUiTest {
            val preset = GameListPreset(GameListPresetType.PLATFORM, 999_999, "Pocket Console")
            setContent { Chips(GameListFilterState(platformIds = setOf(999_999)), preset = preset) }

            onNodeWithText("Pocket Console").assertExists()
        }
    }

    "a release year range shows its bounds and is removed whole" {
        runComposeUiTest {
            val changes = mutableListOf<GameListFilterState>()
            setContent {
                Chips(GameListFilterState(minReleaseYear = 2000, maxReleaseYear = 2010), onFilterChange = { changes += it })
            }
            val label = "${string(Res.string.gamelist__release_year)} 2000–2010"

            onAllNodesWithText(label).fetchSemanticsNodes().size shouldBe 1
            onNodeWithText(label).performClick()

            changes.single().minReleaseYear shouldBe MinReleaseYear
            changes.single().maxReleaseYear shouldBe MaxReleaseYear
        }
    }
})

private val KnownOptions = mapOf(
    FilterSearchTarget.COMPANY to mapOf(7 to NamedSearchResult(7, "Nintendo")),
    FilterSearchTarget.FRANCHISE to mapOf(3 to NamedSearchResult(3, "Zelda")),
)

@Composable
private fun Chips(
    filter: GameListFilterState,
    preset: GameListPreset? = null,
    onFilterChange: (GameListFilterState) -> Unit = {},
    onReset: () -> Unit = {},
) = WithTestKoin(remember { defaultPreferences() }) {
    ActiveFilterChips(
        filterState = filter,
        knownOptions = KnownOptions,
        preset = preset,
        onFilterChange = onFilterChange,
        onReset = onReset,
    )
}
