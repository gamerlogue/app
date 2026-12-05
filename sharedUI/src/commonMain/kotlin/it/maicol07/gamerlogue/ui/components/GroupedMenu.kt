package it.maicol07.gamerlogue.ui.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.MenuDefaults
import androidx.compose.runtime.Composable

/**
 * An M3 Expressive menu holding a single [DropdownMenuGroup]. Its items should take
 * `MenuDefaults.itemShape(index, count).shape` so the group's first and last corners stay rounded.
 */
@Composable
fun GroupedMenu(expanded: Boolean, onDismissRequest: () -> Unit, content: @Composable ColumnScope.() -> Unit) =
    DropdownMenuPopup(expanded = expanded, onDismissRequest = onDismissRequest) {
        DropdownMenuGroup(shapes = MenuDefaults.groupShape(index = 0, count = 1), content = content)
    }
