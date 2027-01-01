package it.maicol07.gamerlogue.ui.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.MenuDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot

/**
 * An M3 Expressive menu holding a single [DropdownMenuGroup]. Its items should take
 * `MenuDefaults.itemShape(index, count).shape` so the group's first and last corners stay rounded.
 */
@Composable
fun GroupedMenu(expanded: Boolean, onDismissRequest: () -> Unit, content: @Composable ColumnScope.() -> Unit) =
    DropdownMenuPopup(expanded = expanded, onDismissRequest = onDismissRequest) {
        DropdownMenuGroup(shapes = MenuDefaults.groupShape(index = 0, count = 1), content = content)
    }

/**
 * The items an `AppBarRow` or a `ButtonGroup` has no room for, to list them in a [GroupedMenu]: the menu those open by
 * themselves can only be a plain one, and they don't tell what goes in it. They place the overflow button right after
 * the items that fit; the others are never placed, or keep the position they had before the row shrank.
 */
@Stable
class OverflowMenuState {
    private val items = mutableMapOf<Any, LayoutCoordinates>()
    private var button: LayoutCoordinates? = null

    var isOpen by mutableStateOf(false)

    /** Goes on the row's item for [key]. */
    fun Modifier.overflowItem(key: Any) = onPlaced { items[key] = it }

    /** Goes on the overflow button. */
    fun Modifier.overflowButton() = onPlaced { button = it }

    /** Whether the item for [key] is missing from the row, as of its last layout. */
    fun isHidden(key: Any): Boolean {
        val item = items[key]?.takeIf { it.isAttached } ?: return true
        val end = button?.takeIf { it.isAttached } ?: return false
        return item.positionInRoot().x >= end.positionInRoot().x
    }
}
