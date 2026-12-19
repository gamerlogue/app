package it.maicol07.gamerlogue.ui.views.list

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertRangeInfoEquals
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.gamelist__columns_auto
import gamerlogue.sharedui.generated.resources.gamelist__columns_count
import gamerlogue.sharedui.generated.resources.gamelist__sort_dir_asc
import gamerlogue.sharedui.generated.resources.gamelist__sort_dir_desc
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.ui.pluralString
import it.maicol07.gamerlogue.ui.string

@OptIn(ExperimentalTestApi::class)
class FilterSheetControlsTest : StringSpec({
    "the sort direction button flips the direction it shows" {
        runComposeUiTest {
            val picked = mutableListOf<SortDirection>()
            setContent { SortDirectionButton(SortDirection.DESC, enabled = true) { picked += it } }

            onNodeWithContentDescription(string(Res.string.gamelist__sort_dir_desc)).performClick()

            picked shouldBe listOf(SortDirection.ASC)
        }

        runComposeUiTest {
            val picked = mutableListOf<SortDirection>()
            setContent { SortDirectionButton(SortDirection.ASC, enabled = true) { picked += it } }

            onNodeWithContentDescription(string(Res.string.gamelist__sort_dir_asc)).performClick()

            picked shouldBe listOf(SortDirection.DESC)
        }
    }

    "the sort direction cannot change while it does not apply" {
        runComposeUiTest {
            setContent { SortDirectionButton(SortDirection.DESC, enabled = false) {} }

            onNodeWithContentDescription(string(Res.string.gamelist__sort_dir_desc)).assertIsNotEnabled()
        }
    }

    "dragging the column slider reports whole columns" {
        runComposeUiTest {
            val counts = mutableListOf<Int?>()
            setContent { Column { GridColumnsSection(columnCount = 3) { counts += it } } }

            onNode(Slider).performSemanticsAction(SemanticsActions.SetProgress) { it(5f) }

            counts shouldBe listOf(5)
        }
    }

    "the stop below one column switches the grid to automatic" {
        runComposeUiTest {
            val counts = mutableListOf<Int?>()
            setContent { Column { GridColumnsSection(columnCount = null) { counts += it } } }

            onNodeWithText(string(Res.string.gamelist__columns_auto)).assertExists()
            onNode(Slider).performSemanticsAction(SemanticsActions.SetProgress) { it(2f) }
            onNode(Slider).performSemanticsAction(SemanticsActions.SetProgress) { it(0f) }

            counts shouldBe listOf(2, null)
        }
    }

    "the column slider follows a change made elsewhere, such as a reset" {
        runComposeUiTest {
            val count = mutableIntStateOf(6)
            setContent { Column { GridColumnsSection(columnCount = count.intValue) {} } }

            count.intValue = 3
            waitForIdle()

            onNodeWithText(pluralString(Res.plurals.gamelist__columns_count, 3, 3)).assertExists()
            onNode(Slider).assertRangeInfoEquals(
                ProgressBarRangeInfo(3f, (MinColumns - 1).toFloat()..MaxColumns.toFloat(), MaxColumns - MinColumns)
            )
        }
    }
})

private val Slider = SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress) and
    SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)
