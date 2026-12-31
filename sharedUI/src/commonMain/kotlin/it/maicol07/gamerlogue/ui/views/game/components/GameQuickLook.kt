package it.maicol07.gamerlogue.ui.views.game.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import at.released.igdbclient.model.Game
import at.released.igdbclient.model.IgdbImageSize
import at.released.igdbclient.util.igdbImageUrl
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.bulk__select_game
import gamerlogue.sharedui.generated.resources.game__open_details
import gamerlogue.sharedui.generated.resources.library__add_to_library
import gamerlogue.sharedui.generated.resources.library__edit_in_library
import gamerlogue.sharedui.generated.resources.library__mark_completed
import gamerlogue.sharedui.generated.resources.library__owned_on
import gamerlogue.sharedui.generated.resources.lists__add_to_list
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.AddW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.BookmarkW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.CheckCircleW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.ChecklistW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.EditW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.InfoW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.Inventory2W500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.PlayCircleW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.PlaylistAddW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.RateReviewW500Rounded
import it.maicol07.gamerlogue.data.GameLibraryStatus
import it.maicol07.gamerlogue.data.LibraryEntry
import it.maicol07.gamerlogue.extensions.igdb.detailNavKey
import it.maicol07.gamerlogue.extensions.igdb.isReleased
import it.maicol07.gamerlogue.extensions.igdb.ratingLabel
import it.maicol07.gamerlogue.extensions.igdb.releaseDay
import it.maicol07.gamerlogue.ui.components.RemoteImage
import it.maicol07.gamerlogue.ui.components.currentRatingScale
import it.maicol07.gamerlogue.ui.components.game.CoverAspectRatio
import it.maicol07.gamerlogue.ui.components.game.Image
import it.maicol07.gamerlogue.ui.components.game.rememberPlatforms
import it.maicol07.gamerlogue.ui.components.layout.AdaptiveModalSheet
import it.maicol07.gamerlogue.ui.navigation.LocalNavigationState
import it.maicol07.gamerlogue.ui.theme.Dimens
import it.maicol07.gamerlogue.ui.views.game.GameDetailViewModel
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

private val QuickLookCoverWidth = 96.dp
private const val SummaryMaxLines = 4

/**
 * The detail view model of [game], keyed apart from a detail screen's own (a related game's cover sits
 * in the same store). Reopening the same game reuses it, without fetching again.
 *
 * ponytail: it loads the whole detail (HLTB, site scores and reviews too) and stays in the store until
 * the screen leaves it. A lighter view model is worth it only if long-presses turn out to hit the API hard.
 */
@Composable
private fun quickLookViewModel(game: Game): GameDetailViewModel =
    koinViewModel(key = "quick-look-${game.id}") { parametersOf(game.id.toInt()) }

/**
 * A bottom sheet previewing [game] with its library actions. The entry editor and the lists replace the
 * sheet rather than stacking on it. In a list whose games can be selected, [onSelect] selects this one;
 * [onDismiss] runs once neither the sheet nor any of them is open.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameQuickLookSheet(game: Game, onSelect: (() -> Unit)?, onDismiss: () -> Unit) {
    val viewModel = quickLookViewModel(game)
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navigationState = LocalNavigationState.current
    val sheetState = rememberBottomSheetState(SheetValue.Hidden)
    val scope = rememberCoroutineScope()
    var sheetOpen by remember { mutableStateOf(true) }
    val libraryActions = rememberGameLibraryActions(viewModel, onLogin = { sheetOpen = false })
    LaunchedEffect(sheetOpen, libraryActions.isAnyOpen) {
        if (!sheetOpen && !libraryActions.isAnyOpen) currentOnDismiss()
    }

    fun hideThen(action: () -> Unit) {
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            sheetOpen = false
            action()
        }
    }

    if (sheetOpen) {
        AdaptiveModalSheet(onDismissRequest = { sheetOpen = false }, sheetState = sheetState) {
            QuickLookContent(
                game = uiState.game ?: game,
                uiState = uiState,
                onOpen = { hideThen { navigationState.backStack.add(game.detailNavKey) } },
                onToggle = libraryActions::toggleStatus,
                onEditor = { hideThen(libraryActions::openEditor) },
                onReview = { hideThen(libraryActions::openReview) },
                onLists = { hideThen(libraryActions::openLists) },
                onSelect = onSelect?.let { { hideThen(it) } },
            )
        }
    }
    GameLibrarySheets(libraryActions, uiState)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun QuickLookContent(
    game: Game,
    uiState: GameDetailViewModel.UiState,
    onOpen: () -> Unit,
    onToggle: (GameLibraryStatus) -> Unit,
    onEditor: () -> Unit,
    onReview: () -> Unit,
    onLists: () -> Unit,
    onSelect: (() -> Unit)?,
) = Column(
    Modifier.fillMaxWidth().padding(horizontal = Dimens.ScreenPadding).padding(bottom = Dimens.ScreenPadding),
    verticalArrangement = Arrangement.spacedBy(Dimens.SectionGap)
) {
    QuickLookHeader(game, uiState.libraryEntry, Modifier.clickable(onClick = onOpen))
    game.summary.takeIf(String::isNotBlank)?.let {
        Text(it, style = MaterialTheme.typography.bodyMedium, maxLines = SummaryMaxLines, overflow = TextOverflow.Ellipsis)
    }
    // The actions save the full game: until it is loaded they would do nothing.
    if (uiState.game == null) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { LoadingIndicator() }
    } else {
        val current = uiState.libraryEntry?.status
        // No gap: the buttons' touch targets already space them, and a compact phone has just enough room.
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            itemVerticalAlignment = Alignment.CenterVertically
        ) {
            BacklogToggleButton(current, uiState.pendingStatus) { onToggle(GameLibraryStatus.BACKLOG) }
            CollectionToggleButton(current, game.isReleased(), uiState.pendingStatus) { onToggle(GameLibraryStatus.OWNED) }
            GameToolbarAddButton(game.name, inLibrary = current != null, onClick = onEditor)
            PlayingOrReviewButton(
                current,
                game.isReleased(),
                uiState.pendingStatus,
                hasReview = uiState.libraryEntry?.hasReview == true,
                onPlay = { onToggle(GameLibraryStatus.PLAYING) },
                onReview = onReview
            )
            CompletedButton(
                current,
                game.isReleased(),
                uiState.pendingStatus,
                onComplete = { onToggle(GameLibraryStatus.COMPLETED) },
                onEdit = onEditor
            )
            AddToListButton(onLists)
        }
    }
    FilledTonalButton(onClick = onOpen, shapes = ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(Res.string.game__open_details))
    }
    onSelect?.let {
        TextButton(onClick = it, shapes = ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(Res.string.bulk__select_game))
        }
    }
}

/** Cover, title, year and platforms, rating, genres, and the library status of [game] and the platforms it's owned on. */
@Composable
private fun QuickLookHeader(game: Game, entry: LibraryEntry?, modifier: Modifier) = Row(
    modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(Dimens.ScreenPadding)
) {
    // Not GameCoverImage: its shared element key would clash with the cover still on screen under the sheet.
    game.cover?.image_id?.let { imageId ->
        val coverModifier = Modifier.width(QuickLookCoverWidth).aspectRatio(CoverAspectRatio).clip(MaterialTheme.shapes.medium)
        RemoteImage(
            igdbImageUrl(imageId, IgdbImageSize.COVER_BIG),
            contentDescription = game.name,
            modifier = coverModifier,
            loadingModifier = coverModifier
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(game.name, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
        val platforms = game.platforms.joinToString { it.abbreviation.ifBlank { it.name } }
        listOfNotNull(game.releaseDay?.year?.toString(), platforms.ifBlank { null })
            .takeIf { it.isNotEmpty() }
            ?.let { Text(it.joinToString(" · "), style = MaterialTheme.typography.bodyMedium) }
        game.ratingLabel(currentRatingScale())?.let { Text(it, style = MaterialTheme.typography.labelLarge) }
        game.genres.joinToString { it.name }.takeIf(String::isNotBlank)?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        entry?.status?.let {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(it.icon, contentDescription = null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                Text(stringResource(it.displayName), style = MaterialTheme.typography.labelLarge)
            }
        }
        val ownedOn = rememberPlatforms(entry?.ownedPlatformsIds.orEmpty())
        if (ownedOn.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(Res.string.library__owned_on), style = MaterialTheme.typography.labelLarge)
                for (platform in ownedOn) platform.Image(Modifier.size(18.dp))
            }
        }
    }
}

/**
 * A context menu with the library actions on [game], at [offset] from the bottom-start corner of its
 * anchor. In a list whose games can be selected, [onSelect] selects this one. [onDismiss] runs once neither
 * the menu nor a sheet or dialog it opened is open.
 */
@Composable
fun GameContextMenu(game: Game, offset: DpOffset, onSelect: (() -> Unit)?, onDismiss: () -> Unit) {
    val viewModel = quickLookViewModel(game)
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navigationState = LocalNavigationState.current
    var menuOpen by remember { mutableStateOf(true) }
    val libraryActions = rememberGameLibraryActions(viewModel, onLogin = {})
    LaunchedEffect(menuOpen, libraryActions.isAnyOpen) {
        if (!menuOpen && !libraryActions.isAnyOpen) currentOnDismiss()
    }

    fun select(action: () -> Unit) {
        menuOpen = false
        action()
    }

    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }, offset = offset) {
        GameContextMenuItems(
            game = game,
            uiState = uiState,
            onOpen = { select { navigationState.backStack.add(game.detailNavKey) } },
            onToggle = { status -> select { libraryActions.toggleStatus(status) } },
            onEditor = { select(libraryActions::openEditor) },
            onReview = { select(libraryActions::openReview) },
            onLists = { select(libraryActions::openLists) },
            onSelect = onSelect?.let { { select(it) } },
        )
    }
    GameLibrarySheets(libraryActions, uiState)
}

/** The items of [GameContextMenu]; the library actions save the full game, so until it is loaded they stay disabled. */
@Composable
internal fun GameContextMenuItems(
    game: Game,
    uiState: GameDetailViewModel.UiState,
    onOpen: () -> Unit,
    onToggle: (GameLibraryStatus) -> Unit,
    onEditor: () -> Unit,
    onReview: () -> Unit,
    onLists: () -> Unit,
    onSelect: (() -> Unit)?,
) {
    val details = uiState.game
    val current = uiState.libraryEntry?.status
    DropdownMenuItem(
        text = { Text(stringResource(Res.string.game__open_details)) },
        leadingIcon = { Icon(Icons.InfoW500Rounded, contentDescription = null) },
        onClick = onOpen
    )
    onSelect?.let {
        DropdownMenuItem(
            text = { Text(stringResource(Res.string.bulk__select_game)) },
            leadingIcon = { Icon(Icons.ChecklistW500Rounded, contentDescription = null) },
            onClick = it
        )
    }
    HorizontalDivider()
    DropdownMenuItem(
        text = { Text(stringResource(backlogToggleText(current))) },
        leadingIcon = { Icon(Icons.BookmarkW500Rounded, contentDescription = null) },
        enabled = details != null && canToggleBacklog(current),
        onClick = { onToggle(GameLibraryStatus.BACKLOG) }
    )
    DropdownMenuItem(
        text = { Text(stringResource(collectionToggleText(current))) },
        leadingIcon = { Icon(Icons.Inventory2W500Rounded, contentDescription = null) },
        enabled = details != null && canToggleCollection(current, details.isReleased()),
        onClick = { onToggle(GameLibraryStatus.OWNED) }
    )
    DropdownMenuItem(
        text = { Text(stringResource(playingToggleText(current))) },
        leadingIcon = { Icon(Icons.PlayCircleW500Rounded, contentDescription = null) },
        enabled = details != null && canTogglePlaying(current, details.isReleased()),
        onClick = { onToggle(GameLibraryStatus.PLAYING) }
    )
    DropdownMenuItem(
        text = { Text(stringResource(Res.string.library__mark_completed)) },
        leadingIcon = { Icon(Icons.CheckCircleW500Rounded, contentDescription = null) },
        enabled = details != null && canComplete(current, details.isReleased()),
        onClick = { onToggle(GameLibraryStatus.COMPLETED) }
    )
    DropdownMenuItem(
        text = {
            Text(
                if (current != null) {
                    stringResource(Res.string.library__edit_in_library)
                } else {
                    stringResource(Res.string.library__add_to_library, game.name)
                }
            )
        },
        leadingIcon = {
            Icon(if (current != null) Icons.EditW500Rounded else Icons.AddW500Rounded, contentDescription = null)
        },
        enabled = details != null,
        onClick = onEditor
    )
    if (canReview(current)) {
        DropdownMenuItem(
            text = { Text(stringResource(reviewText(uiState.libraryEntry?.hasReview == true))) },
            leadingIcon = { Icon(Icons.RateReviewW500Rounded, contentDescription = null) },
            onClick = onReview
        )
    }
    DropdownMenuItem(
        text = { Text(stringResource(Res.string.lists__add_to_list)) },
        leadingIcon = { Icon(Icons.PlaylistAddW500Rounded, contentDescription = null) },
        onClick = onLists
    )
}
