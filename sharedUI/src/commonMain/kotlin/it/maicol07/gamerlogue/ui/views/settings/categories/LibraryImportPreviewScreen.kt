package it.maicol07.gamerlogue.ui.views.settings.categories

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import at.released.igdbclient.model.Game
import at.released.igdbclient.model.IgdbImageSize
import at.released.igdbclient.util.igdbImageUrl
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.common_clear
import gamerlogue.sharedui.generated.resources.home__empty_section
import gamerlogue.sharedui.generated.resources.settings__id_sync_matches
import gamerlogue.sharedui.generated.resources.settings__import_accept_match
import gamerlogue.sharedui.generated.resources.settings__import_already_present
import gamerlogue.sharedui.generated.resources.settings__import_change_match
import gamerlogue.sharedui.generated.resources.settings__import_confirm
import gamerlogue.sharedui.generated.resources.settings__import_confirm_match
import gamerlogue.sharedui.generated.resources.settings__import_deselect_all
import gamerlogue.sharedui.generated.resources.settings__import_done
import gamerlogue.sharedui.generated.resources.settings__import_finish
import gamerlogue.sharedui.generated.resources.settings__import_group_to_import
import gamerlogue.sharedui.generated.resources.settings__import_hint
import gamerlogue.sharedui.generated.resources.settings__import_library_title
import gamerlogue.sharedui.generated.resources.settings__import_no_match
import gamerlogue.sharedui.generated.resources.settings__import_platform
import gamerlogue.sharedui.generated.resources.settings__import_removed_locally
import gamerlogue.sharedui.generated.resources.settings__import_saving
import gamerlogue.sharedui.generated.resources.settings__import_saving_count
import gamerlogue.sharedui.generated.resources.settings__import_saving_hint
import gamerlogue.sharedui.generated.resources.settings__import_search_failed
import gamerlogue.sharedui.generated.resources.settings__import_search_hint
import gamerlogue.sharedui.generated.resources.settings__import_searching
import gamerlogue.sharedui.generated.resources.settings__import_select_all
import gamerlogue.sharedui.generated.resources.settings__import_selected
import gamerlogue.sharedui.generated.resources.settings__import_show_changes
import gamerlogue.sharedui.generated.resources.settings__import_source
import gamerlogue.sharedui.generated.resources.settings__import_to_update
import gamerlogue.sharedui.generated.resources.settings__import_updated
import gamerlogue.sharedui.generated.resources.settings__library_import_apply
import gamerlogue.sharedui.generated.resources.settings__library_sync_apply
import gamerlogue.sharedui.generated.resources.settings__library_sync_continue
import gamerlogue.sharedui.generated.resources.settings__open_store
import gamerlogue.sharedui.generated.resources.settings__service_platform_all
import gamerlogue.sharedui.generated.resources.settings__service_resync_ids
import gamerlogue.sharedui.generated.resources.settings__sync_title_sync_library
import gamerlogue.sharedui.generated.resources.settings__wishlist_preview_title
import io.github.fopwoc.nav3ksp.annotation.Branch
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.CheckCircleW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.CheckW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.CloseW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.EditW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.JoystickW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.OpenInNewW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.SearchOffW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.SearchW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.VisibilityW500Rounded
import it.maicol07.gamerlogue.extensions.expressiveSegmentedColors
import it.maicol07.gamerlogue.extensions.igdb.platformNames
import it.maicol07.gamerlogue.extensions.openURL
import it.maicol07.gamerlogue.services.ExternalService
import it.maicol07.gamerlogue.services.PC_PLATFORM_NAMES
import it.maicol07.gamerlogue.ui.components.EmptyState
import it.maicol07.gamerlogue.ui.components.GroupedMenu
import it.maicol07.gamerlogue.ui.components.HintCard
import it.maicol07.gamerlogue.ui.components.RemoteImage
import it.maicol07.gamerlogue.ui.components.StatusMessage
import it.maicol07.gamerlogue.ui.components.labelRes
import it.maicol07.gamerlogue.ui.components.layout.AppTopBar
import it.maicol07.gamerlogue.ui.components.layout.ScreenScaffold
import it.maicol07.gamerlogue.ui.navigation.DetailPaneMetadata
import it.maicol07.gamerlogue.ui.navigation.LocalNavigationState
import it.maicol07.gamerlogue.ui.navigation.RootTree
import it.maicol07.gamerlogue.ui.navigation.rootTree.RootNavTree
import it.maicol07.gamerlogue.ui.views.list.GamePick
import it.maicol07.gamerlogue.ui.views.list.GamePickEffect
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Branch(RootTree::class, metadata = DetailPaneMetadata::class)
@Composable
fun LibraryImportPreviewView(service: ExternalService, mode: ImportMode) {
    val navigationState = LocalNavigationState.current
    val title = when (mode) {
        ImportMode.OWNED, ImportMode.TRACKED -> Res.string.settings__import_library_title
        ImportMode.WISHLIST -> Res.string.settings__wishlist_preview_title
        ImportMode.SYNC -> Res.string.settings__sync_title_sync_library
        ImportMode.ID_SYNC -> Res.string.settings__service_resync_ids
    }
    val viewModel: LibraryImportViewModel = koinViewModel(parameters = { parametersOf(service, mode) })
    // A tracker only pulled from imports its library rather than syncing it.
    val pullOnly = mode == ImportMode.SYNC && !viewModel.writesLibrary
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val onDone: () -> Unit = { navigationState.backStack.removeLastOrNull() }
    val pickRequest = "sync-match-${service.name}-${mode.name}"
    GamePickEffect(pickRequest) { ids -> ids.singleOrNull()?.let(viewModel::chooseMatchId) }
    val onEdit: (Int) -> Unit = { index ->
        viewModel.startEdit(index)
        val query = uiState.rows[index].ref.name.ifBlank { null }
        val pick = GamePick(pickRequest, multiple = false, query = query, variants = true)
        navigationState.backStack.add(RootNavTree.GameList(null, null, null, null, null, null, pick))
    }
    val plan = uiState.plan
    // Leaving while saving stops the remaining saves: ask first, from the top bar too.
    var askInterrupt by remember { mutableStateOf(false) }
    SyncInterruptGuard(
        running = uiState.importing,
        asking = askInterrupt,
        onAsk = { askInterrupt = true },
        onDismiss = { askInterrupt = false },
        onConfirm = onDone,
    )
    val onBack = { if (uiState.importing) askInterrupt = true else onDone() }
    ScreenScaffold(topBar = { AppTopBar(if (pullOnly) Res.string.settings__import_library_title else title, onBack = onBack) }) {
        when {
            uiState.importing -> SaveProgressContent(uiState.saved, uiState.toSave)

            // Outgoing writes are reviewed in the WebView after the incoming selection, even when empty.
            uiState.pushPending -> LaunchedEffect(Unit) {
                navigationState.backStack.removeLastOrNull()
                val action = when (mode) {
                    ImportMode.WISHLIST -> ServiceSyncAction.PUSH_WISHLIST
                    ImportMode.ID_SYNC -> ServiceSyncAction.APPLY_RESYNC_IDS
                    else -> ServiceSyncAction.APPLY_LIBRARY_SYNC
                }
                navigationState.backStack.add(RootNavTree.ServiceSync(service, action))
            }

            plan != null && uiState.importedCount == null -> SyncPlanContent(
                service = service,
                rows = plan,
                removedOnOneSide = uiState.removedOnOneSide,
                applying = uiState.importing,
                applyLabel = if (pullOnly) Res.string.settings__library_import_apply else Res.string.settings__library_sync_apply,
                onChoose = viewModel::choose,
                onToggle = viewModel::togglePlanRow,
                onApply = viewModel::applySync,
                onDone = onDone,
            )

            else -> LibraryImportPreviewContent(
                service = service,
                matchedTitle = if (mode == ImportMode.ID_SYNC) {
                    Res.string.settings__id_sync_matches
                } else {
                    Res.string.settings__import_group_to_import
                },
                confirmLabel = if (viewModel.hasNextStep) {
                    Res.string.settings__library_sync_continue
                } else {
                    Res.string.settings__import_confirm
                },
                onDone = onDone,
                viewModel = viewModel,
                onEdit = onEdit,
            )
        }
    }
}

/** The saves of a confirmed import or sync, [saved] of [toSave] (0: not counted yet). Keeps the screen on meanwhile. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SaveProgressContent(saved: Int, toSave: Int) = Column(
    Modifier.fillMaxSize().keepScreenOn().padding(24.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    horizontalAlignment = Alignment.CenterHorizontally,
) {
    ContainedLoadingIndicator()
    if (toSave > 0) {
        val progress by animateFloatAsState(
            saved.toFloat() / toSave,
            MaterialTheme.motionScheme.defaultEffectsSpec(),
        )
        LinearWavyProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
        Text(
            stringResource(Res.string.settings__import_saving_count, saved, toSave),
            style = MaterialTheme.typography.titleMedium,
        )
    } else {
        Text(stringResource(Res.string.settings__import_saving), style = MaterialTheme.typography.titleMedium)
    }
    Text(
        stringResource(Res.string.settings__import_saving_hint),
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LibraryImportPreviewContent(
    service: ExternalService,
    matchedTitle: StringResource,
    confirmLabel: StringResource,
    onDone: () -> Unit,
    viewModel: LibraryImportViewModel,
    onEdit: (Int) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current

    if (uiState.loading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { ContainedLoadingIndicator() }
        return
    }

    uiState.importedCount?.let { count ->
        val updated = uiState.updatedCount
        val imported = pluralStringResource(Res.plurals.settings__import_done, count, count)
        val updates = pluralStringResource(Res.plurals.settings__import_updated, updated, updated)
        StatusMessage(
            Icons.CheckCircleW500Rounded,
            when {
                updated == 0 -> imported
                count == 0 -> updates
                else -> "$imported\n$updates"
            },
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            shape = MaterialShapes.Sunny,
        ) {
            Button(onClick = onDone, shapes = ButtonDefaults.shapes()) {
                Text(stringResource(Res.string.settings__import_finish))
            }
        }
        return
    }

    val searchState = rememberTextFieldState()
    val query = searchState.text.toString().trim()
    val searching = query.isNotEmpty()
    val visibleRows = uiState.rows.withIndex().filter { it.value.matchesSearch(query) }
    val visibleExcluded = uiState.excluded.filter { it.name.contains(query, ignoreCase = true) }
    // Mutually-exclusive groups: importable (confident, new), to update (confident, in the library), to review
    // (unmatched/low-confidence), up to date.
    val (selectable, others) = visibleRows.partition { it.value.isSelectable }
    val (toUpdate, toImport) = selectable.partition { it.value.isUpdate }
    val (alreadyPresent, toReview) = others.partition { it.value.alreadyPresent }

    // A search opens every section with results, without losing which ones were open before it.
    val browsedSections = remember { mutableStateMapOf<String, Boolean>() }
    val searchedSections = remember { mutableStateMapOf<String, Boolean>() }
    val expandedSections = if (searching) searchedSections else browsedSections
    var shownChanges by remember { mutableStateOf<LibraryImportViewModel.Row?>(null) }
    shownChanges?.let { ImportChangesSheet(it, onDismiss = { shownChanges = null }) }
    val selectedCount = uiState.rows.count { it.included }
    val allSelected = selectable.isNotEmpty() && selectable.all { it.value.included }

    Column(Modifier.fillMaxSize()) {
        ImportSearchField(searchState, Modifier.fillMaxWidth().padding(horizontal = 16.dp))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                pluralStringResource(
                    Res.plurals.settings__import_selected,
                    selectedCount,
                    selectedCount,
                    uiState.rows.size
                ),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = { viewModel.setAllIncluded(!allSelected, selectable.mapTo(mutableSetOf()) { it.index }) },
                enabled = selectable.isNotEmpty(),
                shapes = ButtonDefaults.shapes(),
            ) {
                Text(
                    stringResource(
                        if (allSelected) {
                            Res.string.settings__import_deselect_all
                        } else {
                            Res.string.settings__import_select_all
                        }
                    )
                )
            }
        }

        if (uiState.matching) {
            val modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
            // The store-id lookups resolve no row until they all return, so there's no progress to show yet.
            if (uiState.processed == 0) {
                LinearWavyProgressIndicator(modifier)
            } else {
                val progress by animateFloatAsState(
                    uiState.processed.toFloat() / uiState.total,
                    MaterialTheme.motionScheme.defaultEffectsSpec(),
                )
                // The default amplitude flattens the wave below 10%, where a large import sits for a while.
                LinearWavyProgressIndicator(progress = { progress }, modifier = modifier, amplitude = { 1f })
            }
        }

        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            item(key = "hint") {
                HintCard(stringResource(Res.string.settings__import_hint), Modifier.padding(bottom = 8.dp))
            }
            if (searching && visibleRows.isEmpty() && visibleExcluded.isEmpty()) {
                item(key = "no-results") {
                    EmptyState(
                        Icons.SearchOffW500Rounded,
                        stringResource(Res.string.home__empty_section),
                        hint = null,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                    )
                }
            }
            importRows(
                ImportGroups(toImport, toUpdate, toReview, alreadyPresent, matchedTitle),
                service,
                expandedSections,
                statusesExpanded = searching,
                onSectionExpanded = { key, expanded -> expandedSections[key] = expanded },
                onToggle = viewModel::toggleIncluded,
                onEdit = onEdit,
                onConfirm = viewModel::confirmMatch,
                onOpenStore = uriHandler::openURL,
                onShowChanges = { shownChanges = it },
                onChoosePlatforms = viewModel::choosePlatforms,
            )
            val showExcluded = expandedSections[EXCLUDED_SECTION] ?: searching
            excludedSection(visibleExcluded, showExcluded) { expandedSections[EXCLUDED_SECTION] = !showExcluded }
        }

        Button(
            onClick = viewModel::confirm,
            enabled = !uiState.matching && !uiState.importing && (selectedCount > 0 || viewModel.hasNextStep),
            shapes = ButtonDefaults.shapes(),
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
        ) {
            if (uiState.importing) {
                CircularProgressIndicator(Modifier.padding(end = 8.dp).size(20.dp))
            }
            Text(stringResource(confirmLabel))
        }
    }
}

/** Whether the row's match or its name on the service contains [query]; an empty one matches every row. */
private fun LibraryImportViewModel.Row.matchesSearch(query: String): Boolean =
    ref.name.contains(query, ignoreCase = true) || game?.name.orEmpty().contains(query, ignoreCase = true)

/** Filters the preview's lists by name. */
@Composable
private fun ImportSearchField(state: TextFieldState, modifier: Modifier = Modifier) = TextField(
    state = state,
    modifier = modifier,
    placeholder = { Text(stringResource(Res.string.settings__import_search_hint)) },
    leadingIcon = { Icon(Icons.SearchW500Rounded, contentDescription = null) },
    trailingIcon = if (state.text.isEmpty()) {
        null
    } else {
        {
            IconButton(onClick = { state.clearText() }, shapes = IconButtonDefaults.shapes()) {
                Icon(Icons.CloseW500Rounded, contentDescription = stringResource(Res.string.common_clear))
            }
        }
    },
    lineLimits = TextFieldLineLimits.SingleLine,
    shape = CircleShape,
    colors = TextFieldDefaults.colors(
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
    ),
)

/**
 * One import row. Selectable rows toggle inclusion on tap (expressive `selected` styling, no checkbox);
 * review/already-present rows open the match editor on tap. The trailing edit icon always opens the
 * editor so the match can be changed.
 */
@Composable
internal fun ImportRow(
    row: LibraryImportViewModel.Row,
    indexInGroup: Int,
    groupCount: Int,
    selectable: Boolean,
    service: ExternalService,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onConfirm: () -> Unit,
    onOpenStore: (String) -> Unit,
    onShowChanges: () -> Unit,
    onChoosePlatforms: (List<Int>) -> Unit,
) {
    val shapes = ListItemDefaults.segmentedShapes(index = indexInGroup, count = groupCount)
    val colors = ListItemDefaults.expressiveSegmentedColors()
    val leading: @Composable () -> Unit = { if (row.searching) SearchingCover() else MatchCover(row.game) }
    val trailing: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (row.isUpdate && row.confident) {
                IconButton(onClick = onShowChanges, shapes = IconButtonDefaults.shapes()) {
                    Icon(
                        Icons.VisibilityW500Rounded,
                        contentDescription = stringResource(Res.string.settings__import_show_changes)
                    )
                }
            }
            if (row.sourceUrl != null) {
                IconButton(onClick = { onOpenStore(row.sourceUrl) }, shapes = IconButtonDefaults.shapes()) {
                    Icon(
                        Icons.OpenInNewW500Rounded,
                        contentDescription = stringResource(Res.string.settings__open_store)
                    )
                }
            }
            if (row.game != null && !row.confident && !row.searching) {
                IconButton(onClick = onConfirm, shapes = IconButtonDefaults.shapes()) {
                    Icon(
                        Icons.CheckW500Rounded,
                        contentDescription = stringResource(Res.string.settings__import_accept_match)
                    )
                }
            }
            IconButton(onClick = onEdit, shapes = IconButtonDefaults.shapes()) {
                Icon(
                    Icons.EditW500Rounded,
                    contentDescription = stringResource(Res.string.settings__import_change_match)
                )
            }
        }
    }
    val supporting: @Composable () -> Unit = {
        Column {
            // Always show what the store calls this game, so the IGDB match can be verified.
            Text(
                stringResource(
                    Res.string.settings__import_source,
                    stringResource(service.labelRes()),
                    row.ref.name.ifEmpty { "#${row.ref.uid}" },
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            matchStatus(row)?.let { (text, color) -> Text(text, color = color) }
            if (row.choosesPlatform) PlatformChoice(row, onChoosePlatforms)
        }
    }
    val headline = row.game?.name ?: row.ref.name.ifEmpty { row.ref.uid }
    if (selectable) {
        SegmentedListItem(
            selected = row.included,
            onClick = onToggle,
            shapes = shapes,
            colors = colors,
            leadingContent = leading,
            trailingContent = trailing,
            supportingContent = supporting,
        ) { Text(headline) }
    } else {
        SegmentedListItem(
            onClick = onEdit,
            shapes = shapes,
            colors = colors,
            leadingContent = leading,
            trailingContent = trailing,
            supportingContent = supporting,
        ) { Text(headline) }
    }
}

/** The platforms a row's game is imported on, opening a menu to change them for this game alone: one, or all. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PlatformChoice(row: LibraryImportViewModel.Row, onChoose: (List<Int>) -> Unit) {
    var menu by remember(row.ref.uid) { mutableStateOf(false) }
    val names = row.game?.platformNames.orEmpty()
    val all = stringResource(Res.string.settings__service_platform_all)
    val options = listOf(row.platformOptions to all) +
        row.platformOptions.map { listOf(it) to (PC_PLATFORM_NAMES[it] ?: names[it]?.firstOrNull() ?: "#$it") }
    Box {
        TextButton(onClick = { menu = true }, shapes = ButtonDefaults.shapes()) {
            Text(stringResource(Res.string.settings__import_platform, options.firstOrNull { it.first == row.platforms }?.second ?: all))
        }
        GroupedMenu(expanded = menu, onDismissRequest = { menu = false }) {
            options.forEachIndexed { index, (ids, name) ->
                SelectableDropdownMenuItem(
                    selected = ids == row.platforms,
                    text = { Text(name) },
                    shapes = MenuDefaults.itemShape(index, options.size),
                    onClick = {
                        onChoose(ids)
                        menu = false
                    },
                )
            }
        }
    }
}

@Composable
internal fun MatchCover(game: Game?, modifier: Modifier = Modifier) =
    GameCover(game?.cover?.image_id, game?.name, modifier)

/** A small game cover for a list row, from its IGDB [coverId]; a placeholder glyph when there is none. */
@Composable
internal fun GameCover(coverId: String?, name: String?, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(6.dp)
    if (coverId != null) {
        RemoteImage(
            url = igdbImageUrl(coverId, IgdbImageSize.COVER_SMALL),
            contentDescription = name.orEmpty(),
            modifier = modifier.size(width = 40.dp, height = 53.dp).clip(shape),
            loadingModifier = modifier.size(width = 40.dp, height = 53.dp).clip(shape),
        )
    } else {
        Box(
            modifier.size(width = 40.dp, height = 53.dp).clip(shape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(PlaceholderIcon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** The state line under a row's store name, with its color; null for a confirmed match to import. */
@Composable
private fun matchStatus(row: LibraryImportViewModel.Row): Pair<String, Color>? = when {
    row.searching -> stringResource(Res.string.settings__import_searching) to
        MaterialTheme.colorScheme.onSurfaceVariant

    row.alreadyPresent -> stringResource(Res.string.settings__import_already_present) to
        MaterialTheme.colorScheme.onSurfaceVariant

    row.searchFailed -> stringResource(Res.string.settings__import_search_failed) to
        MaterialTheme.colorScheme.error

    row.game == null -> stringResource(Res.string.settings__import_no_match) to
        MaterialTheme.colorScheme.error

    !row.confident -> stringResource(Res.string.settings__import_confirm_match) to
        MaterialTheme.colorScheme.tertiary

    row.isUpdate -> stringResource(Res.string.settings__import_to_update) to
        MaterialTheme.colorScheme.primary

    row.removedLocally -> stringResource(Res.string.settings__import_removed_locally) to
        MaterialTheme.colorScheme.onSurfaceVariant

    else -> null
}

/** [MatchCover]'s slot while the automatic match is still being looked up. */
@Composable
private fun SearchingCover() = Box(Modifier.size(width = 40.dp, height = 53.dp), contentAlignment = Alignment.Center) {
    CircularProgressIndicator(Modifier.size(24.dp))
}

private val PlaceholderIcon: ImageVector = Icons.JoystickW500Rounded
