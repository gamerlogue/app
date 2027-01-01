// One small private composable per kind of filter section keeps the sheet readable.
@file:Suppress("TooManyFunctions")

package it.maicol07.gamerlogue.ui.views.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import at.released.igdbclient.model.GameCategoryEnum
import at.released.igdbclient.model.GameMode
import at.released.igdbclient.model.GameStatusEnum
import at.released.igdbclient.model.Genre
import at.released.igdbclient.model.PlayerPerspective
import at.released.igdbclient.model.Theme
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.calendar__backlog_only
import gamerlogue.sharedui.generated.resources.game__collections_title
import gamerlogue.sharedui.generated.resources.game__game_modes_title
import gamerlogue.sharedui.generated.resources.game__genres_title
import gamerlogue.sharedui.generated.resources.game__themes_title
import gamerlogue.sharedui.generated.resources.gamelist__company_role_developer
import gamerlogue.sharedui.generated.resources.gamelist__company_role_porting
import gamerlogue.sharedui.generated.resources.gamelist__company_role_publisher
import gamerlogue.sharedui.generated.resources.gamelist__company_role_supporting
import gamerlogue.sharedui.generated.resources.gamelist__critics_rating
import gamerlogue.sharedui.generated.resources.gamelist__filter_categories
import gamerlogue.sharedui.generated.resources.gamelist__filter_companies
import gamerlogue.sharedui.generated.resources.gamelist__filter_company_roles
import gamerlogue.sharedui.generated.resources.gamelist__filter_engines
import gamerlogue.sharedui.generated.resources.gamelist__filter_franchises
import gamerlogue.sharedui.generated.resources.gamelist__filter_keywords
import gamerlogue.sharedui.generated.resources.gamelist__filter_platforms
import gamerlogue.sharedui.generated.resources.gamelist__filter_player_perspectives
import gamerlogue.sharedui.generated.resources.gamelist__filter_status
import gamerlogue.sharedui.generated.resources.gamelist__filter_time_to_beat
import gamerlogue.sharedui.generated.resources.gamelist__filter_title
import gamerlogue.sharedui.generated.resources.gamelist__group_game
import gamerlogue.sharedui.generated.resources.gamelist__group_library
import gamerlogue.sharedui.generated.resources.gamelist__hours_range
import gamerlogue.sharedui.generated.resources.gamelist__hours_range_open
import gamerlogue.sharedui.generated.resources.gamelist__release_all
import gamerlogue.sharedui.generated.resources.gamelist__release_released
import gamerlogue.sharedui.generated.resources.gamelist__release_status
import gamerlogue.sharedui.generated.resources.gamelist__release_upcoming
import gamerlogue.sharedui.generated.resources.gamelist__release_year
import gamerlogue.sharedui.generated.resources.gamelist__reset
import gamerlogue.sharedui.generated.resources.gamelist__search_collections
import gamerlogue.sharedui.generated.resources.gamelist__search_companies
import gamerlogue.sharedui.generated.resources.gamelist__search_engines
import gamerlogue.sharedui.generated.resources.gamelist__search_franchises
import gamerlogue.sharedui.generated.resources.gamelist__search_keywords
import gamerlogue.sharedui.generated.resources.gamelist__sort_field_critics_rating
import gamerlogue.sharedui.generated.resources.gamelist__sort_field_name
import gamerlogue.sharedui.generated.resources.gamelist__sort_field_popularity
import gamerlogue.sharedui.generated.resources.gamelist__sort_field_release_date
import gamerlogue.sharedui.generated.resources.gamelist__sort_field_user_rating
import gamerlogue.sharedui.generated.resources.gamelist__user_rating
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.BookmarkW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.CalendarMonthW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.CategoryW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.CodeW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.DevicesW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.DomainW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.ExploreW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.HistoryW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.HourglassW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.InfoW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.Inventory2W500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.JoystickW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.LayersW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.NewsstandW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.PaletteW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.RefreshW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.StarW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.StyleW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.WandStarsW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.icons.AndroidSimpleIcons
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.icons.IosSimpleIcons
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.icons.LinuxSimpleIcons
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.icons.MacosSimpleIcons
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.icons.Playstation4SimpleIcons
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.icons.Playstation5SimpleIcons
import io.github.kingsword09.symbolcraft.symbols.icons.svgl.icons.WindowsSvgl
import io.github.kingsword09.symbolcraft.symbols.icons.svgl.icons.XboxSvgl
import it.maicol07.gamerlogue.core.AppPreferences
import it.maicol07.gamerlogue.extensions.igdb.icon
import it.maicol07.gamerlogue.extensions.igdb.localizedName
import it.maicol07.gamerlogue.ui.components.ConnectedButtonGroup
import it.maicol07.gamerlogue.ui.components.SingleSelectConnectedButtonGroup
import it.maicol07.gamerlogue.ui.components.layout.AdaptiveModalSheet
import it.maicol07.gamerlogue.ui.components.layout.SidePanelHandle
import it.maicol07.gamerlogue.ui.components.layout.SidePanelWidth
import it.maicol07.gamerlogue.ui.components.layout.rememberExpandedSheetState
import it.maicol07.gamerlogue.ui.theme.Dimens
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.math.roundToInt
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.Icons as SimpleIcons
import io.github.kingsword09.symbolcraft.symbols.icons.svgl.Icons as SvglIcons

private val SheetPadding = 16.dp
private val CardGap = 12.dp

/** What the docked filters at their widest leave to the list. */
private val DockedListWidth = 480.dp

/** Slider stops every 5 hours across the 0..[MaxHoursToBeat] span. */
private const val HoursToBeatSteps = 19

private val CompanyRole.label: StringResource
    get() = when (this) {
        CompanyRole.DEVELOPER -> Res.string.gamelist__company_role_developer
        CompanyRole.PUBLISHER -> Res.string.gamelist__company_role_publisher
        CompanyRole.PORTING -> Res.string.gamelist__company_role_porting
        CompanyRole.SUPPORTING -> Res.string.gamelist__company_role_supporting
    }

internal val SortField.label: StringResource
    get() = when (this) {
        SortField.POPULARITY -> Res.string.gamelist__sort_field_popularity
        SortField.USER_RATING -> Res.string.gamelist__sort_field_user_rating
        SortField.CRITICS_RATING -> Res.string.gamelist__sort_field_critics_rating
        SortField.RELEASE_DATE -> Res.string.gamelist__sort_field_release_date
        SortField.NAME -> Res.string.gamelist__sort_field_name
    }

internal val ReleaseStatusFilter.label: StringResource
    get() = when (this) {
        ReleaseStatusFilter.ALL -> Res.string.gamelist__release_all
        ReleaseStatusFilter.RELEASED -> Res.string.gamelist__release_released
        ReleaseStatusFilter.UPCOMING -> Res.string.gamelist__release_upcoming
    }

/** Slider stops of both rating sliders: one every 5 points across 0..[MaxRating]. */
internal const val RatingSteps = 19

/** IGDB ids of the option sets that are fixed rather than looked up. */
internal val PlayerPerspectiveIds = 1..7
internal val GenreIds = listOf(4, 5, 7, 8, 9, 10, 12, 13, 14, 15, 25, 31, 32, 33, 34, 35, 36)
internal val ThemeIds = listOf(1, 17, 18, 19, 20, 21, 22, 23, 27, 33, 35, 38, 39, 43, 44)
internal val GameModeIds = 1..6

internal val FilterCategories = listOf(
    GameCategoryEnum.MAIN_GAME,
    GameCategoryEnum.DLC_ADDON,
    GameCategoryEnum.EXPANSION,
    GameCategoryEnum.REMAKE,
    GameCategoryEnum.REMASTER,
    GameCategoryEnum.BUNDLE,
    GameCategoryEnum.STANDALONE_EXPANSION,
    GameCategoryEnum.MOD,
)

internal val FilterStatuses = listOf(
    GameStatusEnum.RELEASED,
    GameStatusEnum.EARLY_ACCESS,
    GameStatusEnum.ALPHA,
    GameStatusEnum.BETA,
    GameStatusEnum.DELISTED,
    GameStatusEnum.CANCELLED,
)

internal data class FilterPlatform(val id: Int, val name: String, val icon: ImageVector?)

internal val PopularPlatforms = listOf(
    FilterPlatform(6, "PC", SvglIcons.WindowsSvgl),
    FilterPlatform(167, "PS5", SimpleIcons.Playstation5SimpleIcons),
    FilterPlatform(48, "PS4", SimpleIcons.Playstation4SimpleIcons),
    FilterPlatform(169, "Xbox Series X|S", SvglIcons.XboxSvgl),
    FilterPlatform(49, "Xbox One", SvglIcons.XboxSvgl),
    FilterPlatform(130, "Switch", Icons.JoystickW500Rounded),
    FilterPlatform(14, "Mac", SimpleIcons.MacosSimpleIcons),
    FilterPlatform(3, "Linux", SimpleIcons.LinuxSimpleIcons),
    FilterPlatform(39, "iOS", SimpleIcons.IosSimpleIcons),
    FilterPlatform(34, "Android", SimpleIcons.AndroidSimpleIcons),
)

/** The list a [GameListFilterSheet] filters, which decides the sections it offers. */
enum class FilterSheetScope {
    /** IGDB's games, in any order. */
    GAMES,

    /** The user's library entries in one status. */
    LIBRARY,

    /** Upcoming releases, always in release order. */
    CALENDAR,
}

/**
 * [FilterSheetScope.LIBRARY] adds the library filters; [FilterSheetScope.CALENDAR] has the backlog
 * toggle instead of the release status. The sort is not here, see [SortChip]. [leadingSections] go first, e.g. the grid columns.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameListFilterSheet(
    filterState: GameListFilterState,
    scope: FilterSheetScope,
    options: FilterOptions.State,
    onFilterSearch: (FilterSearchTarget, String) -> Unit,
    onFilterChange: (GameListFilterState) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
    leadingSections: @Composable ColumnScope.() -> Unit = {},
) = AdaptiveModalSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberExpandedSheetState(),
    sideWidth = rememberFilterPanelWidth(),
) {
    GameListFilterPanel(
        filterState = filterState,
        scope = scope,
        options = options,
        onFilterSearch = onFilterSearch,
        onFilterChange = onFilterChange,
        onReset = onReset,
        leadingSections = leadingSections,
    )
}

/** The width last given to the filters, whether in the sheet or docked. */
@Composable
private fun rememberFilterPanelWidth(): SidePanelWidth {
    val preferences = koinInject<AppPreferences>()
    return remember(preferences) { SidePanelWidth(preferences.filterPanelWidth.dp) { preferences.filterPanelWidth = it.value.roundToInt() } }
}

/** [panel] docked at the end of a screen [screenWidth] wide, resized from the divider. */
@Composable
internal fun DockedFilters(screenWidth: Dp, panel: @Composable (Modifier) -> Unit) {
    val width = rememberFilterPanelWidth()
    val max = screenWidth - DockedListWidth
    Row(Modifier.fillMaxHeight()) {
        VerticalDivider()
        Box {
            panel(Modifier.width(width.within(max)).fillMaxHeight().padding(top = Dimens.ScreenPadding))
            SidePanelHandle(width, max)
        }
    }
}

/**
 * Scrollable filter controls shared by [GameListFilterSheet] and [DockedFilters].
 */
@Composable
fun GameListFilterPanel(
    filterState: GameListFilterState,
    scope: FilterSheetScope,
    options: FilterOptions.State,
    onFilterSearch: (FilterSearchTarget, String) -> Unit,
    onFilterChange: (GameListFilterState) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
    leadingSections: @Composable ColumnScope.() -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = SheetPadding)
            .padding(bottom = SheetPadding)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(CardGap)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(Res.string.gamelist__filter_title),
                style = MaterialTheme.typography.headlineSmallEmphasized
            )
            FilledTonalButton(shapes = ButtonDefaults.shapes(), onClick = onReset) {
                Icon(
                    Icons.RefreshW500Rounded,
                    contentDescription = null,
                    modifier = Modifier.size(ButtonDefaults.IconSize)
                )
                Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                Text(stringResource(Res.string.gamelist__reset))
            }
        }

        AiFilterField(filterState, scope, onFilterChange)
        leadingSections()

        if (scope == FilterSheetScope.CALENDAR) {
            FilterCard {
                FilterSectionHeader(icon = Icons.BookmarkW500Rounded, title = Res.string.calendar__backlog_only) {
                    Switch(
                        checked = filterState.backlogOnly,
                        onCheckedChange = { onFilterChange(filterState.copy(backlogOnly = it)) }
                    )
                }
            }
        }

        FilterViews(filterState, scope, options, onFilterSearch, onFilterChange)
    }
}

/** The filters always in view; the others are in [MoreFilterSections]. */
@Composable
internal fun MainFilterSections(
    filterState: GameListFilterState,
    scope: FilterSheetScope,
    onFilterChange: (GameListFilterState) -> Unit,
) {
    // The entry filters and the game filters form two titled groups: they act on
    // different data, the user's entries versus IGDB's games.
    if (scope == FilterSheetScope.LIBRARY) {
        FilterGroupTitle(Res.string.gamelist__group_library)
        LibraryFilterSections(
            filter = filterState.library,
            onFilterChange = { onFilterChange(filterState.copy(library = it)) }
        )
        FilterGroupTitle(Res.string.gamelist__group_game)
    }

    MultiSelectFilterSection(
        icon = Icons.CategoryW500Rounded,
        title = Res.string.game__genres_title,
        options = GenreIds.map { Genre(it.toLong()) },
        idOf = { it.id.toInt() },
        selected = filterState.genreIds,
        onSelectedChange = { onFilterChange(filterState.copy(genreIds = it)) },
        label = { it.localizedName },
        optionIcon = { it.icon }
    )

    MultiSelectFilterSection(
        icon = Icons.DevicesW500Rounded,
        title = Res.string.gamelist__filter_platforms,
        options = PopularPlatforms,
        idOf = FilterPlatform::id,
        selected = filterState.platformIds,
        onSelectedChange = { onFilterChange(filterState.copy(platformIds = it)) },
        label = { it.name },
        optionIcon = { it.icon }
    )

    RangeFilterSection(
        icon = Icons.StarW500Rounded,
        title = Res.string.gamelist__user_rating,
        trailingText = { "★ ${it.start.toInt()} – ${it.endInclusive.toInt()}" },
        value = filterState.minUserRating..filterState.maxUserRating,
        valueRange = 0f..MaxRating,
        steps = RatingSteps,
        onValueChangeFinished = { range ->
            onFilterChange(filterState.copy(minUserRating = range.start, maxUserRating = range.endInclusive))
        }
    )

    RangeFilterSection(
        icon = Icons.HistoryW500Rounded,
        title = Res.string.gamelist__release_year,
        trailingText = { "${it.start.toInt()} – ${it.endInclusive.toInt()}" },
        value = filterState.minReleaseYear.toFloat()..filterState.maxReleaseYear.toFloat(),
        valueRange = MinReleaseYear.toFloat()..MaxReleaseYear.toFloat(),
        // One stop per year, both ends included.
        steps = MaxReleaseYear - MinReleaseYear - 1,
        onValueChangeFinished = { range ->
            onFilterChange(
                filterState.copy(
                    minReleaseYear = range.start.toInt(),
                    maxReleaseYear = range.endInclusive.toInt()
                )
            )
        }
    )
}

@Composable
@Suppress("LongMethod")
internal fun MoreFilterSections(
    filterState: GameListFilterState,
    scope: FilterSheetScope,
    options: FilterOptions.State,
    onFilterSearch: (FilterSearchTarget, String) -> Unit,
    onFilterChange: (GameListFilterState) -> Unit,
) {
    val (filterSearches, defaultOptions, knownOptions) = options
    if (scope == FilterSheetScope.LIBRARY) {
        FilterGroupTitle(Res.string.gamelist__group_library)
        MoreLibraryFilterSections(
            filter = filterState.library,
            onFilterChange = { onFilterChange(filterState.copy(library = it)) }
        )
        FilterGroupTitle(Res.string.gamelist__group_game)
    }

    RangeFilterSection(
        icon = Icons.WandStarsW500Rounded,
        title = Res.string.gamelist__critics_rating,
        trailingText = { "★ ${it.start.toInt()} – ${it.endInclusive.toInt()}" },
        value = filterState.minCriticsRating..filterState.maxCriticsRating,
        valueRange = 0f..MaxRating,
        steps = RatingSteps,
        onValueChangeFinished = { range ->
            onFilterChange(
                filterState.copy(minCriticsRating = range.start, maxCriticsRating = range.endInclusive)
            )
        }
    )

    // Hours of the "normal" completion time.
    if (scope != FilterSheetScope.CALENDAR) {
        RangeFilterSection(
            icon = Icons.HourglassW500Rounded,
            title = Res.string.gamelist__filter_time_to_beat,
            trailingText = { range ->
                if (range.endInclusive >= MaxHoursToBeat) {
                    stringResource(Res.string.gamelist__hours_range_open, range.start.toInt())
                } else {
                    stringResource(
                        Res.string.gamelist__hours_range,
                        range.start.toInt(),
                        range.endInclusive.toInt()
                    )
                }
            },
            value = filterState.minHoursToBeat..filterState.maxHoursToBeat,
            valueRange = 0f..MaxHoursToBeat,
            steps = HoursToBeatSteps,
            onValueChangeFinished = { range ->
                onFilterChange(
                    filterState.copy(minHoursToBeat = range.start, maxHoursToBeat = range.endInclusive)
                )
            }
        )
    }

    if (scope != FilterSheetScope.CALENDAR) {
        FilterCard {
            FilterSectionHeader(
                icon = Icons.CalendarMonthW500Rounded,
                title = Res.string.gamelist__release_status
            )
            SingleSelectConnectedButtonGroup(
                options = ReleaseStatusFilter.entries,
                selected = filterState.releaseStatus,
                onSelectedChange = { newStatus ->
                    onFilterChange(filterState.copy(releaseStatus = newStatus ?: ReleaseStatusFilter.ALL))
                },
                toggleButtonText = { status -> stringResource(status.label) },
                deselectable = false
            )
        }
    }

    MultiSelectFilterSection(
        icon = Icons.ExploreW500Rounded,
        title = Res.string.gamelist__filter_player_perspectives,
        options = PlayerPerspectiveIds.map { PlayerPerspective(it.toLong()) },
        idOf = { it.id.toInt() },
        selected = filterState.playerPerspectiveIds,
        onSelectedChange = { onFilterChange(filterState.copy(playerPerspectiveIds = it)) },
        label = { it.localizedName },
        optionIcon = { it.icon }
    )

    MultiSelectFilterSection(
        icon = Icons.LayersW500Rounded,
        title = Res.string.gamelist__filter_categories,
        options = FilterCategories,
        idOf = GameCategoryEnum::ordinal,
        selected = filterState.categoryIds,
        onSelectedChange = { onFilterChange(filterState.copy(categoryIds = it)) },
        label = { it.localizedName }
    )

    MultiSelectFilterSection(
        icon = Icons.InfoW500Rounded,
        title = Res.string.gamelist__filter_status,
        options = FilterStatuses,
        idOf = GameStatusEnum::ordinal,
        selected = filterState.statusIds,
        onSelectedChange = { onFilterChange(filterState.copy(statusIds = it)) },
        label = { it.localizedName }
    )

    MultiSelectFilterSection(
        icon = Icons.PaletteW500Rounded,
        title = Res.string.game__themes_title,
        options = ThemeIds.map { Theme(it.toLong()) },
        idOf = { it.id.toInt() },
        selected = filterState.themeIds,
        onSelectedChange = { onFilterChange(filterState.copy(themeIds = it)) },
        label = { it.localizedName },
        optionIcon = { it.icon }
    )

    MultiSelectFilterSection(
        icon = Icons.JoystickW500Rounded,
        title = Res.string.game__game_modes_title,
        options = GameModeIds.map { GameMode(it.toLong()) },
        idOf = { it.id.toInt() },
        selected = filterState.gameModeIds,
        onSelectedChange = { onFilterChange(filterState.copy(gameModeIds = it)) },
        label = { it.localizedName },
        optionIcon = { it.icon }
    )

    // Developer / Publisher, with the role the company had on the game
    SearchableFilterSection(
        icon = Icons.DomainW500Rounded,
        title = Res.string.gamelist__filter_companies,
        placeholder = stringResource(Res.string.gamelist__search_companies),
        target = FilterSearchTarget.COMPANY,
        defaultOptions = defaultOptions[FilterSearchTarget.COMPANY].orEmpty(),
        searchState = filterSearches[FilterSearchTarget.COMPANY] ?: FilterSearchState(),
        knownOptions = knownOptions[FilterSearchTarget.COMPANY].orEmpty(),
        selected = filterState.companyIds,
        showLogos = true,
        onFilterSearch = onFilterSearch,
        onSelectedChange = { ids ->
            // Drop the roles of a deselected company: a leftover entry (even an empty role
            // set) would keep the filter looking active while matching nothing.
            onFilterChange(
                filterState.copy(
                    companyIds = ids,
                    companyRoles = filterState.companyRoles.filterKeys { it in ids }
                )
            )
        }
    ) { selectedCompanies ->
        CompanyRoles(selectedCompanies, filterState.companyRoles) { onFilterChange(filterState.copy(companyRoles = it)) }
    }

    SearchableFilterSection(
        icon = Icons.NewsstandW500Rounded,
        title = Res.string.gamelist__filter_franchises,
        placeholder = stringResource(Res.string.gamelist__search_franchises),
        target = FilterSearchTarget.FRANCHISE,
        defaultOptions = defaultOptions[FilterSearchTarget.FRANCHISE].orEmpty(),
        searchState = filterSearches[FilterSearchTarget.FRANCHISE] ?: FilterSearchState(),
        knownOptions = knownOptions[FilterSearchTarget.FRANCHISE].orEmpty(),
        selected = filterState.franchiseIds,
        onFilterSearch = onFilterSearch,
        onSelectedChange = { onFilterChange(filterState.copy(franchiseIds = it)) }
    )

    SearchableFilterSection(
        icon = Icons.Inventory2W500Rounded,
        title = Res.string.game__collections_title,
        placeholder = stringResource(Res.string.gamelist__search_collections),
        target = FilterSearchTarget.COLLECTION,
        defaultOptions = defaultOptions[FilterSearchTarget.COLLECTION].orEmpty(),
        searchState = filterSearches[FilterSearchTarget.COLLECTION] ?: FilterSearchState(),
        knownOptions = knownOptions[FilterSearchTarget.COLLECTION].orEmpty(),
        selected = filterState.collectionIds,
        onFilterSearch = onFilterSearch,
        onSelectedChange = { onFilterChange(filterState.copy(collectionIds = it)) }
    )

    SearchableFilterSection(
        icon = Icons.CodeW500Rounded,
        title = Res.string.gamelist__filter_engines,
        placeholder = stringResource(Res.string.gamelist__search_engines),
        target = FilterSearchTarget.ENGINE,
        defaultOptions = defaultOptions[FilterSearchTarget.ENGINE].orEmpty(),
        searchState = filterSearches[FilterSearchTarget.ENGINE] ?: FilterSearchState(),
        knownOptions = knownOptions[FilterSearchTarget.ENGINE].orEmpty(),
        selected = filterState.gameEngineIds,
        showLogos = true,
        onFilterSearch = onFilterSearch,
        onSelectedChange = { onFilterChange(filterState.copy(gameEngineIds = it)) }
    )

    SearchableFilterSection(
        icon = Icons.StyleW500Rounded,
        title = Res.string.gamelist__filter_keywords,
        placeholder = stringResource(Res.string.gamelist__search_keywords),
        target = FilterSearchTarget.KEYWORD,
        defaultOptions = defaultOptions[FilterSearchTarget.KEYWORD].orEmpty(),
        searchState = filterSearches[FilterSearchTarget.KEYWORD] ?: FilterSearchState(),
        knownOptions = knownOptions[FilterSearchTarget.KEYWORD].orEmpty(),
        selected = filterState.keywordIds,
        onFilterSearch = onFilterSearch,
        onSelectedChange = { onFilterChange(filterState.copy(keywordIds = it)) }
    )
}

/** One role group per selected company: the role applies to that company alone. */
@Composable
internal fun CompanyRoles(
    companies: List<NamedSearchResult>,
    companyRoles: Map<Int, Set<CompanyRole>>,
    onRolesChange: (Map<Int, Set<CompanyRole>>) -> Unit,
) = Column(verticalArrangement = Arrangement.spacedBy(CardGap)) {
    companies.forEach { company ->
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(Res.string.gamelist__filter_company_roles, company.name),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val roles = companyRoles[company.id].orEmpty()
            ConnectedButtonGroup(
                options = CompanyRole.entries,
                checked = { role -> roles.contains(role) },
                onCheckedChange = { role, isChecked ->
                    val updated = if (isChecked) roles + role else roles - role
                    // An empty set means "any role"; storing it would leave the filter
                    // looking active with nothing selected.
                    onRolesChange(if (updated.isEmpty()) companyRoles - company.id else companyRoles + (company.id to updated))
                },
                toggleButtonText = { role -> stringResource(role.label) },
                showChecks = true,
                multiple = true
            )
        }
    }
}
