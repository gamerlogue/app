package it.maicol07.gamerlogue.ui.views.events

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import at.released.igdbclient.model.Event
import at.released.igdbclient.model.IgdbImageSize
import at.released.igdbclient.util.igdbImageUrl
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.events__empty
import gamerlogue.sharedui.generated.resources.events__error
import gamerlogue.sharedui.generated.resources.events__logo
import gamerlogue.sharedui.generated.resources.events__past
import gamerlogue.sharedui.generated.resources.events__upcoming
import gamerlogue.sharedui.generated.resources.nav__events
import io.github.fopwoc.nav3ksp.annotation.Branch
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.CelebrationW500Rounded
import it.maicol07.gamerlogue.extensions.expressiveSegmentedColors
import it.maicol07.gamerlogue.extensions.igdb.dateRangeLabel
import it.maicol07.gamerlogue.extensions.igdb.gamesNavKey
import it.maicol07.gamerlogue.extensions.igdb.startYear
import it.maicol07.gamerlogue.extensions.navigationBarsSpacer
import it.maicol07.gamerlogue.ui.components.RemoteImage
import it.maicol07.gamerlogue.ui.components.SectionIcon
import it.maicol07.gamerlogue.ui.components.event.EventStatusPill
import it.maicol07.gamerlogue.ui.components.event.FeaturedEvent
import it.maicol07.gamerlogue.ui.components.layout.AppVerticalScrollbar
import it.maicol07.gamerlogue.ui.components.layout.BrowseMaxWidth
import it.maicol07.gamerlogue.ui.components.layout.ReadableWidthLayout
import it.maicol07.gamerlogue.ui.components.layout.ScreenScaffold
import it.maicol07.gamerlogue.ui.navigation.ListPaneMetadata
import it.maicol07.gamerlogue.ui.navigation.LocalNavigationState
import it.maicol07.gamerlogue.ui.navigation.RootTree
import it.maicol07.gamerlogue.ui.theme.Dimens
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** Thumbnail of an event logo in the list; 16:9 like the logo itself. */
private val ThumbWidth = 96.dp
private val ThumbHeight = 54.dp
private val EVENTS_GRID_WIDTH = 840.dp
private val EVENT_CARD_MIN_WIDTH = 340.dp

/**
 * The full events list: the next event featured, the other upcoming ones, then the previous ones
 * grouped by year under sticky headers. Tapping an event opens the game list scoped to its games.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Branch(RootTree::class, metadata = ListPaneMetadata::class)
@Composable
fun EventListView(
    viewModel: EventsViewModel = koinViewModel { parametersOf(EventsViewModel.LIST_PAGE_SIZE) },
) {
    val navigationState = LocalNavigationState.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val onEventClick: (Event) -> Unit = { navigationState.backStack.add(it.gamesNavKey) }

    ScreenScaffold(title = Res.string.nav__events) {
        when {
            uiState.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                ContainedLoadingIndicator()
            }
            uiState.error -> EventsStatus(Res.string.events__error, { viewModel.load() }, Modifier.fillMaxSize())
            uiState.upcoming.isEmpty() && uiState.past.isEmpty() ->
                EventsStatus(Res.string.events__empty, onRetry = null, modifier = Modifier.fillMaxSize())
            else -> ReadableWidthLayout(Modifier.fillMaxSize(), max = BrowseMaxWidth) { browseSide ->
                if (maxWidth >= EVENTS_GRID_WIDTH) {
                    EventGrid(uiState, viewModel::onLoadMore, viewModel::loadMorePast, browseSide, onEventClick)
                } else {
                    EventList(uiState, viewModel::onLoadMore, viewModel::loadMorePast, onEventClick)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun EventList(
    uiState: EventsViewModel.UiState,
    onLoadMore: (Int) -> Unit,
    onRetryPast: () -> Unit,
    onEventClick: (Event) -> Unit,
) {
    val listState = rememberLazyListState()
    val currentOnLoadMore by androidx.compose.runtime.rememberUpdatedState(onLoadMore)
    // Reads the scroll position in a snapshotFlow, not in composition, so scrolling does not
    // recompose the screen; restarted per page so a page that still fits on screen chains the next.
    LaunchedEffect(listState, uiState.past.size) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
            .collect { currentOnLoadMore(it) }
    }
    Box(Modifier.fillMaxSize()) {
        ReadableWidthLayout { side ->
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = Dimens.ScreenPadding + side, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            ) {
                upcomingSection(uiState.upcoming, onEventClick)
                pastSection(uiState.past, onEventClick)
                if (uiState.loadingMorePast) {
                    item(key = "loading-more") {
                        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                            LoadingIndicator()
                        }
                    }
                }
                if (uiState.pastPageError) {
                    item(key = "page-error") {
                        PageError(
                            onRetry = onRetryPast,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp).animateItem(),
                        )
                    }
                }
                navigationBarsSpacer()
            }
        }
        AppVerticalScrollbar(listState, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun EventGrid(
    uiState: EventsViewModel.UiState,
    onLoadMore: (Int) -> Unit,
    onRetryPast: () -> Unit,
    sidePadding: androidx.compose.ui.unit.Dp,
    onEventClick: (Event) -> Unit,
) {
    val gridState = rememberLazyGridState()
    val currentOnLoadMore by androidx.compose.runtime.rememberUpdatedState(onLoadMore)
    LaunchedEffect(gridState, uiState.past.size) {
        snapshotFlow { gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
            .collect { currentOnLoadMore(it) }
    }
    val fullSpan: (androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope.() -> GridItemSpan) = {
        GridItemSpan(maxLineSpan)
    }
    Box(Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(EVENT_CARD_MIN_WIDTH),
            state = gridState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = Dimens.ScreenPadding + sidePadding, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(Dimens.ItemGap),
            verticalArrangement = Arrangement.spacedBy(Dimens.ItemGap),
        ) {
            upcomingGridSection(uiState.upcoming, fullSpan, onEventClick)
            pastGridSection(uiState.past, fullSpan, onEventClick)
            if (uiState.loadingMorePast) {
                item(key = "loading-more", span = fullSpan) {
                    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        LoadingIndicator()
                    }
                }
            }
            if (uiState.pastPageError) {
                item(key = "page-error", span = fullSpan) {
                    PageError(
                        onRetry = onRetryPast,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp).animateItem(),
                    )
                }
            }
            navigationBarsSpacer()
        }
        AppVerticalScrollbar(gridState, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun LazyGridScope.upcomingGridSection(
    events: List<Event>,
    fullSpan: androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope.() -> GridItemSpan,
    onEventClick: (Event) -> Unit,
) {
    val featured = events.firstOrNull() ?: return
    item(key = "header-upcoming", span = fullSpan) {
        EventSectionHeader(
            title = Res.string.events__upcoming,
            iconShape = MaterialShapes.Flower,
            iconContainerColor = MaterialTheme.colorScheme.tertiary,
            iconColor = MaterialTheme.colorScheme.onTertiary,
            modifier = Modifier.animateItem(),
        )
    }
    item(key = featured.id, span = fullSpan) {
        FeaturedEvent(featured, onEventClick, Modifier.padding(bottom = Dimens.ItemGap).animateItem())
    }
    eventCards(events.drop(1), onEventClick)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun LazyGridScope.pastGridSection(
    events: List<Event>,
    fullSpan: androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope.() -> GridItemSpan,
    onEventClick: (Event) -> Unit,
) {
    if (events.isEmpty()) return
    item(key = "header-past", span = fullSpan) {
        EventSectionHeader(
            title = Res.string.events__past,
            iconShape = MaterialShapes.Clover4Leaf,
            iconContainerColor = MaterialTheme.colorScheme.secondary,
            iconColor = MaterialTheme.colorScheme.onSecondary,
            modifier = Modifier.animateItem(),
        )
    }
    events.groupBy { it.startYear() }.forEach { (year, group) ->
        item(key = "year-$year", span = fullSpan) { YearHeader(year) }
        eventCards(group, onEventClick)
    }
}

private fun LazyGridScope.eventCards(events: List<Event>, onEventClick: (Event) -> Unit) =
    items(events, key = { it.id }) { event ->
        EventGridCard(event, onClick = { onEventClick(event) }, modifier = Modifier.animateItem())
    }

@Composable
private fun EventGridCard(event: Event, onClick: () -> Unit, modifier: Modifier) = Surface(
    onClick = onClick,
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    shape = MaterialTheme.shapes.large,
    modifier = modifier.fillMaxWidth(),
) {
    Row(
        modifier = Modifier.padding(Dimens.ScreenPadding),
        horizontalArrangement = Arrangement.spacedBy(Dimens.ItemGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EventThumb(event)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(event.name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                event.dateRangeLabel(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            EventStatusPill(event)
        }
    }
}

/** The next event featured, then the other upcoming ones; no-op when there are none. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun LazyListScope.upcomingSection(events: List<Event>, onEventClick: (Event) -> Unit) {
    val featured = events.firstOrNull() ?: return
    item(key = "header-upcoming") {
        EventSectionHeader(
            title = Res.string.events__upcoming,
            iconShape = MaterialShapes.Flower,
            iconContainerColor = MaterialTheme.colorScheme.tertiary,
            iconColor = MaterialTheme.colorScheme.onTertiary,
            modifier = Modifier.animateItem(),
        )
    }
    item(key = featured.id) {
        FeaturedEvent(featured, onEventClick, Modifier.padding(bottom = Dimens.ItemGap).animateItem())
    }
    eventRows(events.drop(1), onEventClick)
}

/** Previous events grouped by the year they started in; no-op when there are none. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun LazyListScope.pastSection(events: List<Event>, onEventClick: (Event) -> Unit) {
    if (events.isEmpty()) return
    item(key = "header-past") {
        EventSectionHeader(
            title = Res.string.events__past,
            iconShape = MaterialShapes.Clover4Leaf,
            iconContainerColor = MaterialTheme.colorScheme.secondary,
            iconColor = MaterialTheme.colorScheme.onSecondary,
            modifier = Modifier.animateItem(),
        )
    }
    events.groupBy { it.startYear() }.forEach { (year, group) ->
        stickyHeader(key = "year-$year") { YearHeader(year) }
        eventRows(group, onEventClick)
    }
}

/** One segmented list: the first and last rows get the rounded outer corners. */
private fun LazyListScope.eventRows(events: List<Event>, onEventClick: (Event) -> Unit) =
    itemsIndexed(events, key = { _, event -> event.id }) { index, event ->
        EventRow(event, index, events.size, { onEventClick(event) }, Modifier.animateItem())
    }

@Composable
private fun EventSectionHeader(
    title: StringResource,
    iconShape: RoundedPolygon,
    iconContainerColor: Color,
    iconColor: Color,
    modifier: Modifier,
) = Row(
    modifier = modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(Dimens.SectionGap),
) {
    SectionIcon(Icons.CelebrationW500Rounded, iconShape, iconContainerColor, iconColor)
    Text(
        text = stringResource(title),
        style = MaterialTheme.typography.titleLargeEmphasized,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** Opaque, so the rows scrolling under it stay hidden. */
@Composable
private fun YearHeader(year: Int?) = Surface(color = MaterialTheme.colorScheme.background) {
    Text(
        // Same placeholder as the date range of an undated event.
        text = year?.toString() ?: "TBA",
        style = MaterialTheme.typography.titleMediumEmphasized,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp),
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun EventRow(event: Event, indexInGroup: Int, groupCount: Int, onClick: () -> Unit, modifier: Modifier) =
    SegmentedListItem(
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index = indexInGroup, count = groupCount),
        colors = ListItemDefaults.expressiveSegmentedColors(),
        modifier = modifier,
        leadingContent = { EventThumb(event) },
        supportingContent = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(event.dateRangeLabel())
                EventStatusPill(event)
            }
        },
    ) { Text(event.name, maxLines = 2, overflow = TextOverflow.Ellipsis) }

@Composable
private fun EventThumb(event: Event) {
    val shape = MaterialTheme.shapes.medium
    val sizeModifier = Modifier.size(width = ThumbWidth, height = ThumbHeight).clip(shape)
    val logo = event.event_logo
    if (logo == null) {
        // Tonal placeholder, like the one of the event cards.
        Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = shape, modifier = sizeModifier) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.CelebrationW500Rounded, contentDescription = null)
            }
        }
    } else {
        RemoteImage(
            url = igdbImageUrl(logo.image_id, IgdbImageSize.LOGO_MEDIUM),
            contentDescription = stringResource(Res.string.events__logo, event.name),
            modifier = sizeModifier,
            loadingModifier = sizeModifier,
        )
    }
}
