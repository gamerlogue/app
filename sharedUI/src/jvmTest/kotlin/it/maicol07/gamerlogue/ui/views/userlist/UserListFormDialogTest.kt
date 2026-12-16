package it.maicol07.gamerlogue.ui.views.userlist

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.lists__delete
import gamerlogue.sharedui.generated.resources.lists__description
import gamerlogue.sharedui.generated.resources.lists__name
import gamerlogue.sharedui.generated.resources.lists__save
import gamerlogue.sharedui.generated.resources.lists__tier_label
import gamerlogue.sharedui.generated.resources.lists__tier_list
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.data.ListTier
import it.maicol07.gamerlogue.data.UserListSchema
import it.maicol07.gamerlogue.ui.string

@OptIn(ExperimentalTestApi::class)
class UserListFormDialogTest : StringSpec({
    "a new list cannot be saved without a name" {
        runComposeUiTest {
            setContent { UserListFormDialog(initial = null, onSave = {}, onDelete = null, onDismiss = {}) }

            onNodeWithText(string(Res.string.lists__save)).assertIsNotEnabled()
            onNodeWithText(string(Res.string.lists__name)).performTextInput("   ")
            onNodeWithText(string(Res.string.lists__save)).assertIsNotEnabled()
            onNodeWithText(string(Res.string.lists__name)).performTextInput("Favourites")
            onNodeWithText(string(Res.string.lists__save)).assertIsEnabled()
        }
    }

    "a name over the limit cannot be saved" {
        runComposeUiTest {
            setContent { UserListFormDialog(initial = null, onSave = {}, onDelete = null, onDismiss = {}) }

            onNodeWithText(string(Res.string.lists__name)).performTextInput("x".repeat(UserListSchema.MAX_NAME_LENGTH + 1))

            onNodeWithText(string(Res.string.lists__save)).assertIsNotEnabled()
        }
    }

    "saving trims the text, drops a blank description and closes the dialog" {
        runComposeUiTest {
            val events = mutableListOf<Any>()
            setContent {
                UserListFormDialog(initial = null, onSave = { events += it }, onDelete = null, onDismiss = { events += "dismiss" })
            }

            onNodeWithText(string(Res.string.lists__name)).performTextInput("  Favourites ")
            onNodeWithText(string(Res.string.lists__description)).performTextInput("   ")
            onNodeWithText(string(Res.string.lists__save)).performClick()

            events shouldBe listOf(
                UserListForm(name = "Favourites", description = null, private = false, ranked = false, tiers = null),
                "dismiss",
            )
        }
    }

    "turning the tier list on starts from the default tiers" {
        runComposeUiTest {
            val saved = mutableListOf<UserListForm>()
            setContent { UserListFormDialog(initial = null, onSave = { saved += it }, onDelete = null, onDismiss = {}) }

            onNodeWithText(string(Res.string.lists__name)).performTextInput("Ranking")
            onNodeWithText(string(Res.string.lists__tier_list)).assertIsOff().performClick()
            onNodeWithText(string(Res.string.lists__save)).performClick()

            saved.single().tiers shouldBe ListTier.defaults()
        }
    }

    "a tier without a name cannot be saved" {
        runComposeUiTest {
            setContent { UserListFormDialog(initial = null, onSave = {}, onDelete = null, onDismiss = {}) }

            onNodeWithText(string(Res.string.lists__name)).performTextInput("Ranking")
            onNodeWithText(string(Res.string.lists__tier_list)).assertIsOff().performClick()
            onNodeWithText(string(Res.string.lists__tier_label, 1)).performTextClearance()

            onNodeWithText(string(Res.string.lists__save)).assertIsNotEnabled()
        }
    }

    "a new list offers no delete" {
        runComposeUiTest {
            setContent { UserListFormDialog(initial = null, onSave = {}, onDelete = null, onDismiss = {}) }

            onNodeWithText(string(Res.string.lists__delete)).assertDoesNotExist()
        }
    }

    "deleting asks first, then closes the form before deleting" {
        runComposeUiTest {
            val events = mutableListOf<String>()
            setContent {
                UserListFormDialog(
                    initial = null,
                    onSave = {},
                    onDelete = { events += "delete" },
                    onDismiss = { events += "dismiss" },
                )
            }

            onNodeWithText(string(Res.string.lists__delete)).performClick()
            events shouldBe emptyList()
            // The confirmation dialog repeats the label: its button is the last one.
            onAllNodesWithText(string(Res.string.lists__delete)).fetchSemanticsNodes().size shouldBe 3
            onAllNodesWithText(string(Res.string.lists__delete))[2].performClick()

            events shouldBe listOf("dismiss", "delete")
        }
    }
})
