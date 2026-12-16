package it.maicol07.gamerlogue.ui.views.profile

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.common__more_options
import gamerlogue.sharedui.generated.resources.profile__block
import gamerlogue.sharedui.generated.resources.profile__block_confirm_title
import gamerlogue.sharedui.generated.resources.profile__report
import gamerlogue.sharedui.generated.resources.profile__share
import gamerlogue.sharedui.generated.resources.profile__unblock
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.ui.string

@OptIn(ExperimentalTestApi::class)
class OtherUserMenuTest : StringSpec({
    "an unblocked user can be blocked and reported; share only where the platform can" {
        runComposeUiTest {
            setContent { Menu(blocked = false, blockedByMe = false, canShare = false) }
            openMenu()

            onNodeWithText(string(Res.string.profile__block)).assertExists()
            onNodeWithText(string(Res.string.profile__report)).assertExists()
            onNodeWithText(string(Res.string.profile__share)).assertDoesNotExist()
            onNodeWithText(string(Res.string.profile__unblock)).assertDoesNotExist()
        }
    }

    "a user I blocked can be unblocked right away" {
        runComposeUiTest {
            val events = mutableListOf<String>()
            setContent { Menu(blocked = true, blockedByMe = true, canShare = true, onEvent = { events += it }) }
            openMenu()

            onNodeWithText(string(Res.string.profile__block)).assertDoesNotExist()
            onNodeWithText(string(Res.string.profile__unblock)).performClick()

            events shouldBe listOf("unblock")
        }
    }

    "a user who blocked me offers neither block nor unblock" {
        runComposeUiTest {
            setContent { Menu(blocked = true, blockedByMe = false, canShare = true) }
            openMenu()

            onNodeWithText(string(Res.string.profile__share)).assertExists()
            onNodeWithText(string(Res.string.profile__block)).assertDoesNotExist()
            onNodeWithText(string(Res.string.profile__unblock)).assertDoesNotExist()
        }
    }

    "blocking is confirmed before it runs" {
        runComposeUiTest {
            val events = mutableListOf<String>()
            setContent { Menu(blocked = false, blockedByMe = false, canShare = false, onEvent = { events += it }) }
            openMenu()

            onNodeWithText(string(Res.string.profile__block)).performClick()
            events shouldBe emptyList()
            onNodeWithText(string(Res.string.profile__block_confirm_title)).assertExists()
            onAllNodesWithText(string(Res.string.profile__block)).fetchSemanticsNodes().size shouldBe 1
            onNodeWithText(string(Res.string.profile__block)).performClick()

            events shouldBe listOf("block")
            onNodeWithText(string(Res.string.profile__block_confirm_title)).assertDoesNotExist()
        }
    }
})

@OptIn(ExperimentalTestApi::class)
private fun ComposeUiTest.openMenu() {
    onNodeWithContentDescription(string(Res.string.common__more_options)).performClick()
}

@androidx.compose.runtime.Composable
private fun Menu(blocked: Boolean, blockedByMe: Boolean, canShare: Boolean, onEvent: (String) -> Unit = {}) =
    OtherUserMenu(
        onShare = if (canShare) ({ onEvent("share") }) else null,
        blocked = blocked,
        blockedByMe = blockedByMe,
        onBlock = { onEvent("block") },
        onUnblock = { onEvent("unblock") },
        onReport = { onEvent("report") },
    )
