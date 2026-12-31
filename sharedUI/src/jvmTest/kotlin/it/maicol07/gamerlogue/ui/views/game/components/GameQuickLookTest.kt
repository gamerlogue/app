package it.maicol07.gamerlogue.ui.views.game.components

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import at.released.igdbclient.model.Game
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.game__open_details
import gamerlogue.sharedui.generated.resources.library__add_to_backlog
import gamerlogue.sharedui.generated.resources.library__add_to_library
import gamerlogue.sharedui.generated.resources.library__add_to_playing
import gamerlogue.sharedui.generated.resources.library__edit_in_library
import gamerlogue.sharedui.generated.resources.library__edit_review
import gamerlogue.sharedui.generated.resources.library__write_review
import gamerlogue.sharedui.generated.resources.lists__add_to_list
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.data.GameLibraryStatus
import it.maicol07.gamerlogue.data.LibraryEntry
import it.maicol07.gamerlogue.ui.WithTestKoin
import it.maicol07.gamerlogue.ui.defaultPreferences
import it.maicol07.gamerlogue.ui.string
import it.maicol07.gamerlogue.ui.views.game.GameDetailViewModel
import java.time.Instant

@OptIn(ExperimentalTestApi::class)
class GameQuickLookTest : StringSpec({
    "until the game is loaded the sheet shows a loading indicator instead of the library actions" {
        runComposeUiTest {
            setContent { Sheet(GameDetailViewModel.UiState(game = null)) }

            onAllNodes(Indeterminate).fetchSemanticsNodes().shouldNotBeEmpty()
            onNodeWithContentDescription(string(Res.string.library__add_to_backlog)).assertDoesNotExist()
            onNodeWithText(string(Res.string.game__open_details)).assertIsEnabled()
        }
    }

    "a loaded game offers its library actions" {
        runComposeUiTest {
            val events = mutableListOf<Any>()
            setContent { Sheet(GameDetailViewModel.UiState(game = Released), onEvent = { events += it }) }

            onNodeWithContentDescription(string(Res.string.library__add_to_backlog)).performClick()
            onNodeWithContentDescription(string(Res.string.library__add_to_library, Released.name)).performClick()
            onNodeWithContentDescription(string(Res.string.lists__add_to_list)).performClick()

            events shouldBe listOf(GameLibraryStatus.BACKLOG, "editor", "lists")
        }
    }

    "the sheet shows the game's summary and library status" {
        runComposeUiTest {
            val entry = LibraryEntry().apply { status = GameLibraryStatus.COMPLETED }
            setContent { Sheet(GameDetailViewModel.UiState(game = Released, libraryEntry = entry)) }

            onNodeWithText("A rogue-like dungeon crawler.").assertExists()
            onNodeWithText(string(GameLibraryStatus.COMPLETED.displayName)).assertExists()
            onNodeWithContentDescription(string(Res.string.library__edit_in_library)).assertExists()
        }
    }

    "both the header and the button open the details" {
        runComposeUiTest {
            val events = mutableListOf<Any>()
            setContent { Sheet(GameDetailViewModel.UiState(game = Released), onEvent = { events += it }) }

            onNodeWithText(Released.name).performClick()
            onNodeWithText(string(Res.string.game__open_details)).performClick()

            events shouldBe listOf("open", "open")
        }
    }

    "until the game is loaded the menu disables the library actions but not the lists" {
        runComposeUiTest {
            setContent { Menu(GameDetailViewModel.UiState(game = null)) }

            onNodeWithText(string(Res.string.game__open_details)).assertIsEnabled()
            onNodeWithText(string(Res.string.library__add_to_backlog)).assertIsNotEnabled()
            onNodeWithText(string(Res.string.library__add_to_playing)).assertIsNotEnabled()
            onNodeWithText(string(Res.string.library__add_to_library, Released.name)).assertIsNotEnabled()
            onNodeWithText(string(Res.string.lists__add_to_list)).assertIsEnabled()
        }
    }

    "an unreleased game cannot be set as playing from the menu" {
        runComposeUiTest {
            setContent { Menu(GameDetailViewModel.UiState(game = Unreleased), game = Unreleased) }

            onNodeWithText(string(Res.string.library__add_to_playing)).assertIsNotEnabled()
            onNodeWithText(string(Res.string.library__add_to_backlog)).assertIsEnabled()
        }
    }

    "the menu edits a game already in the library" {
        runComposeUiTest {
            val entry = LibraryEntry().apply { status = GameLibraryStatus.BACKLOG }
            val events = mutableListOf<Any>()
            setContent { Menu(GameDetailViewModel.UiState(game = Released, libraryEntry = entry), onEvent = { events += it }) }

            onNodeWithText(string(Res.string.library__edit_in_library)).performClick()

            events shouldBe listOf("editor")
        }
    }

    "a finished game offers its review in place of the playing toggle" {
        runComposeUiTest {
            val entry = LibraryEntry().apply { status = GameLibraryStatus.COMPLETED }
            val events = mutableListOf<Any>()
            setContent { Sheet(GameDetailViewModel.UiState(game = Released, libraryEntry = entry), onEvent = { events += it }) }

            onNodeWithContentDescription(string(Res.string.library__add_to_playing)).assertDoesNotExist()
            onNodeWithContentDescription(string(Res.string.library__write_review)).performClick()

            events shouldBe listOf("review")
        }
    }

    "the menu edits the review of a finished game" {
        runComposeUiTest {
            val entry = LibraryEntry().apply {
                status = GameLibraryStatus.ABANDONED
                review = "Too hard."
            }
            val events = mutableListOf<Any>()
            setContent { Menu(GameDetailViewModel.UiState(game = Released, libraryEntry = entry), onEvent = { events += it }) }

            onNodeWithText(string(Res.string.library__edit_review)).performClick()

            events shouldBe listOf("review")
        }
    }

    "a game not finished yet has no review action" {
        runComposeUiTest {
            val entry = LibraryEntry().apply { status = GameLibraryStatus.PLAYING }
            setContent { Menu(GameDetailViewModel.UiState(game = Released, libraryEntry = entry)) }

            onNodeWithText(string(Res.string.library__write_review)).assertDoesNotExist()
        }
    }

    "each menu item reports its own action" {
        runComposeUiTest {
            val events = mutableListOf<Any>()
            setContent { Menu(GameDetailViewModel.UiState(game = Released), onEvent = { events += it }) }

            onNodeWithText(string(Res.string.game__open_details)).performClick()
            onNodeWithText(string(Res.string.library__add_to_playing)).performClick()
            onNodeWithText(string(Res.string.lists__add_to_list)).performClick()

            events shouldBe listOf("open", GameLibraryStatus.PLAYING, "lists")
        }
    }
})

private val Released = Game(
    id = 1,
    name = "Hades",
    summary = "A rogue-like dungeon crawler.",
    first_release_date = Instant.parse("2020-09-17T00:00:00Z"),
)
private val Unreleased = Game(id = 2, name = "Hades III", first_release_date = Instant.parse("2999-01-01T00:00:00Z"))

private val Indeterminate =
    SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, ProgressBarRangeInfo.Indeterminate)

/** The game carries no cover, so the header loads no remote image. */
@Composable
private fun Sheet(uiState: GameDetailViewModel.UiState, onEvent: (Any) -> Unit = {}) =
    WithTestKoin(remember { defaultPreferences() }) {
        QuickLookContent(
            game = uiState.game ?: Released,
            uiState = uiState,
            onOpen = { onEvent("open") },
            onToggle = { onEvent(it) },
            onEditor = { onEvent("editor") },
            onReview = { onEvent("review") },
            onLists = { onEvent("lists") },
            onSelect = null,
        )
    }

@Composable
private fun Menu(uiState: GameDetailViewModel.UiState, game: Game = Released, onEvent: (Any) -> Unit = {}) = Column {
    GameContextMenuItems(
        game = game,
        uiState = uiState,
        onOpen = { onEvent("open") },
        onToggle = { onEvent(it) },
        onEditor = { onEvent("editor") },
        onReview = { onEvent("review") },
        onLists = { onEvent("lists") },
        onSelect = null,
    )
}
