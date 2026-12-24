package it.maicol07.gamerlogue.ui.views.settings.categories

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.sync__matches
import gamerlogue.sharedui.generated.resources.sync__matches_backloggery
import gamerlogue.sharedui.generated.resources.sync__matches_delete
import gamerlogue.sharedui.generated.resources.sync__matches_delete_text
import gamerlogue.sharedui.generated.resources.sync__matches_delete_title
import gamerlogue.sharedui.generated.resources.sync__matches_edit
import gamerlogue.sharedui.generated.resources.sync__matches_empty
import gamerlogue.sharedui.generated.resources.sync__matches_empty_hint
import gamerlogue.sharedui.generated.resources.sync__matches_ignored
import gamerlogue.sharedui.generated.resources.sync__matches_old_keep
import gamerlogue.sharedui.generated.resources.sync__matches_old_text
import gamerlogue.sharedui.generated.resources.sync__matches_old_title
import gamerlogue.sharedui.generated.resources.sync__matches_picked
import gamerlogue.sharedui.generated.resources.sync__matches_search
import gamerlogue.sharedui.generated.resources.sync__matches_synced
import gamerlogue.sharedui.generated.resources.sync__matches_unignore
import gamerlogue.sharedui.generated.resources.sync__matches_unknown
import gamerlogue.sharedui.generated.resources.sync__removed_delete
import io.github.fopwoc.nav3ksp.annotation.Branch
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.DeleteW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.EditW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.LinkW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.SearchW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.VisibilityW500Rounded
import it.maicol07.gamerlogue.extensions.navigationBarsSpacer
import it.maicol07.gamerlogue.services.ExternalService
import it.maicol07.gamerlogue.services.SyncGame
import it.maicol07.gamerlogue.ui.components.ConfirmDialog
import it.maicol07.gamerlogue.ui.components.EmptyState
import it.maicol07.gamerlogue.ui.components.HintCard
import it.maicol07.gamerlogue.ui.components.layout.AppAlertDialog
import it.maicol07.gamerlogue.ui.components.layout.ReadableWidthLayout
import it.maicol07.gamerlogue.ui.components.layout.ScreenScaffold
import it.maicol07.gamerlogue.ui.navigation.DetailPaneMetadata
import it.maicol07.gamerlogue.ui.navigation.LocalNavigationState
import it.maicol07.gamerlogue.ui.navigation.RootTree
import it.maicol07.gamerlogue.ui.navigation.rootTree.RootNavTree
import it.maicol07.gamerlogue.ui.theme.Dimens
import it.maicol07.gamerlogue.ui.views.list.GamePick
import it.maicol07.gamerlogue.ui.views.list.GamePickEffect
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** The matches stored for [service], to correct or forget. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Branch(RootTree::class, metadata = DetailPaneMetadata::class)
@Composable
fun SyncMatchesView(service: ExternalService) {
    val viewModel = koinViewModel<SyncMatchesViewModel>(parameters = { parametersOf(service) })
    val navigationState = LocalNavigationState.current
    val matches by viewModel.matches.collectAsStateWithLifecycle()
    val syncing by viewModel.syncing.collectAsStateWithLifecycle()
    val oldMatch by viewModel.oldMatch.collectAsStateWithLifecycle()
    val request = "saved-match-${service.name}"
    GamePickEffect(request) { ids -> ids.singleOrNull()?.let(viewModel::choose) }
    var confirmDelete by remember { mutableStateOf<SavedMatch?>(null) }
    confirmDelete?.let { match ->
        ConfirmDialog(
            icon = Icons.DeleteW500Rounded,
            title = Res.string.sync__matches_delete_title,
            message = Res.string.sync__matches_delete_text,
            confirmLabel = Res.string.sync__matches_delete,
            destructive = true,
            onConfirm = { viewModel.delete(match) },
            onDismiss = { confirmDelete = null },
        )
    }
    oldMatch?.let { OldMatchDialog(it, onDelete = viewModel::deleteOld, onKeep = viewModel::keepOld) }

    ScreenScaffold(title = Res.string.sync__matches) {
        val all = matches
        when {
            all == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularWavyProgressIndicator() }
            all.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyState(
                    Icons.LinkW500Rounded,
                    stringResource(Res.string.sync__matches_empty),
                    hint = stringResource(Res.string.sync__matches_empty_hint),
                    modifier = Modifier.padding(Dimens.ScreenPadding),
                )
            }
            else -> MatchList(
                all,
                hint = service == ExternalService.BACKLOGGERY,
                enabled = !syncing,
                onEdit = { match ->
                    viewModel.startEdit(match)
                    val pick = GamePick(request, multiple = false, query = match.name, variants = true)
                    navigationState.backStack.add(RootNavTree.GameList(null, null, null, null, null, null, pick))
                },
                // Nothing to lose in asking about an ignored game again.
                onDelete = { if (it.source == MatchSource.IGNORED) viewModel.delete(it) else confirmDelete = it },
                onOpen = { navigationState.backStack.add(RootNavTree.GameDetail(it.gameId, it.coverImageId, it.name)) },
            )
        }
    }
}

/** The [matches] found by the search; [hint] tells about the ids Backloggery keeps itself. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun MatchList(
    matches: List<SavedMatch>,
    hint: Boolean,
    enabled: Boolean,
    onEdit: (SavedMatch) -> Unit,
    onDelete: (SavedMatch) -> Unit,
    onOpen: (SyncGame) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val shown = remember(matches, query) {
        val text = query.trim()
        matches.filter { it.name.orEmpty().contains(text, ignoreCase = true) || it.uid.contains(text, ignoreCase = true) }
    }
    ReadableWidthLayout { side ->
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = Dimens.ScreenPadding + side,
                end = Dimens.ScreenPadding + side,
                bottom = Dimens.ScreenPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            if (hint) item(key = "hint") { HintCard(stringResource(Res.string.sync__matches_backloggery)) }
            item(key = "search") {
                OutlinedTextField(
                    query,
                    onValueChange = { query = it },
                    label = { Text(stringResource(Res.string.sync__matches_search)) },
                    leadingIcon = { Icon(Icons.SearchW500Rounded, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.ItemGap),
                )
            }
            itemsIndexed(shown, key = { _, match -> "match-${match.uid}" }) { i, match ->
                val game = SyncGame(match.gameId ?: 0, match.title(), match.coverImageId)
                GameItem(
                    game,
                    stringResource(match.source.label, match.uid),
                    ListItemDefaults.segmentedShapes(i, shown.size),
                    onOpen = match.gameId?.let { { onOpen(game) } },
                ) {
                    val ignored = match.source == MatchSource.IGNORED
                    val remove = if (ignored) {
                        Answer(Res.string.sync__matches_unignore, Icons.VisibilityW500Rounded, enabled = enabled) { onDelete(match) }
                    } else {
                        Answer(
                            Res.string.sync__matches_delete,
                            Icons.DeleteW500Rounded,
                            destructive = true,
                            enabled = enabled,
                        ) { onDelete(match) }
                    }
                    val edit = Answer(Res.string.sync__matches_edit, Icons.EditW500Rounded, enabled = enabled) { onEdit(match) }
                    Answers(listOf(edit, remove))
                }
            }
            navigationBarsSpacer()
        }
    }
}

@Composable
private fun SavedMatch.title(): String =
    name ?: gameId?.let { stringResource(Res.string.sync__matches_unknown, it) } ?: uid

private val MatchSource.label
    get() = when (this) {
        MatchSource.PICKED -> Res.string.sync__matches_picked
        MatchSource.SYNCED -> Res.string.sync__matches_synced
        MatchSource.IGNORED -> Res.string.sync__matches_ignored
    }

/** Asks whether the game matched before goes from the library too. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OldMatchDialog(old: OldMatch, onDelete: () -> Unit, onKeep: () -> Unit) = AppAlertDialog(
    onDismissRequest = onKeep,
    icon = { Icon(Icons.DeleteW500Rounded, contentDescription = null) },
    title = { Text(stringResource(Res.string.sync__matches_old_title, old.name)) },
    text = { Text(stringResource(Res.string.sync__matches_old_text, old.name)) },
    confirmButton = {
        TextButton(onClick = onDelete, shapes = ButtonDefaults.shapes()) {
            Text(stringResource(Res.string.sync__removed_delete), color = MaterialTheme.colorScheme.error)
        }
    },
    dismissButton = {
        TextButton(onClick = onKeep, shapes = ButtonDefaults.shapes()) {
            Text(stringResource(Res.string.sync__matches_old_keep))
        }
    },
)
