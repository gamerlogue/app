package it.maicol07.gamerlogue.ui.views.list

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import at.released.igdbclient.model.Game
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.bulk__select_game
import gamerlogue.sharedui.generated.resources.gamelist__empty_hint
import gamerlogue.sharedui.generated.resources.home__empty_section
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.CheckW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.SearchOffW500Rounded
import it.maicol07.gamerlogue.ui.components.EmptyState
import it.maicol07.gamerlogue.ui.components.game.CoverAspectRatio
import it.maicol07.gamerlogue.ui.components.game.CoverBadge
import it.maicol07.gamerlogue.ui.components.game.GameCoverCard
import it.maicol07.gamerlogue.ui.components.layout.AppVerticalScrollbar
import it.maicol07.gamerlogue.ui.components.layout.browseWidth
import it.maicol07.gamerlogue.ui.theme.Dimens
import org.jetbrains.compose.resources.stringResource

/** Room under the last covers while selecting, so the selection bar never hides them. */
private val SelectionBarClearance = 80.dp
private val EmptyStatePadding = 48.dp
private val SelectedBorder = 3.dp
private val SelectedCheckPadding = 4.dp
private val SelectedCheckSize = 18.dp
private val UnselectedCheckBorder = 1.5.dp
private const val UnselectedCheckScrimAlpha = 0.55f
private const val SelectedCoverScale = 0.92f

/**
 * The paginated cover grid of the game list destination.
 *
 * [onLoadMore] receives the last visible item index whenever it changes, to prefetch the next
 * page. Pass [header] to prepend a full-width block that scrolls with the grid (e.g., the details
 * of the event the list is scoped to). [cardMetadata] supplies each cover's badges, [showStatus] adds the user's status; the games in
 * [selected] show as picked, and [onSelect], if any, starts selecting from a game's own menu
 * or from the check a hovered cover shows.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GameListResults(
    uiState: GameListViewModel.UiState,
    cardMetadata: @Composable (Game) -> List<CoverBadge>,
    showStatus: Boolean,
    onGameClick: (Game) -> Unit,
    onLoadMore: (lastVisibleIndex: Int) -> Unit,
    modifier: Modifier = Modifier,
    selected: Set<Int> = emptySet(),
    onSelect: ((Game) -> Unit)? = null,
    header: (@Composable () -> Unit)? = null,
) {
    val gridState = rememberLazyGridState()
    // Read in a snapshotFlow rather than as effect keys, so scrolling does not recompose the grid.
    val currentOnEndReached by rememberUpdatedState(onLoadMore)
    LaunchedEffect(gridState) {
        snapshotFlow { gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
            .collect { currentOnEndReached(it) }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyVerticalGrid(
            state = gridState,
            columns = uiState.columnCount?.let { GridCells.Fixed(it) } ?: AutoColumns,
            // Centered past the cap: a grid spanning a 4K window turns covers into a wall of thumbnails.
            modifier = Modifier.fillMaxHeight().browseWidth(),
            contentPadding = PaddingValues(Dimens.ScreenPadding),
            horizontalArrangement = Arrangement.spacedBy(Dimens.CardGap),
            verticalArrangement = Arrangement.spacedBy(Dimens.CardGap)
        ) {
            // The header spans the grid and scrolls with it, so it stays visible even when the scope
            // has no games at all (an event whose line-up IGDB has not filled in yet).
            header?.let { content ->
                item(key = "header", span = { GridItemSpan(maxLineSpan) }) { content() }
            }
            items(uiState.games, key = { it.id }) { game ->
                val isSelected = game.id.toInt() in selected
                // Said only once something is selected: a list to browse has no "not selected" games.
                val selectionSemantics = if (selected.isEmpty()) Modifier else Modifier.semantics { this.selected = isSelected }
                val select = onSelect?.let { { it(game) } }
                SelectableCover(isSelected, select, Modifier.animateItem()) { checkShown ->
                    GameCoverCard(
                        game = game,
                        metadata = cardMetadata(game),
                        showTitle = true,
                        // Both sit in the top end corner.
                        showStatus = showStatus && !checkShown,
                        modifier = Modifier.clip(MaterialTheme.shapes.large).then(selectionSemantics),
                        sizeModifier = Modifier.fillMaxWidth().aspectRatio(CoverAspectRatio),
                        onClick = onGameClick,
                        onSelect = select,
                    )
                }
            }
            if (uiState.loading) {
                item(key = "loading", span = { GridItemSpan(maxLineSpan) }) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(Dimens.ScreenPadding),
                        contentAlignment = Alignment.Center
                    ) {
                        // The first page gets the contained, more prominent indicator; later pages
                        // load below content that is already there.
                        if (uiState.games.isEmpty()) ContainedLoadingIndicator() else LoadingIndicator()
                    }
                }
            } else if (uiState.games.isEmpty()) {
                item(key = "empty", span = { GridItemSpan(maxLineSpan) }) { NoResults() }
            }
            item(
                key = "navigation-bars",
                span = { GridItemSpan(maxLineSpan) }
            ) {
                val selecting = onSelect != null && selected.isNotEmpty()
                Spacer(Modifier.navigationBarsPadding().height(if (selecting) SelectionBarClearance else 0.dp))
            }
        }
        AppVerticalScrollbar(gridState, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
    }
}

/**
 * A cover that shrinks, gains a primary outline and a check when [selected], springing between the two.
 *
 * With [onSelect], hovering it with a mouse shows an empty check that selects it. [cover] is told whether a check shows.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SelectableCover(
    selected: Boolean,
    onSelect: (() -> Unit)?,
    modifier: Modifier = Modifier,
    cover: @Composable (checkShown: Boolean) -> Unit,
) {
    val scale by animateFloatAsState(
        if (selected) SelectedCoverScale else 1f,
        MaterialTheme.motionScheme.fastSpatialSpec()
    )
    val shape = MaterialTheme.shapes.large
    val hoverSource = remember { MutableInteractionSource() }
    val hovered by hoverSource.collectIsHoveredAsState()
    val checkShown = selected || (hovered && onSelect != null)
    Box(
        modifier
            .hoverable(hoverSource, enabled = onSelect != null)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(if (selected) Modifier.border(SelectedBorder, MaterialTheme.colorScheme.primary, shape) else Modifier)
    ) {
        cover(checkShown)
        AnimatedVisibility(
            checkShown,
            enter = scaleIn(MaterialTheme.motionScheme.fastSpatialSpec()),
            exit = scaleOut(MaterialTheme.motionScheme.fastSpatialSpec()),
            modifier = Modifier.align(Alignment.TopEnd).padding(Dimens.ItemGap),
        ) {
            if (selected || onSelect == null) SelectedCheck() else UnselectedCheck(onSelect)
        }
    }
}

/** Takes no clicks: they reach the cover below, which deselects. */
@Composable
private fun SelectedCheck() = Icon(
    Icons.CheckW500Rounded,
    contentDescription = null,
    tint = MaterialTheme.colorScheme.onPrimary,
    modifier = Modifier
        .background(MaterialTheme.colorScheme.primary, CircleShape)
        .padding(SelectedCheckPadding)
        .size(SelectedCheckSize)
)

@Composable
private fun UnselectedCheck(onSelect: () -> Unit) = Icon(
    Icons.CheckW500Rounded,
    contentDescription = stringResource(Res.string.bulk__select_game),
    tint = Color.White,
    modifier = Modifier
        .clip(CircleShape)
        .background(Color.Black.copy(alpha = UnselectedCheckScrimAlpha))
        .border(UnselectedCheckBorder, Color.White, CircleShape)
        // Focusing it on press would scroll a partly visible cover away from under the pointer.
        .focusProperties { canFocus = false }
        .clickable(role = Role.Button, onClick = onSelect)
        .padding(SelectedCheckPadding)
        .size(SelectedCheckSize)
)

@Composable
private fun NoResults() = EmptyState(
    icon = Icons.SearchOffW500Rounded,
    title = stringResource(Res.string.home__empty_section),
    hint = stringResource(Res.string.gamelist__empty_hint),
    modifier = Modifier.fillMaxWidth().padding(vertical = EmptyStatePadding, horizontal = Dimens.ScreenPadding)
)

/**
 * As many columns as the width allows: at least 100 dp wide in a phone-sized container (three columns on the
 * narrowest, the fixed default used to be three), 140 dp in a wider one, so a desktop window gets bigger covers.
 */
private object AutoColumns : GridCells {
    override fun Density.calculateCrossAxisCellSizes(availableSize: Int, spacing: Int): List<Int> {
        val minWidth = if (availableSize < WideGridWidth.roundToPx()) 100.dp else 140.dp
        return with(GridCells.Adaptive(minWidth)) { calculateCrossAxisCellSizes(availableSize, spacing) }
    }
}

private val WideGridWidth = 600.dp
