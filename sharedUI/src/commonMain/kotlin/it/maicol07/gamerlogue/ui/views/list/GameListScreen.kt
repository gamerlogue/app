package it.maicol07.gamerlogue.ui.views.list

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import at.released.igdbclient.model.Game
import at.released.igdbclient.model.ReleaseDate
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.bulk__select
import gamerlogue.sharedui.generated.resources.gamelist__filter_title
import gamerlogue.sharedui.generated.resources.gamelist__pick_confirm
import gamerlogue.sharedui.generated.resources.gamelist__pick_hint_match
import gamerlogue.sharedui.generated.resources.gamelist__pick_hint_multiple
import gamerlogue.sharedui.generated.resources.search__global_hint
import io.github.fopwoc.nav3ksp.annotation.Branch
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.CheckW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.ChecklistW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.TuneW500Rounded
import it.maicol07.gamerlogue.data.GameLibraryStatus
import it.maicol07.gamerlogue.extensions.igdb.detailNavKey
import it.maicol07.gamerlogue.extensions.igdb.displayDate
import it.maicol07.gamerlogue.extensions.igdb.ratingLabel
import it.maicol07.gamerlogue.ui.components.HintCard
import it.maicol07.gamerlogue.ui.components.currentRatingScale
import it.maicol07.gamerlogue.ui.components.game.CoverBadge
import it.maicol07.gamerlogue.ui.components.layout.BindWindowTitleBarSearch
import it.maicol07.gamerlogue.ui.components.layout.LocalWindowTitleBar
import it.maicol07.gamerlogue.ui.components.layout.ScreenScaffold
import it.maicol07.gamerlogue.ui.components.layout.browseWidth
import it.maicol07.gamerlogue.ui.components.layout.snackbarObstacle
import it.maicol07.gamerlogue.ui.components.search.GameListSearchBar
import it.maicol07.gamerlogue.ui.navigation.ListPaneMetadata
import it.maicol07.gamerlogue.ui.navigation.LocalNavigationState
import it.maicol07.gamerlogue.ui.navigation.RootTree
import it.maicol07.gamerlogue.ui.theme.Dimens
import it.maicol07.gamerlogue.ui.views.bulk.BulkSelectionBar
import it.maicol07.gamerlogue.ui.views.bulk.GameSelection
import it.maicol07.gamerlogue.ui.views.bulk.rememberGameSelection
import it.maicol07.gamerlogue.ui.views.discover.DiscoverSection
import it.maicol07.gamerlogue.ui.views.discover.cardMetadata
import it.maicol07.gamerlogue.ui.views.library.cardMetadata
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

private val ChipRowPadding = 8.dp
private val FILTER_SIDEBAR_BREAKPOINT = 1200.dp
private val FILTER_SIDEBAR_WIDTH = 360.dp

@Branch(RootTree::class, metadata = ListPaneMetadata::class)
@Composable
fun GameListView(
    section: DiscoverSection?,
    eventId: Int?,
    eventName: String?,
    preset: GameListPreset?,
    libraryStatus: GameLibraryStatus?,
    /** With [libraryStatus], whose library: null for the signed-in user's. */
    libraryUserId: String?,
    /** Set when another screen opened the list to pick games instead of opening them. */
    pick: GamePick?,
) {
    val navigationState = LocalNavigationState.current
    val picks = koinInject<GamePicks>()
    val selection = rememberGameSelection()
    var selected by rememberSaveable { mutableStateOf(emptyList<Int>()) }

    fun finishPick(request: String, ids: List<Int>) {
        picks.deliver(request, ids)
        navigationState.navigateBack()
    }
    val viewModel = koinViewModel<GameListViewModel> {
        parametersOf(section, eventId, preset, libraryStatus, libraryUserId)
    }
    // Nothing to scope the list to: the search opened from Discover, over users too.
    if (listOf(section, eventId, preset, libraryStatus, pick).all { it == null }) {
        GlobalSearch(viewModel)
        return
    }
    LaunchedEffect(viewModel) { pick?.query?.let(viewModel::submitSearchQuery) }
    val pickVariant = rememberVariantPick { id -> pick?.let { finishPick(it.request, listOf(id)) } }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val filterOptions by viewModel.filterOptions.state.collectAsStateWithLifecycle()
    val filterActions = rememberFilterActions(viewModel)
    val filterScope = if (libraryStatus != null) FilterSheetScope.LIBRARY else FilterSheetScope.GAMES
    val hasWindowTitleBar = LocalWindowTitleBar.current != null
    val searchPlaceholder = eventName
        ?: preset?.name
        ?: stringResource(libraryStatus?.displayName ?: Res.string.search__global_hint)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val canDockFilters = maxWidth >= FILTER_SIDEBAR_BREAKPOINT
        if (hasWindowTitleBar) {
            BindWindowTitleBarSearch(
                placeholder = searchPlaceholder,
                query = uiState.filterState.searchQuery,
                onQueryChange = viewModel::setSearchQuery,
                onSearch = viewModel::submitSearchQuery,
                trailingActions = {
                    if (pick == null) SelectButton(selection)
                    FilterButton(
                        hasActiveFilters = uiState.filterState.hasActiveFilters || (canDockFilters && uiState.showFilterSheet),
                        onClick = { viewModel.toggleFilterSheet(!uiState.showFilterSheet) },
                    )
                },
            )
        }
        ScreenScaffold(
            topBar = {
                if (!hasWindowTitleBar) {
                    // Lines the search field up with the grid below it, which stops at the same width.
                    Box(Modifier.browseWidth()) {
                        GameListSearchBar(
                            placeholder = searchPlaceholder,
                            query = uiState.filterState.searchQuery,
                            onQueryChange = viewModel::setSearchQuery,
                            onSearch = viewModel::submitSearchQuery,
                            onBack = navigationState::navigateBack,
                            // A pick that already searches a title shows its results instead of the keyboard.
                            autoFocus = pick != null && pick.query == null,
                            trailingActions = {
                                if (pick == null) SelectButton(selection)
                                FilterButton(
                                    hasActiveFilters = uiState.filterState.hasActiveFilters || (canDockFilters && uiState.showFilterSheet),
                                    onClick = { viewModel.toggleFilterSheet(!uiState.showFilterSheet) }
                                )
                            }
                        )
                    }
                }
            }
        ) {
            Row(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    GameListBody(
                        uiState,
                        filterOptions,
                        filterActions,
                        viewModel::onLoadMore,
                        section,
                        // An event's games come in its own order.
                        sortScope = filterScope.takeIf { eventId == null },
                        showStatus = libraryStatus == null,
                        preset = preset,
                        selected = (if (pick == null) selection.ids else selected).toSet(),
                        hint = pick?.hint(),
                        onSelect = if (pick == null) ({ selection.start(it.id.toInt()) }) else null,
                    ) { game ->
                        when {
                            selection.active -> selection.toggle(game.id.toInt())
                            pick == null -> navigationState.backStack.add(game.detailNavKey)
                            pick.variants && !pick.multiple -> pickVariant(game)
                            else -> pickGame(game.id.toInt(), pick, selected, onSelect = { selected = it }) {
                                finishPick(pick.request, it)
                            }
                        }
                    }
                    pick?.let { PickConfirmButton(selected.size) { finishPick(it.request, selected) } }
                    BulkSelectionBar(
                        selection = selection,
                        inLibrary = viewModel.isOwnLibrary,
                        selectableIds = viewModel::selectableIds,
                        onEdit = viewModel::onLibraryEdit,
                        onUndo = viewModel::onLibraryEditUndo,
                    )
                }
                AnimatedVisibility(
                    visible = canDockFilters && uiState.showFilterSheet,
                    enter = expandHorizontally() + fadeIn(),
                    exit = shrinkHorizontally() + fadeOut(),
                ) {
                    Row(Modifier.fillMaxHeight()) {
                        VerticalDivider()
                        GameListFilterPanel(
                            filterState = uiState.filterState,
                            scope = filterScope,
                            options = filterOptions,
                            onFilterSearch = filterActions.onFilterSearch,
                            onFilterChange = filterActions.onFilterChange,
                            onReset = filterActions.onReset,
                            modifier = Modifier.width(FILTER_SIDEBAR_WIDTH).fillMaxHeight().padding(top = Dimens.ScreenPadding),
                        ) {
                            GridColumnsSection(uiState.columnCount, filterActions.onColumnCountChange)
                        }
                    }
                }
            }
        }

        if (!canDockFilters) {
            GameListFilters(uiState, filterOptions, filterActions, filterScope)
        }
    }
}

/** What the filters can do to the list, so the composables showing them don't hold the ViewModel. */
internal class GameListFilterActions(
    val onFilterSearch: (FilterSearchTarget, String) -> Unit,
    val onFilterChange: (GameListFilterState) -> Unit,
    val onReset: () -> Unit,
    val onDismiss: () -> Unit,
    val onColumnCountChange: (Int?) -> Unit,
)

@Composable
internal fun rememberFilterActions(viewModel: GameListViewModel) = remember(viewModel) {
    GameListFilterActions(
        onFilterSearch = viewModel.filterOptions::search,
        onFilterChange = viewModel::updateFilter,
        onReset = viewModel::resetFilter,
        onDismiss = { viewModel.toggleFilterSheet(false) },
        onColumnCountChange = viewModel::setColumnCount,
    )
}

/** The filter sheet, while it is open. */
@Composable
internal fun GameListFilters(
    uiState: GameListViewModel.UiState,
    filterOptions: FilterOptions.State,
    actions: GameListFilterActions,
    scope: FilterSheetScope,
) {
    if (uiState.showFilterSheet) {
        GameListFilterSheet(
            filterState = uiState.filterState,
            scope = scope,
            options = filterOptions,
            onFilterSearch = actions.onFilterSearch,
            onFilterChange = actions.onFilterChange,
            onReset = actions.onReset,
            onDismiss = actions.onDismiss,
        ) {
            GridColumnsSection(uiState.columnCount, actions.onColumnCountChange)
        }
    }
}

/** Toggles [gameId] among [selected] when picking several games, or hands it back right away. */
private fun pickGame(
    gameId: Int,
    pick: GamePick,
    selected: List<Int>,
    onSelect: (List<Int>) -> Unit,
    onPick: (List<Int>) -> Unit,
) = when {
    !pick.multiple -> onPick(listOf(gameId))
    gameId in selected -> onSelect(selected - gameId)
    else -> onSelect(selected + gameId)
}

/**
 * The active filters above the cover grid; the games in [selected] show as picked, under [hint] if any.
 * Each cover shows the user's library data, plus the value of the game the list is ordered by. [sortScope] decides
 * the fields the list can be sorted by, null when it cannot be sorted. [onSelect] starts
 * selecting games to act on together, where that is possible. [showStatus] as in `GameCoverCard`.
 */
@Composable
internal fun GameListBody(
    uiState: GameListViewModel.UiState,
    filterOptions: FilterOptions.State,
    filterActions: GameListFilterActions,
    onLoadMore: (lastVisibleIndex: Int) -> Unit,
    section: DiscoverSection?,
    sortScope: FilterSheetScope?,
    showStatus: Boolean,
    preset: GameListPreset?,
    selected: Set<Int>,
    hint: StringResource?,
    onSelect: ((Game) -> Unit)?,
    onGameClick: (Game) -> Unit,
) = Column(Modifier.fillMaxSize()) {
    val filter = uiState.filterState
    val inLibrary = sortScope == FilterSheetScope.LIBRARY
    // A search is ordered by relevance and the time to beat by its own source; the library keeps its order in both.
    val canSort = inLibrary || (sortScope != null && filter.searchQuery.isBlank() && !filter.hasTimeToBeatFilter)
    AnimatedVisibility(visible = canSort || filter.hasActiveFilters) {
        ActiveFilterChips(
            filterState = filter,
            knownOptions = filterOptions.knownOptions,
            preset = preset,
            onFilterChange = filterActions.onFilterChange,
            onReset = filterActions.onReset,
            modifier = Modifier.padding(top = ChipRowPadding),
            leading = if (canSort) {
                {
                    SortChip(
                        filterState = filter,
                        inLibrary = inLibrary,
                        inSection = section != null && !filter.hasActiveFilters,
                        onFilterChange = filterActions.onFilterChange,
                    )
                }
            } else {
                null
            },
        )
    }
    val listSort = if (inLibrary) filter.library.sortField.gameField else filter.sortField.takeIf { filter.searchQuery.isBlank() }
    // A custom filter drops the section's own query.
    val listSection = section?.takeUnless { filter.isActive }
    GameListResults(
        uiState = uiState,
        cardMetadata = { game ->
            uiState.libraryEntries[game.id]?.cardMetadata().orEmpty() +
                listOfNotNull((listSection?.cardMetadata(game) ?: listSort?.cardMetadata(game))?.let(::CoverBadge))
        },
        showStatus = showStatus,
        onGameClick = onGameClick,
        onLoadMore = onLoadMore,
        modifier = Modifier.weight(1f),
        selected = selected,
        onSelect = onSelect,
        // A pick never lists an event or a preset, so the headers don't compete.
        header = uiState.event?.let { event -> { EventHeader(event) } }
            ?: presetHeader(uiState, preset)
            ?: hint?.let { res -> { HintCard(stringResource(res)) } }
    )
}

/** The header of the preset's company, engine, collection or platform, while its filter is still applied. */
private fun presetHeader(uiState: GameListViewModel.UiState, preset: GameListPreset?): (@Composable () -> Unit)? {
    if (preset?.isAppliedTo(uiState.filterState) != true) return null
    return uiState.company?.let { { CompanyHeader(it) } }
        ?: uiState.engine?.let { { EngineHeader(it) } }
        ?: uiState.collection?.let { { CollectionHeader(it) } }
        ?: uiState.platform?.let { { PlatformHeader(it) } }
}

/** What to do on the list for this pick; null when tapping a game is self-explanatory. */
private fun GamePick.hint(): StringResource? = when {
    variants -> Res.string.gamelist__pick_hint_match
    multiple -> Res.string.gamelist__pick_hint_multiple
    else -> null
}

/** Confirms the games picked so far, over the grid's corner; it grows in with the first one. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PickConfirmButton(count: Int, onClick: () -> Unit) =
    Box(Modifier.fillMaxSize().navigationBarsPadding().padding(Dimens.ScreenPadding), Alignment.BottomEnd) {
        AnimatedVisibility(
            visible = count > 0,
            enter = scaleIn(MaterialTheme.motionScheme.fastSpatialSpec()) + fadeIn(),
            exit = scaleOut(MaterialTheme.motionScheme.fastSpatialSpec()) + fadeOut(),
        ) {
            ExtendedFloatingActionButton(
                onClick = onClick,
                modifier = Modifier.snackbarObstacle(),
                icon = { Icon(Icons.CheckW500Rounded, contentDescription = null) },
                text = {
                    AnimatedContent(count) { shown ->
                        Text(pluralStringResource(Res.plurals.gamelist__pick_confirm, shown, shown))
                    }
                },
            )
        }
    }

/** Turns selecting games on and off. */
@Composable
internal fun SelectButton(selection: GameSelection) = IconToggleButton(
    checked = selection.active,
    onCheckedChange = { if (it) selection.start() else selection.clear() },
    shapes = IconButtonDefaults.toggleableShapes(),
) {
    Icon(Icons.ChecklistW500Rounded, contentDescription = stringResource(Res.string.bulk__select))
}

/**
 * Opens the filter sheet. Checked means "filters are active": the button morphs from round to
 * rounded-square and fills with the primary container, instead of carrying a badge dot. Tapping
 * always opens the sheet; it never clears the filters.
 */
@Composable
internal fun FilterButton(hasActiveFilters: Boolean, onClick: () -> Unit) = IconToggleButton(
    checked = hasActiveFilters,
    onCheckedChange = { onClick() },
    shapes = IconButtonDefaults.toggleableShapes(),
    colors = IconButtonDefaults.iconToggleButtonColors(
        checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer
    )
) {
    Icon(
        Icons.TuneW500Rounded,
        contentDescription = stringResource(Res.string.gamelist__filter_title)
    )
}

/** The cover badge of a list ordered by this field: the value it sorts on. */
@Composable
private fun SortField.cardMetadata(game: Game): String? = when (this) {
    SortField.POPULARITY, SortField.USER_RATING -> game.ratingLabel(currentRatingScale())
    SortField.CRITICS_RATING ->
        game.aggregated_rating.takeIf { it > 0.0 }?.let { "★ ${currentRatingScale().format(it)}" }
    SortField.RELEASE_DATE -> ReleaseDate(date = game.first_release_date).displayDate()
    SortField.NAME -> null
}
