package it.maicol07.gamerlogue.ui.views.library.components

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.library__delete
import gamerlogue.sharedui.generated.resources.library__save
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.data.LibraryEntrySchema.CompletionStatus
import it.maicol07.gamerlogue.ui.string
import it.maicol07.gamerlogue.ui.views.library.GameLibraryStatus

@OptIn(ExperimentalTestApi::class)
class AddToLibrarySheetControlsTest : StringSpec({
    "every status can be picked for a released game" {
        runComposeUiTest {
            val picked = mutableListOf<GameLibraryStatus>()
            setContent { LibraryStatusSelector(selectedStatus = null, released = true) { picked += it } }

            for (status in GameLibraryStatus.entries) {
                onNodeWithContentDescription(string(status.displayName)).assertIsEnabled()
            }
            onNodeWithContentDescription(string(GameLibraryStatus.COMPLETED.displayName)).performClick()

            picked shouldBe listOf(GameLibraryStatus.COMPLETED)
        }
    }

    "an unreleased game can only go to the backlog" {
        runComposeUiTest {
            setContent { LibraryStatusSelector(selectedStatus = null, released = false) {} }

            for (status in GameLibraryStatus.entries) {
                val node = onNodeWithContentDescription(string(status.displayName))
                if (status == GameLibraryStatus.BACKLOG) node.assertIsEnabled() else node.assertIsNotEnabled()
            }
        }
    }

    "an unreleased game keeps the status it already has" {
        runComposeUiTest {
            setContent { LibraryStatusSelector(selectedStatus = GameLibraryStatus.PLAYING, released = false) {} }

            onNodeWithContentDescription(string(GameLibraryStatus.PLAYING.displayName)).assertIsOn().assertIsEnabled()
            onNodeWithContentDescription(string(GameLibraryStatus.COMPLETED.displayName)).assertIsNotEnabled()
        }
    }

    "the completion can be picked and cleared again" {
        runComposeUiTest {
            val picked = mutableListOf<CompletionStatus?>()
            setContent { CompletionStatusChips(selectedStatus = CompletionStatus.MAIN_STORY, onStatusSelect = { picked += it }) }

            onNodeWithText(string(CompletionStatus.FULL_100.displayName)).performClick()
            onNodeWithText(string(CompletionStatus.MAIN_STORY.displayName)).performClick()

            picked shouldBe listOf(CompletionStatus.FULL_100, null)
        }
    }

    "a new entry has no delete action" {
        runComposeUiTest {
            setContent { ActionsRow(isEditing = false, onDismiss = {}, onDelete = {}, onSave = {}) }

            onNodeWithText(string(Res.string.library__delete)).assertDoesNotExist()
            onNodeWithText(string(Res.string.library__save)).assertIsEnabled()
        }
    }

    "while a save runs the entry cannot also be deleted" {
        runComposeUiTest {
            setContent { ActionsRow(isEditing = true, onDismiss = {}, onDelete = {}, onSave = {}, saveLoading = true) }

            onNodeWithText(string(Res.string.library__delete)).assertIsNotEnabled()
        }
    }

    "while a deletion runs the entry cannot also be saved" {
        runComposeUiTest {
            setContent { ActionsRow(isEditing = true, onDismiss = {}, onDelete = {}, onSave = {}, deleteLoading = true) }

            onNodeWithText(string(Res.string.library__save)).assertIsNotEnabled()
        }
    }
})
