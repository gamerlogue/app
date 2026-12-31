// The file is named after the bar, which is its entry point.
@file:Suppress("MatchingDeclarationName")

package it.maicol07.gamerlogue.ui.views.bulk

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.bulk__add_platforms
import gamerlogue.sharedui.generated.resources.bulk__added_to_list
import gamerlogue.sharedui.generated.resources.bulk__already_in_list
import gamerlogue.sharedui.generated.resources.bulk__clear
import gamerlogue.sharedui.generated.resources.bulk__edited
import gamerlogue.sharedui.generated.resources.bulk__edited_partly
import gamerlogue.sharedui.generated.resources.bulk__nothing_to_edit
import gamerlogue.sharedui.generated.resources.bulk__remove_from_library
import gamerlogue.sharedui.generated.resources.bulk__removed
import gamerlogue.sharedui.generated.resources.bulk__select_all
import gamerlogue.sharedui.generated.resources.bulk__selected
import gamerlogue.sharedui.generated.resources.bulk__set_not_owned
import gamerlogue.sharedui.generated.resources.bulk__set_owned
import gamerlogue.sharedui.generated.resources.bulk__set_status
import gamerlogue.sharedui.generated.resources.common__more_options
import gamerlogue.sharedui.generated.resources.common_undo
import gamerlogue.sharedui.generated.resources.lists__add_to_list
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.BookmarkW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.CloseW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.DeleteW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.DevicesW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.Inventory2W500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.MoreVertW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.PlaylistAddW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.SelectAllW500Rounded
import it.maicol07.gamerlogue.data.GameLibraryStatus
import it.maicol07.gamerlogue.services.BulkEdit
import it.maicol07.gamerlogue.services.BulkReport
import it.maicol07.gamerlogue.services.LibraryBulkEditor
import it.maicol07.gamerlogue.ui.components.GroupedMenu
import it.maicol07.gamerlogue.ui.components.TooltipBox
import it.maicol07.gamerlogue.ui.components.layout.AppSnackbar
import it.maicol07.gamerlogue.ui.components.layout.LocalAppSnackbar
import it.maicol07.gamerlogue.ui.components.layout.SnackbarAction
import it.maicol07.gamerlogue.ui.components.layout.snackbarObstacle
import it.maicol07.gamerlogue.ui.navigation.LocalNavigationState
import it.maicol07.gamerlogue.ui.navigation.rootTree.RootNavTree
import it.maicol07.gamerlogue.ui.theme.Dimens
import it.maicol07.gamerlogue.ui.views.auth.isAuthenticated
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/** An action of the selection bar's overflow menu. */
internal class BulkMenuItem(val label: StringResource, val icon: ImageVector, val onClick: () -> Unit)

/**
 * The floating bar acting on the games of [selection], at the bottom of a list while it is active; back leaves the
 * selection. Every list can set a status and add to a list; the signed-in user's library ([inLibrary]) also edits and
 * removes the entries, and [listItems] are the actions of the list itself.
 *
 * [selectableIds] are the games "select all" takes. [onEdit] and [onUndo] tell the list its entries changed.
 */
@Composable
internal fun BoxScope.BulkSelectionBar(
    selection: GameSelection,
    inLibrary: Boolean,
    selectableIds: () -> List<Int>,
    onEdit: (BulkReport) -> Unit,
    onUndo: (BulkReport) -> Unit,
    busy: Boolean = false,
    listItems: List<BulkMenuItem> = emptyList(),
) {
    val viewModel = koinViewModel<BulkEditViewModel>()
    val editor = koinInject<LibraryBulkEditor>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = LocalAppSnackbar.current
    val navigationState = LocalNavigationState.current
    val authenticated = isAuthenticated()
    var listsOpen by remember { mutableStateOf(false) }

    fun signedIn(action: () -> Unit) {
        if (authenticated) action() else navigationState.backStack.add(RootNavTree.Login)
    }

    fun edit(edit: BulkEdit) = signedIn {
        viewModel.edit(edit, selection.ids) { report ->
            if (report.done.isNotEmpty()) {
                selection.clear()
                onEdit(report)
            }
            snackbar.showReport(report) {
                editor.undo(report)
                onUndo(report)
            }
        }
    }

    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = selection.active,
        onBackCompleted = selection::clear,
    )
    AnimatedVisibility(
        selection.active,
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut(),
        modifier = Modifier.align(Alignment.BottomCenter),
    ) {
        SelectionToolbar(
            count = selection.ids.size,
            busy = busy || uiState.running,
            menuItems = listItems + if (inLibrary) {
                libraryItems(
                    onEdit = ::edit,
                    onPickPlatforms = { viewModel.pickPlatforms(selection.ids) },
                )
            } else {
                emptyList()
            },
            onClear = selection::clear,
            onSelectAll = { selection.selectAll(selectableIds()) },
            onStatus = { edit(BulkEdit.SetStatus(it)) },
            onAddToList = { signedIn { listsOpen = true } },
            modifier = Modifier.navigationBarsPadding().padding(Dimens.ItemGap).snackbarObstacle(),
        )
    }
    if (listsOpen) {
        ListPickerSheet(
            title = Res.string.lists__add_to_list,
            excludedListId = null,
            onPick = { list ->
                listsOpen = false
                list.id?.let { listId ->
                    viewModel.addToList(listId, selection.ids) { added, complete ->
                        if (complete) selection.clear()
                        if (added.isNotEmpty()) {
                            snackbar.show(Res.string.bulk__added_to_list, added.size)
                        } else if (complete) {
                            snackbar.show(Res.string.bulk__already_in_list)
                        }
                    }
                }
            },
            onDismiss = { listsOpen = false },
        )
    }
    uiState.platforms?.let { platforms ->
        PlatformsDialog(
            platforms = platforms,
            onConfirm = {
                viewModel.dismissPlatforms()
                edit(BulkEdit.AddPlatforms(it))
            },
            onDismiss = viewModel::dismissPlatforms,
        )
    }
    uiState.confirmation?.let {
        BulkConfirmDialog(it.reason, onConfirm = { viewModel.confirm(it) }, onDismiss = viewModel::dismissConfirmation)
    }
}

private fun libraryItems(onEdit: (BulkEdit) -> Unit, onPickPlatforms: () -> Unit) = listOf(
    BulkMenuItem(Res.string.bulk__set_owned, Icons.Inventory2W500Rounded) { onEdit(BulkEdit.SetOwned(true)) },
    BulkMenuItem(Res.string.bulk__set_not_owned, Icons.CloseW500Rounded) { onEdit(BulkEdit.SetOwned(false)) },
    BulkMenuItem(Res.string.bulk__add_platforms, Icons.DevicesW500Rounded, onPickPlatforms),
    BulkMenuItem(Res.string.bulk__remove_from_library, Icons.DeleteW500Rounded) { onEdit(BulkEdit.Remove) },
)

/** Tells how an edit went, with [onUndo] when it can be taken back. */
private fun AppSnackbar.showReport(report: BulkReport, onUndo: suspend () -> Unit) {
    val action = SnackbarAction(Res.string.common_undo, onUndo).takeIf { report.canUndo }
    val done = report.done.size
    when {
        done == 0 -> show(Res.string.bulk__nothing_to_edit)
        report.unchanged > 0 -> show(Res.string.bulk__edited_partly, done, report.unchanged, action = action)
        report.edit == BulkEdit.Remove -> show(Res.string.bulk__removed, done, action = action)
        else -> show(Res.string.bulk__edited, done, action = action)
    }
}

/** The bar itself: the count between leaving and extending the selection, then the actions, off with nothing selected. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SelectionToolbar(
    count: Int,
    busy: Boolean,
    menuItems: List<BulkMenuItem>,
    onClear: () -> Unit,
    onSelectAll: () -> Unit,
    onStatus: (GameLibraryStatus) -> Unit,
    onAddToList: () -> Unit,
    modifier: Modifier = Modifier,
) = HorizontalFloatingToolbar(
    expanded = true,
    colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(),
    modifier = modifier,
) {
    BarButton(Res.string.bulk__clear, Icons.CloseW500Rounded, enabled = true, onClick = onClear)
    val description = pluralStringResource(Res.plurals.bulk__selected, count, count)
    Text(
        "$count",
        style = MaterialTheme.typography.titleMediumEmphasized,
        modifier = Modifier.align(Alignment.CenterVertically).padding(horizontal = 4.dp).semantics {
            contentDescription = description
            liveRegion = LiveRegionMode.Polite
        },
    )
    BarButton(Res.string.bulk__select_all, Icons.SelectAllW500Rounded, enabled = !busy, onClick = onSelectAll)
    AnimatedContent(busy, transitionSpec = { fadeIn() togetherWith fadeOut() }) { running ->
        if (running) {
            LoadingIndicator(Modifier.size(48.dp))
        } else {
            BarActions(count > 0, menuItems, onStatus, onAddToList)
        }
    }
}

@Composable
private fun BarActions(
    enabled: Boolean,
    menuItems: List<BulkMenuItem>,
    onStatus: (GameLibraryStatus) -> Unit,
    onAddToList: () -> Unit,
) = Row {
    var statusOpen by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    Box {
        BarButton(Res.string.bulk__set_status, Icons.BookmarkW500Rounded, enabled) { statusOpen = true }
        BulkMenu(
            expanded = statusOpen,
            items = GameLibraryStatus.entries.map { status -> BulkMenuItem(status.displayName, status.icon) { onStatus(status) } },
            onDismiss = { statusOpen = false },
        )
    }
    BarButton(Res.string.lists__add_to_list, Icons.PlaylistAddW500Rounded, enabled, onAddToList)
    if (menuItems.isNotEmpty()) {
        Box {
            BarButton(Res.string.common__more_options, Icons.MoreVertW500Rounded, enabled) { menuOpen = true }
            BulkMenu(menuOpen, menuItems, onDismiss = { menuOpen = false })
        }
    }
}

@Composable
private fun BulkMenu(expanded: Boolean, items: List<BulkMenuItem>, onDismiss: () -> Unit) =
    GroupedMenu(expanded = expanded, onDismissRequest = onDismiss) {
        items.forEachIndexed { index, item ->
            DropdownMenuItem(
                text = { Text(stringResource(item.label)) },
                shape = MenuDefaults.itemShape(index, items.size).shape,
                leadingIcon = { Icon(item.icon, contentDescription = null) },
                onClick = {
                    onDismiss()
                    item.onClick()
                },
            )
        }
    }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BarButton(label: StringResource, icon: ImageVector, enabled: Boolean, onClick: () -> Unit) =
    TooltipBox(tooltip = { PlainTooltip { Text(stringResource(label)) } }) {
        IconButton(onClick = onClick, enabled = enabled, shapes = IconButtonDefaults.shapes()) {
            Icon(icon, contentDescription = stringResource(label))
        }
    }
