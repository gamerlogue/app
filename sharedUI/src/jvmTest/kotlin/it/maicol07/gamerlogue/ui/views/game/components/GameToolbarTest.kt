package it.maicol07.gamerlogue.ui.views.game.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.library__add_to_backlog
import gamerlogue.sharedui.generated.resources.library__add_to_library
import gamerlogue.sharedui.generated.resources.library__add_to_playing
import gamerlogue.sharedui.generated.resources.library__completed_edit
import gamerlogue.sharedui.generated.resources.library__edit_in_library
import gamerlogue.sharedui.generated.resources.library__mark_completed
import gamerlogue.sharedui.generated.resources.library__remove_from_backlog
import gamerlogue.sharedui.generated.resources.library__remove_from_playing
import gamerlogue.sharedui.generated.resources.lists__add_to_list
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.comparables.shouldBeGreaterThanOrEqualTo
import io.kotest.matchers.comparables.shouldBeLessThanOrEqualTo
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.data.GameLibraryStatus
import it.maicol07.gamerlogue.ui.components.layout.AppSnackbar
import it.maicol07.gamerlogue.ui.components.layout.LocalAppSnackbar
import it.maicol07.gamerlogue.ui.string
import java.util.concurrent.atomic.AtomicInteger

@OptIn(ExperimentalTestApi::class)
class GameToolbarTest : StringSpec({
    "the backlog toggle offers to add a game that is in no list" {
        runComposeUiTest {
            setContent { BacklogToggleButton(current = null, pending = null, onClick = {}) }

            onNodeWithContentDescription(string(Res.string.library__add_to_backlog))
                .assertIsOff()
                .assertIsEnabled()
        }
    }

    "the backlog toggle offers to remove a backlog game" {
        runComposeUiTest {
            setContent { BacklogToggleButton(current = GameLibraryStatus.BACKLOG, pending = null, onClick = {}) }

            onNodeWithContentDescription(string(Res.string.library__remove_from_backlog))
                .assertIsOn()
                .assertIsEnabled()
        }
    }

    "the backlog toggle is inert for a game that is in another list" {
        runComposeUiTest {
            setContent { BacklogToggleButton(current = GameLibraryStatus.COMPLETED, pending = null, onClick = {}) }

            onNodeWithContentDescription(string(Res.string.library__add_to_backlog)).assertIsNotEnabled()
        }
    }

    "a pending backlog change replaces the icon and blocks another click" {
        runComposeUiTest {
            val clicks = AtomicInteger()
            setContent {
                BacklogToggleButton(current = null, pending = GameLibraryStatus.BACKLOG, onClick = { clicks.incrementAndGet() })
            }

            onNodeWithContentDescription(string(Res.string.library__add_to_backlog)).assertDoesNotExist()
            clicks.get() shouldBe 0
        }
    }

    "a change pending on another list disables this toggle without replacing its icon" {
        runComposeUiTest {
            setContent {
                BacklogToggleButton(current = null, pending = GameLibraryStatus.PLAYING, onClick = {})
            }

            onNodeWithContentDescription(string(Res.string.library__add_to_backlog)).assertIsNotEnabled()
        }
    }

    "the backlog toggle reports the click" {
        runComposeUiTest {
            val clicks = AtomicInteger()
            setContent { BacklogToggleButton(current = null, pending = null, onClick = { clicks.incrementAndGet() }) }

            onNodeWithContentDescription(string(Res.string.library__add_to_backlog)).performClick()

            clicks.get() shouldBe 1
        }
    }

    "an unreleased game cannot be set as playing" {
        runComposeUiTest {
            setContent {
                PlayingToggleButton(current = null, released = false, pending = null, onClick = {})
            }

            onNodeWithContentDescription(string(Res.string.library__add_to_playing)).assertIsNotEnabled()
        }
    }

    "a released game can be set as playing" {
        runComposeUiTest {
            setContent {
                PlayingToggleButton(current = null, released = true, pending = null, onClick = {})
            }

            onNodeWithContentDescription(string(Res.string.library__add_to_playing)).assertIsEnabled()
        }
    }

    "an unreleased game that is already playing can still be removed" {
        runComposeUiTest {
            setContent {
                PlayingToggleButton(
                    current = GameLibraryStatus.PLAYING,
                    released = false,
                    pending = null,
                    onClick = {}
                )
            }

            onNodeWithContentDescription(string(Res.string.library__remove_from_playing))
                .assertIsOn()
                .assertIsEnabled()
        }
    }

    "a released game can be started from any unplayed status or from a pause, not once finished" {
        val startable = GameLibraryStatus.entries.filter { canTogglePlaying(it, released = true) }

        startable shouldBe listOf(
            GameLibraryStatus.PLAYING,
            GameLibraryStatus.PAUSED,
            GameLibraryStatus.BACKLOG,
            GameLibraryStatus.OWNED
        )
    }

    "an unreleased game can be neither collected nor completed" {
        canToggleCollection(current = null, released = false) shouldBe false
        canToggleCollection(GameLibraryStatus.BACKLOG, released = false) shouldBe false
        canToggleCollection(GameLibraryStatus.BACKLOG, released = true) shouldBe true
        canComplete(current = null, released = false) shouldBe false
        canComplete(GameLibraryStatus.PLAYING, released = true) shouldBe true
    }

    "a completed game is edited rather than removed" {
        runComposeUiTest {
            val completions = AtomicInteger()
            val edits = AtomicInteger()
            setContent {
                CompletedButton(
                    current = GameLibraryStatus.COMPLETED,
                    released = true,
                    pending = null,
                    onComplete = { completions.incrementAndGet() },
                    onEdit = { edits.incrementAndGet() }
                )
            }

            onNodeWithContentDescription(string(Res.string.library__completed_edit)).assertIsOn().performClick()

            completions.get() shouldBe 0
            edits.get() shouldBe 1
        }
    }

    "every action fits the width of a compact phone" {
        runComposeUiTest {
            val toggled = mutableListOf<GameLibraryStatus>()
            setContent {
                val snackbar = rememberCoroutineScope().let { scope -> remember { AppSnackbar(SnackbarHostState(), scope) } }
                CompositionLocalProvider(LocalAppSnackbar provides snackbar) {
                    Box(Modifier.width(360.dp)) {
                        GameToolbar(
                            expanded = true,
                            gameName = "Hades",
                            currentGameStatus = null,
                            released = true,
                            pendingStatus = null,
                            hasReview = false,
                            onToggle = { toggled += it },
                            onAddClick = {},
                            onReviewClick = {},
                            onAddToListClick = {},
                        )
                    }
                }
            }

            val first = onNodeWithContentDescription(string(Res.string.library__add_to_backlog)).getUnclippedBoundsInRoot()
            val last = onNodeWithContentDescription(string(Res.string.lists__add_to_list)).getUnclippedBoundsInRoot()
            first.left shouldBeGreaterThanOrEqualTo 0.dp
            last.right shouldBeLessThanOrEqualTo 360.dp
            (last.right - last.left) shouldBeGreaterThanOrEqualTo 40.dp

            onNodeWithContentDescription(string(Res.string.library__mark_completed)).performClick()
            toggled shouldBe listOf(GameLibraryStatus.COMPLETED)
        }
    }

    "the primary action names the game it adds" {
        runComposeUiTest {
            val clicks = AtomicInteger()
            setContent { GameToolbarAddButton("Hades", inLibrary = false, onClick = { clicks.incrementAndGet() }) }

            onNodeWithContentDescription(string(Res.string.library__add_to_library, "Hades")).performClick()

            clicks.get() shouldBe 1
        }
    }

    "the primary action turns into an edit button for a game in the library" {
        runComposeUiTest {
            setContent { GameToolbarAddButton("Hades", inLibrary = true, onClick = {}) }

            onNodeWithContentDescription(string(Res.string.library__edit_in_library)).assertExists()
        }
    }
})
