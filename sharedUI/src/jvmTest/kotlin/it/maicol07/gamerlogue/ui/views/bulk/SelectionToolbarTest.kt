package it.maicol07.gamerlogue.ui.views.bulk

import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.bulk__remove_from_library
import gamerlogue.sharedui.generated.resources.bulk__set_status
import gamerlogue.sharedui.generated.resources.common__more_options
import gamerlogue.sharedui.generated.resources.library__section_paused
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.DeleteW500Rounded
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.data.GameLibraryStatus
import it.maicol07.gamerlogue.ui.string

@OptIn(ExperimentalTestApi::class)
class SelectionToolbarTest : StringSpec({
    "the actions wait for a game, and the menu only shows where the list has actions of its own" {
        runComposeUiTest {
            setContent { SelectionToolbar(0, false, emptyList(), {}, {}, {}, {}) }

            onNodeWithContentDescription(string(Res.string.bulk__set_status)).assertIsNotEnabled()
            onNodeWithContentDescription(string(Res.string.common__more_options)).assertDoesNotExist()
        }
    }

    "a status and a menu action are picked from their menus" {
        val events = mutableListOf<Any>()
        runComposeUiTest {
            val remove = BulkMenuItem(Res.string.bulk__remove_from_library, Icons.DeleteW500Rounded) { events += "remove" }
            setContent { SelectionToolbar(2, false, listOf(remove), {}, {}, { events += it }, {}) }

            onNodeWithContentDescription(string(Res.string.bulk__set_status)).assertIsEnabled().performClick()
            onNodeWithText(string(Res.string.library__section_paused)).performClick()
            onNodeWithContentDescription(string(Res.string.common__more_options)).performClick()
            onNodeWithText(string(Res.string.bulk__remove_from_library)).performClick()
        }
        events shouldContainExactly listOf(GameLibraryStatus.PAUSED, "remove")
    }

    "a selection survives being saved and restored" {
        val selection = GameSelection().apply {
            start(7)
            toggle(3)
            selectAll(listOf(3, 9))
            toggle(7)
        }
        val saved = with(GameSelection.Saver) { SaverScope { true }.save(selection) }.shouldNotBeNull()
        val restored = GameSelection.Saver.restore(saved).shouldNotBeNull()
        restored.active shouldBe true
        restored.ids shouldBe listOf(3, 9)
    }
})
