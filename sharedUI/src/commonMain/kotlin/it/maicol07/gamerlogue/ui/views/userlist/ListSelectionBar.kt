package it.maicol07.gamerlogue.ui.views.userlist

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.bulk__edited
import gamerlogue.sharedui.generated.resources.bulk__move_to_list
import gamerlogue.sharedui.generated.resources.bulk__moved_to_list
import gamerlogue.sharedui.generated.resources.bulk__removed
import gamerlogue.sharedui.generated.resources.bulk__set_tier
import gamerlogue.sharedui.generated.resources.common_cancel
import gamerlogue.sharedui.generated.resources.common_undo
import gamerlogue.sharedui.generated.resources.lists__remove_game
import gamerlogue.sharedui.generated.resources.lists__unranked
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.DeleteW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.DriveFileMoveW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.TrophyW500Rounded
import it.maicol07.gamerlogue.data.ListTier
import it.maicol07.gamerlogue.data.UserList
import it.maicol07.gamerlogue.extensions.expressiveSegmentedColors
import it.maicol07.gamerlogue.extensions.expressiveSegmentedShapes
import it.maicol07.gamerlogue.ui.components.layout.AppAlertDialog
import it.maicol07.gamerlogue.ui.components.layout.LocalAppSnackbar
import it.maicol07.gamerlogue.ui.components.layout.SnackbarAction
import it.maicol07.gamerlogue.ui.views.bulk.BulkEditViewModel
import it.maicol07.gamerlogue.ui.views.bulk.BulkMenuItem
import it.maicol07.gamerlogue.ui.views.bulk.BulkSelectionBar
import it.maicol07.gamerlogue.ui.views.bulk.GameSelection
import it.maicol07.gamerlogue.ui.views.bulk.ListPickerSheet
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** The selection bar of a list: its owner also moves the games to a tier or another list, and removes them. */
@Composable
internal fun BoxScope.ListSelectionBar(
    list: UserList,
    state: UserListDetailViewModel.UiState,
    viewModel: UserListDetailViewModel,
    selection: GameSelection,
) {
    // The one the bar below uses: both show the same progress.
    val bulkViewModel = koinViewModel<BulkEditViewModel>()
    val snackbar = LocalAppSnackbar.current
    var tiersOpen by remember { mutableStateOf(false) }
    var listsOpen by remember { mutableStateOf(false) }
    val tiers = list.tierList

    BulkSelectionBar(
        selection = selection,
        inLibrary = false,
        selectableIds = { state.items.map { it.gameId } },
        onEdit = {},
        onUndo = {},
        busy = state.busy,
        listItems = if (state.isOwner) {
            listOfNotNull(
                BulkMenuItem(Res.string.bulk__set_tier, Icons.TrophyW500Rounded) { tiersOpen = true }.takeIf { tiers.isNotEmpty() },
                BulkMenuItem(Res.string.bulk__move_to_list, Icons.DriveFileMoveW500Rounded) { listsOpen = true },
                BulkMenuItem(Res.string.lists__remove_game, Icons.DeleteW500Rounded) {
                    viewModel.removeAll(selection.ids) { removed, before ->
                        selection.clear()
                        snackbar.show(
                            Res.string.bulk__removed,
                            removed.size,
                            action = SnackbarAction(Res.string.common_undo) { viewModel.restoreAll(removed, before) },
                        )
                    }
                },
            )
        } else {
            emptyList()
        },
    )
    if (tiersOpen) {
        TierPickerDialog(
            tiers = tiers,
            onPick = { tier ->
                tiersOpen = false
                val count = selection.ids.size
                val before = viewModel.setTier(selection.ids, tier?.id)
                selection.clear()
                snackbar.show(
                    Res.string.bulk__edited,
                    count,
                    action = SnackbarAction(Res.string.common_undo) { viewModel.arrange(before) },
                )
            },
            onDismiss = { tiersOpen = false },
        )
    }
    if (listsOpen) {
        ListPickerSheet(
            title = Res.string.bulk__move_to_list,
            excludedListId = list.id,
            onPick = { target ->
                listsOpen = false
                val gameIds = selection.ids
                target.id?.let { targetId ->
                    bulkViewModel.addToList(targetId, gameIds) { _, complete ->
                        // Only once they are all in the other list, so none is lost halfway.
                        if (complete) {
                            viewModel.removeAll(gameIds) { removed, _ ->
                                selection.clear()
                                snackbar.show(Res.string.bulk__moved_to_list, removed.size)
                            }
                        }
                    }
                }
            },
            onDismiss = { listsOpen = false },
        )
    }
}

/** Picks one of [tiers], or null for unranked. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TierPickerDialog(tiers: List<ListTier>, onPick: (ListTier?) -> Unit, onDismiss: () -> Unit) = AppAlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(Res.string.bulk__set_tier)) },
    text = {
        val choices = tiers + null
        Column(Modifier.verticalScroll(rememberScrollState())) {
            choices.forEachIndexed { index, tier ->
                SegmentedListItem(
                    onClick = { onPick(tier) },
                    shapes = ListItemDefaults.expressiveSegmentedShapes(index, choices.size),
                    colors = ListItemDefaults.expressiveSegmentedColors(),
                    modifier = Modifier.padding(bottom = ListItemDefaults.SegmentedGap),
                ) { Text(tier?.label ?: stringResource(Res.string.lists__unranked)) }
            }
        }
    },
    confirmButton = {
        TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) { Text(stringResource(Res.string.common_cancel)) }
    },
)
