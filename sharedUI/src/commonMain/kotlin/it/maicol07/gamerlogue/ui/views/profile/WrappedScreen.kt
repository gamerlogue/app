package it.maicol07.gamerlogue.ui.views.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import at.released.igdbclient.model.Game
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.profile__load_error
import gamerlogue.sharedui.generated.resources.stats__average_rating
import gamerlogue.sharedui.generated.resources.stats__completed
import gamerlogue.sharedui.generated.resources.stats__reviews
import gamerlogue.sharedui.generated.resources.wrapped__added
import gamerlogue.sharedui.generated.resources.wrapped__busiest_month
import gamerlogue.sharedui.generated.resources.wrapped__empty
import gamerlogue.sharedui.generated.resources.wrapped__games_completed
import gamerlogue.sharedui.generated.resources.wrapped__games_played
import gamerlogue.sharedui.generated.resources.wrapped__hours_played
import gamerlogue.sharedui.generated.resources.wrapped__hours_short
import gamerlogue.sharedui.generated.resources.wrapped__intro
import gamerlogue.sharedui.generated.resources.wrapped__platforms
import gamerlogue.sharedui.generated.resources.wrapped__started
import gamerlogue.sharedui.generated.resources.wrapped__summary
import gamerlogue.sharedui.generated.resources.wrapped__title
import gamerlogue.sharedui.generated.resources.wrapped__top_games
import gamerlogue.sharedui.generated.resources.wrapped__top_rated
import io.github.fopwoc.nav3ksp.annotation.Branch
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.AndroidWifi3BarAlertW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.ArrowBackW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.ArrowForwardW500Rounded
import it.maicol07.gamerlogue.data.UserWrapped
import it.maicol07.gamerlogue.data.minutesToHours
import it.maicol07.gamerlogue.extensions.navigationBarsSpacer
import it.maicol07.gamerlogue.ui.components.currentRatingScale
import it.maicol07.gamerlogue.ui.components.game.CoverImage
import it.maicol07.gamerlogue.ui.components.layout.AppVerticalScrollbar
import it.maicol07.gamerlogue.ui.components.layout.BrowseMaxWidth
import it.maicol07.gamerlogue.ui.components.layout.ReadableWidthLayout
import it.maicol07.gamerlogue.ui.components.layout.ScreenScaffold
import it.maicol07.gamerlogue.ui.components.layout.readableWidth
import it.maicol07.gamerlogue.ui.navigation.DetailPaneMetadata
import it.maicol07.gamerlogue.ui.navigation.LocalNavigationState
import it.maicol07.gamerlogue.ui.navigation.RootTree
import it.maicol07.gamerlogue.ui.navigation.rootTree.RootNavTree
import it.maicol07.gamerlogue.ui.theme.Dimens
import it.maicol07.gamerlogue.ui.views.auth.AuthenticatedContent
import it.maicol07.gamerlogue.ui.views.calendar.format
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

private val SmallCoverWidth = 64.dp
private val SmallCoverHeight = 85.dp
private val MonthBarMaxHeight = 160.dp
private val DotSize = 8.dp
private const val MAX_COMPLETED_COVERS = 12
private const val MUTED_ALPHA = 0.3f
private const val MIN_BAR_FRACTION = 0.02f
private val WRAPPED_GRID_WIDTH = 900.dp

/** [userId]'s [year] in review: a bento dashboard on wide screens, story pages on narrow ones. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Branch(RootTree::class, metadata = DetailPaneMetadata::class)
@Composable
fun WrappedView(userId: String, year: Int) {
    ScreenScaffold(title = Res.string.wrapped__title) {
        AuthenticatedContent {
            val viewModel = koinViewModel<WrappedViewModel>(key = "wrapped-$userId-$year") { parametersOf(userId, year) }
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val wrapped = state.wrapped
            when {
                state.loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { LoadingIndicator() }
                wrapped == null -> ProfileMessage(Icons.AndroidWifi3BarAlertW500Rounded, Res.string.profile__load_error, null)
                else -> WrappedContent(wrapped, state)
            }
        }
    }
}

@Composable
private fun WrappedContent(wrapped: UserWrapped, state: WrappedViewModel.UiState) {
    val navigationState = LocalNavigationState.current
    val openGame: (Game) -> Unit = { game ->
        navigationState.backStack.add(RootNavTree.GameDetail(game.id.toInt(), game.cover?.image_id, game.name))
    }
    val pages = wrappedPages(wrapped, state, openGame)
    ReadableWidthLayout(Modifier.fillMaxSize(), max = BrowseMaxWidth) { browseSide ->
        if (maxWidth >= WRAPPED_GRID_WIDTH) {
            WrappedGrid(pages, browseSide)
        } else {
            WrappedPager(pages)
        }
    }
}

@Composable
private fun WrappedGrid(
    pages: List<@Composable ColumnScope.() -> Unit>,
    sidePadding: androidx.compose.ui.unit.Dp,
) {
    val gridState = rememberLazyGridState()
    val colors = MaterialTheme.colorScheme.run { listOf(primaryContainer, tertiaryContainer, secondaryContainer) }
    Box(Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            state = gridState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = Dimens.ScreenPadding + sidePadding, vertical = Dimens.ScreenPadding),
            horizontalArrangement = Arrangement.spacedBy(Dimens.SectionGap),
            verticalArrangement = Arrangement.spacedBy(Dimens.SectionGap),
        ) {
            itemsIndexed(
                pages,
                span = { index, _ -> GridItemSpan(if (index == 0) maxLineSpan else 1) },
            ) { index, page ->
                Surface(
                    color = colors[index % colors.size],
                    shape = MaterialTheme.shapes.extraLarge,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(Dimens.ScreenPadding * 2),
                        verticalArrangement = Arrangement.spacedBy(Dimens.ScreenPadding),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) { page() }
                }
            }
            navigationBarsSpacer()
        }
        AppVerticalScrollbar(gridState, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WrappedPager(pages: List<@Composable ColumnScope.() -> Unit>) {
    val pagerState = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme.run { listOf(primaryContainer, tertiaryContainer, secondaryContainer) }
    Column(Modifier.fillMaxSize()) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(Dimens.ScreenPadding),
            pageSpacing = Dimens.ItemGap,
            modifier = Modifier.weight(1f),
        ) { page ->
            Surface(
                color = colors[page % colors.size],
                shape = MaterialTheme.shapes.extraLarge,
                modifier = Modifier.fillMaxSize(),
            ) {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()).readableWidth().padding(Dimens.ScreenPadding * 2),
                    verticalArrangement = Arrangement.spacedBy(Dimens.ScreenPadding),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) { pages[page]() }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(Dimens.ItemGap),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = Dimens.ScreenPadding),
        ) {
            IconButton(
                onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } },
                enabled = pagerState.currentPage > 0,
                shapes = IconButtonDefaults.shapes(),
            ) { Icon(Icons.ArrowBackW500Rounded, contentDescription = null) }
            repeat(pages.size) { index ->
                val color = if (index == pagerState.currentPage) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                Box(
                    Modifier
                        .size(DotSize)
                        .clip(CircleShape)
                        .background(color)
                        .clickable { scope.launch { pagerState.animateScrollToPage(index) } }
                )
            }
            IconButton(
                onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) } },
                enabled = pagerState.currentPage < pages.lastIndex,
                shapes = IconButtonDefaults.shapes(),
            ) { Icon(Icons.ArrowForwardW500Rounded, contentDescription = null) }
        }
    }
}

/** The pages with something to tell: the intro always, the others when the year has their data. */
@Suppress("LongMethod") // One short block per page.
private fun wrappedPages(
    wrapped: UserWrapped,
    state: WrappedViewModel.UiState,
    openGame: (Game) -> Unit,
): List<@Composable ColumnScope.() -> Unit> = buildList {
    add {
        Headline(stringResource(Res.string.wrapped__intro, wrapped.year))
        if (wrapped.playedTime == 0 && wrapped.completed.isEmpty() && wrapped.addedCount == 0) {
            Text(stringResource(Res.string.wrapped__empty, wrapped.year), textAlign = TextAlign.Center)
        } else {
            val hours = minutesToHours(wrapped.playedTime)
            Text(
                pluralStringResource(Res.plurals.wrapped__hours_played, hours, hours),
                style = MaterialTheme.typography.displaySmallEmphasized,
                textAlign = TextAlign.Center,
            )
            Text(
                pluralStringResource(Res.plurals.wrapped__games_played, wrapped.playedGamesCount, wrapped.playedGamesCount),
                style = MaterialTheme.typography.titleLarge,
            )
        }
    }
    if (wrapped.topGames.isNotEmpty()) {
        add {
            Headline(stringResource(Res.string.wrapped__top_games))
            wrapped.topGames.forEachIndexed { index, (gameId, minutes) ->
                GameRow(index + 1, state.games[gameId], stringResource(Res.string.wrapped__hours_short, minutesToHours(minutes)), openGame)
            }
        }
    }
    val busiest = wrapped.monthlyPlayedTime.withIndex().maxByOrNull { it.value }?.takeIf { it.value > 0 }
    if (busiest != null) {
        add {
            Headline(stringResource(Res.string.wrapped__busiest_month))
            Text(
                LocalDate(wrapped.year, busiest.index + 1, 1).format("MMMM").replaceFirstChar(Char::uppercaseChar),
                style = MaterialTheme.typography.displaySmallEmphasized,
            )
            MonthBars(wrapped.monthlyPlayedTime, busiest.index)
        }
    }
    if (wrapped.completed.isNotEmpty()) {
        add {
            Headline(pluralStringResource(Res.plurals.wrapped__games_completed, wrapped.completed.size, wrapped.completed.size))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.ItemGap), verticalArrangement = Arrangement.spacedBy(Dimens.ItemGap)) {
                wrapped.completed.takeLast(MAX_COMPLETED_COVERS).mapNotNull { state.games[it.gameId] }.forEach { game ->
                    game.CoverImage(Modifier.clickable { openGame(game) }, Modifier.width(SmallCoverWidth).height(SmallCoverHeight))
                }
            }
        }
    }
    if (wrapped.topRated.isNotEmpty()) {
        add {
            val scale = currentRatingScale()
            Headline(stringResource(Res.string.wrapped__top_rated))
            wrapped.topRated.forEachIndexed { index, (gameId, rating) ->
                GameRow(index + 1, state.games[gameId], "★ ${scale.format(rating)}", openGame)
            }
            wrapped.averageRating?.let {
                Text("${stringResource(Res.string.stats__average_rating)}: ★ ${scale.format(it)}", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
    if (wrapped.platforms.isNotEmpty()) {
        add {
            Headline(stringResource(Res.string.wrapped__platforms))
            Bars(wrapped.platforms.map { (state.platforms[it.platformId]?.name ?: "#${it.platformId}") to minutesToHours(it.playedTime) })
        }
    }
    add {
        Headline(stringResource(Res.string.wrapped__summary))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Dimens.ItemGap),
            verticalArrangement = Arrangement.spacedBy(Dimens.ItemGap),
            maxItemsInEachRow = 2,
        ) {
            val tile = Modifier.weight(1f).widthIn(min = TileMinWidth)
            StatTile(wrapped.addedCount.toString(), stringResource(Res.string.wrapped__added), tile)
            StatTile(wrapped.startedCount.toString(), stringResource(Res.string.wrapped__started), tile)
            StatTile(wrapped.completed.size.toString(), stringResource(Res.string.stats__completed), tile)
            StatTile(wrapped.reviewsCount.toString(), stringResource(Res.string.stats__reviews), tile)
        }
    }
}

@Composable
private fun Headline(text: String) = Text(
    text,
    style = MaterialTheme.typography.headlineMediumEmphasized,
    textAlign = TextAlign.Center,
    modifier = Modifier.fillMaxWidth(),
)

/** A ranked game: position, cover, name and [value]; a game IGDB doesn't know shows its rank alone. */
@Composable
private fun GameRow(rank: Int, game: Game?, value: String, openGame: (Game) -> Unit) = Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(Dimens.ItemGap),
    modifier = Modifier.fillMaxWidth().then(if (game != null) Modifier.clickable { openGame(game) } else Modifier),
) {
    Text("$rank", style = MaterialTheme.typography.titleLargeEmphasized)
    game?.CoverImage(sizeModifier = Modifier.width(SmallCoverWidth).height(SmallCoverHeight))
    Text(
        game?.name.orEmpty(),
        style = MaterialTheme.typography.titleMedium,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
    )
    Text(value, style = MaterialTheme.typography.labelLarge)
}

/** Twelve columns, the [highlighted] month in the primary color. */
@Composable
private fun MonthBars(minutes: List<Int>, highlighted: Int) = Row(
    horizontalArrangement = Arrangement.spacedBy(4.dp),
    verticalAlignment = Alignment.Bottom,
    modifier = Modifier.fillMaxWidth().height(MonthBarMaxHeight),
) {
    val max = minutes.max().coerceAtLeast(1)
    minutes.forEachIndexed { index, value ->
        val color = if (index == highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = MUTED_ALPHA)
        Box(
            Modifier.weight(1f)
                .height(MonthBarMaxHeight * (value.toFloat() / max).coerceAtLeast(MIN_BAR_FRACTION))
                .background(color, MaterialTheme.shapes.small)
        )
    }
}
