package it.maicol07.gamerlogue.ui.views.library.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import at.released.igdbclient.model.Game
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.library__add_to_library
import gamerlogue.sharedui.generated.resources.library__cancel
import gamerlogue.sharedui.generated.resources.library__clear_review_confirm
import gamerlogue.sharedui.generated.resources.library__clear_review_message
import gamerlogue.sharedui.generated.resources.library__clear_review_title
import gamerlogue.sharedui.generated.resources.library__completion_status
import gamerlogue.sharedui.generated.resources.library__completion_status_description
import gamerlogue.sharedui.generated.resources.library__delete
import gamerlogue.sharedui.generated.resources.library__edit_entry
import gamerlogue.sharedui.generated.resources.library__remove_reviewed_confirm
import gamerlogue.sharedui.generated.resources.library__remove_reviewed_message
import gamerlogue.sharedui.generated.resources.library__remove_reviewed_title
import gamerlogue.sharedui.generated.resources.library__save
import gamerlogue.sharedui.generated.resources.library__save_and_continue
import gamerlogue.sharedui.generated.resources.library__save_before_review_message
import gamerlogue.sharedui.generated.resources.library__save_before_review_title
import gamerlogue.sharedui.generated.resources.library__status
import gamerlogue.sharedui.generated.resources.library__status_description
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.CategoryW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.DeleteW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.RateReviewW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.TrophyW500Rounded
import it.maicol07.gamerlogue.auth.AuthTokenProvider
import it.maicol07.gamerlogue.data.GameLibraryStatus
import it.maicol07.gamerlogue.data.LibraryEntry
import it.maicol07.gamerlogue.data.LibraryEntrySchema
import it.maicol07.gamerlogue.ui.components.ButtonProgress
import it.maicol07.gamerlogue.ui.components.ConfirmDialog
import it.maicol07.gamerlogue.ui.components.SingleSelectConnectedButtonGroup
import it.maicol07.gamerlogue.ui.components.TooltipBox
import it.maicol07.gamerlogue.ui.components.layout.AdaptiveModalSheet
import it.maicol07.gamerlogue.ui.components.layout.rememberExpandedSheetState
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** The platforms the signed-in user owns, from their profile, to put first in the sheet. */
@Composable
private fun ownedPlatformIds(): List<Int> {
    val session by koinInject<AuthTokenProvider>().session.collectAsStateWithLifecycle()
    return session.user?.platformsIds.orEmpty()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameAddEditLibrarySheet(
    game: Game,
    onDismiss: () -> Unit,
    /** Opens the review editor on the entry with this id, saved just before. */
    onWriteReview: (String) -> Unit,
    onSave: (LibraryEntry) -> Unit,
    existingData: LibraryEntry? = null,
    ownedPlatformIds: List<Int> = ownedPlatformIds(),
    viewModel: AddToLibrarySheetViewModel = koinViewModel(
        key = "${game.id}_${existingData.hashCode()}",
    ) { parametersOf(game, existingData, ownedPlatformIds) },
    onDelete: () -> Unit = {},
) {
    val status = viewModel.selectedStatus
    val isBacklog = status?.isUnplayed == true
    val isPlayingOrPaused = status == GameLibraryStatus.PLAYING || status == GameLibraryStatus.PAUSED
    val isEditing = existingData != null

    // Dismissing by dropping the sheet out of composition skips the slide-out; every programmatic
    // close (cancel, save, delete) has to animate first and only then let the caller remove it.
    val sheetState = rememberExpandedSheetState()
    val scope = rememberCoroutineScope()
    val dismiss: () -> Unit = {
        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
    }
    var confirmClearReview by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val delete: () -> Unit = {
        viewModel.deleteEntry {
            onDelete()
            dismiss()
        }
    }
    var confirmSaveForReview by remember { mutableStateOf(false) }
    val openReview: (String) -> Unit = {
        onWriteReview(it)
        dismiss()
    }
    val save: () -> Unit = {
        viewModel.saveEntry {
            onSave(it)
            dismiss()
        }
    }

    AdaptiveModalSheet(onDismiss, sheetState = sheetState) {
        LazyColumn(
            modifier = Modifier.weight(1f, fill = false).fillMaxWidth().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            statusSection((game.version_parent ?: game).name, viewModel, isEditing)
            item {
                // Kept enabled while set, so an entry owned before the release can still be unset.
                OwnedSwitch(
                    owned = viewModel.owned,
                    enabled = viewModel.released || viewModel.owned,
                    onOwnedChange = viewModel::changeOwned
                )
            }
            item {
                EditionSection(
                    game = game,
                    editions = viewModel.editions,
                    loading = viewModel.editionsLoading,
                    selected = viewModel.selectedEditions,
                    onToggle = viewModel::toggleEditionSelection,
                )
            }
            item {
                PlatformSection(
                    platforms = viewModel.platforms,
                    wished = status == GameLibraryStatus.BACKLOG && !viewModel.owned,
                    selected = viewModel.selectedPlatforms,
                    owned = viewModel.ownedPlatforms,
                    onToggle = viewModel::togglePlatformSelection,
                    ownedOn = viewModel.ownedOnPlatforms,
                    // Like the owned switch: an unreleased game isn't owned yet, unless it already is.
                    ownedOnEnabled = viewModel.released || viewModel.owned,
                    onToggleOwnedOn = viewModel::toggleOwnedOnPlatform,
                )
            }
            if (!isBacklog) {
                item {
                    Column(modifier = Modifier.animateItem()) {
                        DatesSection(
                            startDate = viewModel.startDate,
                            endDate = viewModel.endDate,
                            onStartDateChange = { viewModel.startDate = it },
                            onEndDateChange = { viewModel.endDate = it },
                            showEndDate = !isPlayingOrPaused,
                        )
                    }
                }
                item {
                    Box(modifier = Modifier.animateItem()) {
                        PlayedTimeFields(viewModel.playedHours, viewModel.playedMinutes)
                    }
                }
            }

            if (!isBacklog && !isPlayingOrPaused) {
                if (!viewModel.detailedReview) {
                    item {
                        Column(modifier = Modifier.animateItem()) {
                            RatingSection(
                                rating = viewModel.rating,
                                onRatingChange = { viewModel.rating = it }
                            )
                        }
                    }
                }
                item {
                    Box(modifier = Modifier.animateItem()) {
                        ReviewRow(existingData, enabled = !viewModel.saveLoading) {
                            if (viewModel.hasChanges) confirmSaveForReview = true else existingData?.id?.let(openReview)
                        }
                    }
                }
            }
        }
        // Outside the list, so saving never takes scrolling to the end of the form.
        Column(
            modifier = Modifier.navigationBarsPadding().imePadding().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            viewModel.error?.let { error ->
                Text(
                    text = stringResource(error),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            ActionsRow(
                saveLoading = viewModel.saveLoading,
                deleteLoading = viewModel.deleteLoading,
                isEditing = isEditing,
                onDismiss = dismiss,
                onDelete = { if (existingData?.hasReview == true) confirmDelete = true else delete() },
                onSave = { if (viewModel.clearsReview) confirmClearReview = true else save() }
            )
        }
    }
    if (confirmDelete) RemoveReviewedEntryDialog(onConfirm = delete, onDismiss = { confirmDelete = false })
    if (confirmClearReview) {
        ConfirmDialog(
            icon = Icons.DeleteW500Rounded,
            title = Res.string.library__clear_review_title,
            message = Res.string.library__clear_review_message,
            confirmLabel = Res.string.library__clear_review_confirm,
            destructive = true,
            onConfirm = save,
            onDismiss = { confirmClearReview = false }
        )
    }
    if (confirmSaveForReview) {
        ConfirmDialog(
            icon = Icons.RateReviewW500Rounded,
            title = Res.string.library__save_before_review_title,
            message = Res.string.library__save_before_review_message,
            confirmLabel = Res.string.library__save_and_continue,
            destructive = false,
            onConfirm = { viewModel.saveForReview(openReview) },
            onDismiss = { confirmSaveForReview = false }
        )
    }
}

/**
 * Asks before deleting an entry with a review: unlike the others, its removal can't be undone,
 * since the review's likes and comments wouldn't come back.
 */
@Composable
fun RemoveReviewedEntryDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) = ConfirmDialog(
    icon = Icons.DeleteW500Rounded,
    title = Res.string.library__remove_reviewed_title,
    message = Res.string.library__remove_reviewed_message,
    confirmLabel = Res.string.library__remove_reviewed_confirm,
    destructive = true,
    onConfirm = onConfirm,
    onDismiss = onDismiss,
)

@Suppress("LongMethod") // A UI tree.
private fun LazyListScope.statusSection(
    gameName: String,
    viewModel: AddToLibrarySheetViewModel,
    isEditing: Boolean
) {
    item {
        Text(
            text = stringResource(
                Res.string.run {
                    if (isEditing) library__edit_entry else library__add_to_library
                },
                gameName
            ),
            style = MaterialTheme.typography.headlineSmall
        )
    }
    item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.CategoryW500Rounded,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(Res.string.library__status),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Text(
                    text = stringResource(Res.string.library__status_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            LibraryStatusSelector(
                selectedStatus = viewModel.selectedStatus,
                released = viewModel.released,
                onSectionStatus = { viewModel.selectedStatus = it }
            )
        }
    }

    // Completion status (only for the COMPLETED section)
    if (viewModel.selectedStatus == GameLibraryStatus.COMPLETED) {
        item("completion_status") {
            Column(
                modifier = Modifier.animateItem(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.TrophyW500Rounded,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(Res.string.library__completion_status),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Text(
                    text = stringResource(Res.string.library__completion_status_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            CompletionStatusChips(
                selectedStatus = viewModel.completionStatus,
                onStatusSelect = { viewModel.completionStatus = it },
                modifier = Modifier.animateItem()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LibraryStatusSelector(
    selectedStatus: GameLibraryStatus?,
    released: Boolean,
    onSectionStatus: (GameLibraryStatus) -> Unit
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        for (section in GameLibraryStatus.entries) {
            TooltipBox(
                tooltip = { PlainTooltip { Text(stringResource(section.displayName)) } }
            ) {
                FilledIconToggleButton(
                    checked = selectedStatus == section,
                    onCheckedChange = { onSectionStatus(section) },
                    // The current status stays enabled, so an existing entry is never locked out.
                    enabled = released || section == GameLibraryStatus.BACKLOG || section == selectedStatus,
                    shapes = IconButtonDefaults.toggleableShapes(),
                    colors = IconButtonDefaults.filledIconToggleButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        checkedContainerColor = MaterialTheme.colorScheme.primary,
                        checkedContentColor = MaterialTheme.colorScheme.onPrimary,
                    )
                ) {
                    Icon(
                        imageVector = section.icon,
                        contentDescription = stringResource(section.displayName)
                    )
                }
            }
        }
    }
}

@Composable
internal fun CompletionStatusChips(
    selectedStatus: LibraryEntrySchema.CompletionStatus?,
    onStatusSelect: (LibraryEntrySchema.CompletionStatus?) -> Unit,
    modifier: Modifier = Modifier
) {
    SingleSelectConnectedButtonGroup(
        options = LibraryEntrySchema.CompletionStatus.entries,
        selected = selectedStatus,
        onSelectedChange = onStatusSelect,
        toggleButtonText = { stringResource(it.displayName) },
        showChecks = true,
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
    )
}

@Composable
internal fun ActionsRow(
    isEditing: Boolean,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onSave: () -> Unit,
    saveLoading: Boolean = false,
    deleteLoading: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        TextButton(
            shapes = ButtonDefaults.shapes(),
            onClick = onDismiss
        ) {
            Text(stringResource(Res.string.library__cancel))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (isEditing) {
                TextButton(
                    shapes = ButtonDefaults.shapes(),
                    enabled = !saveLoading && !deleteLoading,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    onClick = onDelete
                ) {
                    ButtonProgress(deleteLoading) {
                        Text(stringResource(Res.string.library__delete))
                    }
                }
            }
            Button(
                shapes = ButtonDefaults.shapes(),
                enabled = !saveLoading && !deleteLoading,
                onClick = onSave
            ) {
                ButtonProgress(saveLoading) {
                    Text(stringResource(Res.string.library__save))
                }
            }
        }
    }
}
