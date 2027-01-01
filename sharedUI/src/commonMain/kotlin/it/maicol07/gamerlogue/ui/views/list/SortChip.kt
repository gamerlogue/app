package it.maicol07.gamerlogue.ui.views.list

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.gamelist__group_game
import gamerlogue.sharedui.generated.resources.gamelist__group_library
import gamerlogue.sharedui.generated.resources.gamelist__sort_dir_asc
import gamerlogue.sharedui.generated.resources.gamelist__sort_dir_desc
import gamerlogue.sharedui.generated.resources.gamelist__sort_field
import gamerlogue.sharedui.generated.resources.gamelist__sort_section
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.ArrowDownwardW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.ArrowUpwardW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.SortW500Rounded
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val SortDirection.label
    get() = if (this == SortDirection.DESC) Res.string.gamelist__sort_dir_desc else Res.string.gamelist__sort_dir_asc

private val SortDirection.icon
    get() = if (this == SortDirection.DESC) Icons.ArrowDownwardW500Rounded else Icons.ArrowUpwardW500Rounded

/** One choice of the sort menu and the filter it leads to. */
private class SortOption(
    val label: StringResource,
    val selected: Boolean,
    val result: GameListFilterState,
    val icon: ImageVector? = null,
)

private class SortOptionGroup(val title: StringResource?, val options: List<SortOption>)

/**
 * What the list is sorted by, and the menu to change it. [inLibrary] offers the entry attributes beside the fields of
 * the game; [inSection] says the default sort stands for the section's own order, which has no direction.
 */
@Composable
internal fun SortChip(
    filterState: GameListFilterState,
    inLibrary: Boolean,
    inSection: Boolean,
    onFilterChange: (GameListFilterState) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val sectionOrder = inSection && !filterState.isActive
    val fields = if (inLibrary) libraryFieldGroups(filterState) else listOf(gameFieldGroup(filterState, inSection))
    val groups = if (sectionOrder) fields else fields + directionGroup(filterState, inLibrary)
    val direction = if (inLibrary) filterState.library.sortDirection else filterState.sortDirection
    val label = when {
        sectionOrder -> Res.string.gamelist__sort_section
        inLibrary -> filterState.library.sortField.label
        else -> filterState.sortField.label
    }
    Box(modifier) {
        AssistChip(
            onClick = { expanded = true },
            label = { Text(stringResource(label)) },
            leadingIcon = {
                Icon(
                    Icons.SortW500Rounded,
                    contentDescription = stringResource(Res.string.gamelist__sort_field),
                    modifier = Modifier.size(AssistChipDefaults.IconSize)
                )
            },
            trailingIcon = if (sectionOrder) {
                null
            } else {
                {
                    Icon(
                        direction.icon,
                        contentDescription = stringResource(direction.label),
                        modifier = Modifier.size(AssistChipDefaults.IconSize)
                    )
                }
            },
        )
        DropdownMenuPopup(expanded = expanded, onDismissRequest = { expanded = false }) {
            groups.forEachIndexed { index, group ->
                DropdownMenuGroup(shapes = MenuDefaults.groupShape(index, groups.size)) {
                    group.title?.let { SortGroupTitle(it) }
                    group.options.forEachIndexed { position, option ->
                        SelectableDropdownMenuItem(
                            selected = option.selected,
                            text = { Text(stringResource(option.label)) },
                            leadingIcon = option.icon?.let { icon ->
                                {
                                    Icon(icon, contentDescription = null, modifier = Modifier.size(MenuDefaults.LeadingIconSize))
                                }
                            },
                            shapes = MenuDefaults.itemShape(position, group.options.size),
                            onClick = {
                                expanded = false
                                if (!option.selected) onFilterChange(option.result)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SortGroupTitle(title: StringResource) = Text(
    text = stringResource(title),
    style = MaterialTheme.typography.labelLarge,
    color = MaterialTheme.colorScheme.primary,
    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).semantics { heading() }
)

private fun libraryFieldGroups(filter: GameListFilterState): List<SortOptionGroup> {
    val (entryFields, gameFields) = LibrarySortField.entries.partition { it.gameField == null }
    fun options(fields: List<LibrarySortField>) = fields.map {
        SortOption(it.label, it == filter.library.sortField, filter.copy(library = filter.library.copy(sortField = it)))
    }
    return listOf(
        SortOptionGroup(Res.string.gamelist__group_library, options(entryFields)),
        SortOptionGroup(Res.string.gamelist__group_game, options(gameFields)),
    )
}

private fun gameFieldGroup(filter: GameListFilterState, inSection: Boolean) = SortOptionGroup(
    title = null,
    options = SortField.entries.map {
        if (inSection && it == DefaultFilterState.sortField) {
            SortOption(Res.string.gamelist__sort_section, !filter.isActive, filter.withSortOf(DefaultFilterState))
        } else {
            SortOption(it.label, it == filter.sortField, filter.copy(sortField = it))
        }
    }
)

private fun directionGroup(filter: GameListFilterState, inLibrary: Boolean) = SortOptionGroup(
    title = null,
    options = SortDirection.entries.map {
        SortOption(
            label = it.label,
            selected = it == if (inLibrary) filter.library.sortDirection else filter.sortDirection,
            result = if (inLibrary) filter.copy(library = filter.library.copy(sortDirection = it)) else filter.copy(sortDirection = it),
            icon = it.icon,
        )
    }
)
