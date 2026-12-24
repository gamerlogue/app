@file:Suppress("MatchingDeclarationName")

package it.maicol07.gamerlogue.ui.views.settings.categories

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.settings__import_group_already_present
import gamerlogue.sharedui.generated.resources.settings__import_group_excluded
import gamerlogue.sharedui.generated.resources.settings__import_group_to_review
import gamerlogue.sharedui.generated.resources.settings__import_group_to_update
import gamerlogue.sharedui.generated.resources.settings__import_selected
import it.maicol07.gamerlogue.extensions.expressiveSegmentedColors
import it.maicol07.gamerlogue.services.ExternalService
import it.maicol07.gamerlogue.services.SkippedWrite
import it.maicol07.gamerlogue.ui.components.layout.CollapsibleSectionHeader
import it.maicol07.gamerlogue.ui.components.layout.collapsibleSection
import it.maicol07.gamerlogue.ui.views.library.GameLibraryStatus
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

internal const val EXCLUDED_SECTION = "excluded"

/** The preview rows split by state: importable (confident, new), to update (confident, in the library but changed by
 *  the import), to review (unmatched/low-confidence) and already present. Indices are the original row indices. */
internal data class ImportGroups(
    val toImport: List<IndexedValue<LibraryImportViewModel.Row>>,
    val toUpdate: List<IndexedValue<LibraryImportViewModel.Row>>,
    val toReview: List<IndexedValue<LibraryImportViewModel.Row>>,
    val alreadyPresent: List<IndexedValue<LibraryImportViewModel.Row>>,
    val matchedTitle: StringResource,
)

/**
 * The preview list. Store games come as the state groups; tracker games carry a status, so they come as
 * one section per status (Backlog, Playing, …), each listing its rows in the same state order. Both kinds of
 * section collapse; [expanded] holds the ones toggled, by key: state groups start expanded, statuses as
 * [statusesExpanded] says.
 */
internal fun LazyListScope.importRows(
    groups: ImportGroups,
    service: ExternalService,
    expanded: Map<String, Boolean>,
    statusesExpanded: Boolean,
    onSectionExpanded: (key: String, expanded: Boolean) -> Unit,
    onToggle: (Int) -> Unit,
    onEdit: (Int) -> Unit,
    onConfirm: (Int) -> Unit,
    onOpenStore: (String) -> Unit,
    onShowChanges: (LibraryImportViewModel.Row) -> Unit,
    onChoosePlatforms: (Int, List<Int>) -> Unit,
) {
    val all = buildList {
        addAll(groups.toImport)
        addAll(groups.toUpdate)
        addAll(groups.toReview)
        addAll(groups.alreadyPresent)
    }
    val row: @Composable (IndexedValue<LibraryImportViewModel.Row>, Int, Int) -> Unit =
        { (index, row), position, count ->
            ImportRow(
                row = row,
                indexInGroup = position,
                groupCount = count,
                selectable = row.isSelectable,
                service = service,
                onToggle = { onToggle(index) },
                onEdit = { onEdit(index) },
                onConfirm = { onConfirm(index) },
                onOpenStore = onOpenStore,
                onShowChanges = { onShowChanges(row) },
                onChoosePlatforms = { onChoosePlatforms(index, it) },
            )
        }
    if (all.none { it.value.ref.status != null }) {
        groupSections(groups, expanded, onSectionExpanded, row)
    } else {
        statusSections(all, expanded, statusesExpanded, onSectionExpanded, row)
    }
}

/** What the read left out, each with its reason: only listed, so an entry missing from the import is explained. */
internal fun LazyListScope.excludedSection(excluded: List<SkippedWrite>, expanded: Boolean, onToggle: () -> Unit) =
    collapsibleSection(
        key = EXCLUDED_SECTION,
        rows = excluded.withIndex().toList(),
        rowKey = { "excluded-${it.index}" },
        expanded = expanded,
        header = { shapes, modifier ->
            CollapsibleSectionHeader(
                title = stringResource(Res.string.settings__import_group_excluded, excluded.size),
                icon = null,
                supporting = null,
                expanded = expanded,
                shapes = shapes,
                onToggle = onToggle,
                modifier = modifier,
            )
        },
    ) { (_, item), position, count ->
        SegmentedListItem(
            shapes = ListItemDefaults.segmentedShapes(index = position, count = count),
            colors = ListItemDefaults.expressiveSegmentedColors(),
            supportingContent = { Text(stringResource(item.reason.label)) },
        ) { Text(item.name) }
    }

/** The state groups, each its own section. */
private fun LazyListScope.groupSections(
    groups: ImportGroups,
    expanded: Map<String, Boolean>,
    onSectionExpanded: (key: String, expanded: Boolean) -> Unit,
    row: @Composable (IndexedValue<LibraryImportViewModel.Row>, position: Int, count: Int) -> Unit,
) {
    listOf(
        groups.matchedTitle to groups.toImport,
        Res.string.settings__import_group_to_update to groups.toUpdate,
        Res.string.settings__import_group_to_review to groups.toReview,
        Res.string.settings__import_group_already_present to groups.alreadyPresent,
    ).forEach { (title, rows) ->
        val key = "group-${title.key}"
        val open = expanded[key] ?: true
        collapsibleSection(
            key = key,
            rows = rows,
            expanded = open,
            header = { shapes, modifier ->
                CollapsibleSectionHeader(
                    title = stringResource(title, rows.size),
                    icon = null,
                    supporting = null,
                    expanded = open,
                    shapes = shapes,
                    onToggle = { onSectionExpanded(key, !open) },
                    modifier = modifier,
                )
            },
            rowKey = { "row-${it.index}" },
            row = row,
        )
    }
}

/** One section per status, listing its rows in the state order of [all]. */
private fun LazyListScope.statusSections(
    all: List<IndexedValue<LibraryImportViewModel.Row>>,
    expanded: Map<String, Boolean>,
    expandedByDefault: Boolean,
    onSectionExpanded: (key: String, expanded: Boolean) -> Unit,
    row: @Composable (IndexedValue<LibraryImportViewModel.Row>, position: Int, count: Int) -> Unit,
) {
    // Same fallback as the import: a tracker game with no status of ours lands in the backlog.
    val byStatus = all.groupBy { it.value.ref.status ?: GameLibraryStatus.BACKLOG }
    GameLibraryStatus.entries.forEach { status ->
        val rows = byStatus[status] ?: return@forEach
        val open = expanded[status.name] ?: expandedByDefault
        val selected = rows.count { it.value.included }
        val plural = Res.plurals.settings__import_selected
        collapsibleSection(
            key = "status-${status.name}",
            rows = rows,
            expanded = open,
            header = { shapes, modifier ->
                CollapsibleSectionHeader(
                    title = stringResource(status.displayName),
                    icon = status.icon,
                    supporting = pluralStringResource(plural, selected, selected, rows.size),
                    expanded = open,
                    shapes = shapes,
                    onToggle = { onSectionExpanded(status.name, !open) },
                    modifier = modifier,
                )
            },
            rowKey = { "row-${it.index}" },
            row = row,
        )
    }
}
