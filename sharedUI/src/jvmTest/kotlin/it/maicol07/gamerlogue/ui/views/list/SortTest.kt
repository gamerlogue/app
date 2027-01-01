package it.maicol07.gamerlogue.ui.views.list

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import at.released.igdbclient.model.Game
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.gamelist__group_library
import gamerlogue.sharedui.generated.resources.gamelist__sort_dir_asc
import gamerlogue.sharedui.generated.resources.gamelist__sort_dir_desc
import gamerlogue.sharedui.generated.resources.gamelist__sort_field_name
import gamerlogue.sharedui.generated.resources.gamelist__sort_section
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.ui.string

@OptIn(ExperimentalTestApi::class)
class SortTest : StringSpec({
    val games = listOf(
        Game(id = 1, name = "zelda", rating = 70.0),
        Game(id = 2, name = "Axiom Verge"),
        Game(id = 3, name = "Metroid", rating = 90.0),
    )

    "games without a value come last, whichever direction" {
        listOf(1, 2, 3).sortedByGames(games, SortField.USER_RATING, SortDirection.DESC) shouldBe listOf(3, 1, 2)
        listOf(1, 2, 3).sortedByGames(games, SortField.USER_RATING, SortDirection.ASC) shouldBe listOf(1, 3, 2)
    }

    "names ignore the case, and a game IGDB doesn't return stays in the list" {
        listOf(9, 1, 2, 3).sortedByGames(games, SortField.NAME, SortDirection.ASC) shouldBe listOf(2, 3, 1, 9)
    }

    "the library offers the fields of the game beside its own" {
        runComposeUiTest {
            val changes = mutableListOf<GameListFilterState>()
            setContent { SortChip(GameListFilterState(), inLibrary = true, inSection = false, onFilterChange = { changes += it }) }

            onNodeWithContentDescription(string(Res.string.gamelist__sort_dir_desc)).performClick()
            onNodeWithText(string(Res.string.gamelist__group_library)).assertExists()
            onNodeWithText(string(Res.string.gamelist__sort_field_name)).performClick()

            changes shouldBe listOf(GameListFilterState(library = LibraryFilterState(sortField = LibrarySortField.GAME_NAME)))
        }
    }

    "a section's own order has no direction, and choosing it drops the other sort" {
        runComposeUiTest {
            setContent { SortChip(GameListFilterState(), inLibrary = false, inSection = true, onFilterChange = {}) }

            onNodeWithText(string(Res.string.gamelist__sort_section)).performClick()

            onNodeWithText(string(Res.string.gamelist__sort_dir_asc)).assertDoesNotExist()
        }
        runComposeUiTest {
            val changes = mutableListOf<GameListFilterState>()
            val byName = GameListFilterState(sortField = SortField.NAME, sortDirection = SortDirection.ASC)
            setContent { SortChip(byName, inLibrary = false, inSection = true, onFilterChange = { changes += it }) }

            onNodeWithContentDescription(string(Res.string.gamelist__sort_dir_asc)).performClick()
            onNodeWithText(string(Res.string.gamelist__sort_section)).performClick()

            changes shouldBe listOf(GameListFilterState())
        }
    }
})
