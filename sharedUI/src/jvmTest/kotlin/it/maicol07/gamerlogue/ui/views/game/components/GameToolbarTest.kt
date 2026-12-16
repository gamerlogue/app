package it.maicol07.gamerlogue.ui.views.game.components

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.library__add_to_backlog
import gamerlogue.sharedui.generated.resources.library__add_to_library
import gamerlogue.sharedui.generated.resources.library__add_to_playing
import gamerlogue.sharedui.generated.resources.library__edit_in_library
import gamerlogue.sharedui.generated.resources.library__remove_from_backlog
import gamerlogue.sharedui.generated.resources.library__remove_from_playing
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.ui.string
import it.maicol07.gamerlogue.ui.views.library.GameLibraryStatus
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

    "a change pending on the other list leaves this toggle alone" {
        runComposeUiTest {
            setContent {
                BacklogToggleButton(current = null, pending = GameLibraryStatus.PLAYING, onClick = {})
            }

            onNodeWithContentDescription(string(Res.string.library__add_to_backlog)).assertIsEnabled()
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
