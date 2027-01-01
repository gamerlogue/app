package it.maicol07.gamerlogue.ui.views.game.components

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.NativeClipboard
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.rightClick
import androidx.compose.ui.test.v2.runComposeUiTest
import at.released.igdbclient.model.Company
import at.released.igdbclient.model.Franchise
import at.released.igdbclient.model.Game
import at.released.igdbclient.model.GameStatus
import at.released.igdbclient.model.InvolvedCompany
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.common_copied
import gamerlogue.sharedui.generated.resources.common_copy
import gamerlogue.sharedui.generated.resources.game__details_developers
import gamerlogue.sharedui.generated.resources.game__details_franchise
import gamerlogue.sharedui.generated.resources.game__details_status
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.ui.components.layout.AppSnackbar
import it.maicol07.gamerlogue.ui.components.layout.LocalAppSnackbar
import it.maicol07.gamerlogue.ui.string
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable

/** Keeps what is copied, away from the system clipboard. */
@OptIn(ExperimentalComposeUiApi::class)
private class FakeClipboard : Clipboard {
    private var entry: ClipEntry? = null
    @Suppress("OVERRIDE_DEPRECATION")
    override val nativeClipboard: NativeClipboard get() = error("Unused")
    val text get() = (entry?.nativeClipEntry as Transferable?)?.getTransferData(DataFlavor.stringFlavor)

    override suspend fun getClipEntry() = entry
    override suspend fun setClipEntry(clipEntry: ClipEntry?) {
        entry = clipEntry
    }
}

@OptIn(ExperimentalTestApi::class)
class GameDetailsListTest : StringSpec({
    val game = Game(
        id = 1,
        game_status = GameStatus(id = 99, status = "Cancelled"),
        involved_companies = listOf(InvolvedCompany(company = Company(id = 1, name = "Valve"), developer = true)),
        franchises = listOf(Franchise(id = 1, name = "Portal"), Franchise(id = 2, name = "Half-Life")),
    )

    fun ComposeUiTest.show(clipboard: Clipboard, onOpen: () -> Unit) = setContent {
        val scope = rememberCoroutineScope()
        val snackbar = remember { AppSnackbar(SnackbarHostState(), scope) }
        CompositionLocalProvider(LocalClipboard provides clipboard, LocalAppSnackbar provides snackbar) {
            GameDetailsList(game, onGameClick = {}, onPresetClick = { onOpen() })
            snackbar.Host()
        }
    }

    "a right click copies the value and says so without opening the row, a click still opens it" {
        runComposeUiTest {
            val clipboard = FakeClipboard()
            var opened = 0
            show(clipboard) { opened++ }
            val row = onNodeWithText(string(Res.string.game__details_developers))

            row.performMouseInput { rightClick() }
            onNodeWithText(string(Res.string.common_copy)).performClick()
            waitUntil { clipboard.text == "Valve" }
            waitUntil { onAllNodesWithText(string(Res.string.common_copied)).fetchSemanticsNodes().isNotEmpty() }

            opened shouldBe 0
            onNodeWithText(string(Res.string.common_copy)).assertDoesNotExist()

            row.performClick()
            opened shouldBe 1
        }
    }

    "a long press copies every value of a row that only sums them up" {
        runComposeUiTest {
            val clipboard = FakeClipboard()
            show(clipboard) {}

            onNodeWithText(string(Res.string.game__details_franchise)).performTouchInput { longClick() }
            onNodeWithText(string(Res.string.common_copy)).performClick()
            waitForIdle()

            clipboard.text shouldBe "Portal, Half-Life"
        }
    }

    "a click on a row that opens nothing offers to copy it" {
        runComposeUiTest {
            show(FakeClipboard()) {}

            onNodeWithText(string(Res.string.game__details_status)).performClick()

            onNodeWithText(string(Res.string.common_copy)).assertExists()
        }
    }
})
