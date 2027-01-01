package it.maicol07.gamerlogue.ui.views.list

import at.released.igdbclient.apicalypse.ApicalypseQueryBuilder
import at.released.igdbclient.apicalypse.SortOrder
import at.released.igdbclient.dsl.field.field
import at.released.igdbclient.model.Game
import com.github.michaelbull.result.get
import it.maicol07.gamerlogue.extensions.ApicalypseQueryBuilderWhereBuilder
import it.maicol07.gamerlogue.extensions.sort
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/** Selectable range of grid columns, shared by the view model and the filter sheet's slider. */
const val MinColumns = 1
const val MaxColumns = 10

/** Upper bound of the "time to beat" slider, in hours; at the maximum the filter is off. */
const val MaxHoursToBeat = 100f

/** Upper bound of both rating sliders; at the maximum the filter is off. */
const val MaxRating = 100f

/** Bounds of the release-year range. The upper bound follows the clock, so next year's announced
 *  games stay selectable; both ends are shared by the filter state, the query and the slider. */
const val MinReleaseYear = 1970

val MaxReleaseYear = Clock.System.now().toLocalDateTime(TimeZone.UTC).year + 1

enum class ReleaseStatusFilter {
    ALL,
    RELEASED,
    UPCOMING,
}

enum class SortField {
    POPULARITY,
    USER_RATING,
    CRITICS_RATING,
    RELEASE_DATE,
    NAME,
}

enum class SortDirection {
    DESC,
    ASC,
}

/** A company's involvement in a game; maps to the boolean flags on IGDB's `involved_companies`. */
enum class CompanyRole(val igdbField: String) {
    DEVELOPER("developer"),
    PUBLISHER("publisher"),
    PORTING("porting"),
    SUPPORTING("supporting"),
}

/** The filter sections whose options are looked up on IGDB instead of being a fixed list. */
enum class FilterSearchTarget {
    COMPANY,
    FRANCHISE,
    ENGINE,
    KEYWORD,
    COLLECTION,
}

data class NamedSearchResult(
    val id: Int,
    val name: String,
    val logoImageId: String? = null
)

/** Query, results and loading flag of a single [FilterSearchTarget] lookup. */
data class FilterSearchState(
    val query: String = "",
    val results: List<NamedSearchResult> = emptyList(),
    val loading: Boolean = false,
)

data class GameListFilterState(
    val searchQuery: String = "",
    val sortField: SortField = SortField.POPULARITY,
    val sortDirection: SortDirection = SortDirection.DESC,
    val minUserRating: Float = 0f,
    val maxUserRating: Float = MaxRating,
    val minCriticsRating: Float = 0f,
    val maxCriticsRating: Float = MaxRating,
    val minReleaseYear: Int = MinReleaseYear,
    val maxReleaseYear: Int = MaxReleaseYear,
    val releaseStatus: ReleaseStatusFilter = ReleaseStatusFilter.ALL,
    val platformIds: Set<Int> = emptySet(),
    val playerPerspectiveIds: Set<Int> = emptySet(),
    val categoryIds: Set<Int> = emptySet(),
    val statusIds: Set<Int> = emptySet(),
    val genreIds: Set<Int> = emptySet(),
    val themeIds: Set<Int> = emptySet(),
    val gameModeIds: Set<Int> = emptySet(),
    val companyIds: Set<Int> = emptySet(),
    /** Per-company roles. A company absent from the map, or mapped to an empty set, matches any role. */
    val companyRoles: Map<Int, Set<CompanyRole>> = emptyMap(),
    val franchiseIds: Set<Int> = emptySet(),
    val gameEngineIds: Set<Int> = emptySet(),
    val keywordIds: Set<Int> = emptySet(),
    val collectionIds: Set<Int> = emptySet(),
    val minHoursToBeat: Float = 0f,
    val maxHoursToBeat: Float = MaxHoursToBeat,
    /** Only applies in library scope. */
    val library: LibraryFilterState = LibraryFilterState(),
    /** Only applies in the calendar: just the games in the user's backlog. */
    val backlogOnly: Boolean = false,
    /** What the advanced view builds; it replaces every filter above but [backlogOnly]. Null in the basic view. */
    val advanced: FilterQuery? = null,
)

/**
 * The `where` clauses of every filter the user can set. [baseGamesOnly] leaves out what shows up on another game's page:
 * editions, and the bundles and add-ons of a category the user didn't pick explicitly.
 */
internal fun ApicalypseQueryBuilderWhereBuilder.applyFilters(filter: GameListFilterState, baseGamesOnly: Boolean) {
    if (baseGamesOnly) Game.field.version_parent.isNull()
    filter.toQuery().gamesClause(hideAddons = baseGamesOnly).takeIf(String::isNotEmpty)?.let(::raw)
}

/** Sort clause of a custom filter; popularity falls back to the user rating outside a section's query. */
internal fun ApicalypseQueryBuilder.applySort(filter: GameListFilterState) {
    val order = if (filter.sortDirection == SortDirection.DESC) SortOrder.DESC else SortOrder.ASC
    // IGDB rejects a query carrying both `search` and `sort`: search results are relevancy-ordered.
    when (if (filter.searchQuery.isNotBlank()) null else filter.sortField) {
        null -> {}
        SortField.USER_RATING -> sort(Game.field.rating, order)
        SortField.CRITICS_RATING -> sort(Game.field.aggregated_rating, order)
        SortField.RELEASE_DATE -> sort(Game.field.first_release_date, order)
        SortField.NAME -> sort(Game.field.name, order)
        SortField.POPULARITY -> sort(Game.field.rating, order)
    }
}

/** These game ids by the [field] of their [games]; the ones without a value come last, whichever [direction]. */
internal fun List<Int>.sortedByGames(games: List<Game>, field: SortField, direction: SortDirection): List<Int> {
    val values = games.associate { it.id.toInt() to field.valueOf(it) }
    val (known, unknown) = partition { values[it] != null }
    val order: Comparator<Int> = if (direction == SortDirection.DESC) compareByDescending { values[it] } else compareBy { values[it] }
    return known.sortedWith(order) + unknown
}

/** What [game] is sorted by, or null when IGDB has no value for it. */
private fun SortField.valueOf(game: Game): Comparable<*>? = when (this) {
    SortField.POPULARITY, SortField.USER_RATING -> game.rating.takeIf { it > 0.0 }
    SortField.CRITICS_RATING -> game.aggregated_rating.takeIf { it > 0.0 }
    SortField.RELEASE_DATE -> game.first_release_date?.getEpochSecond()
    SortField.NAME -> game.name.lowercase().ifEmpty { null }
}

internal val DefaultFilterState = GameListFilterState()

/** These filters, in the order of [other]. */
internal fun GameListFilterState.withSortOf(other: GameListFilterState) = copy(
    sortField = other.sortField,
    sortDirection = other.sortDirection,
    library = library.copy(sortField = other.library.sortField, sortDirection = other.library.sortDirection),
)

/**
 * True when anything beyond the section's own default query is set.
 *
 * Compared against the default instance rather than field by field: a new filter is covered the
 * moment it is added to [GameListFilterState], with no second list to keep in sync.
 */
val GameListFilterState.isActive: Boolean
    get() = copy(advanced = null) != DefaultFilterState || (advanced != null && toQuery().groups.isNotEmpty())

/**
 * True when a filter other than the search bar query is set.
 *
 * The query and the sort have their own visible affordances, so they must not light up the filter button.
 */
val GameListFilterState.hasActiveFilters: Boolean
    get() = copy(searchQuery = "").withSortOf(DefaultFilterState).isActive

/** True when the time to beat is filtered in a way that can drive a list's pages, see [FilterQuery]. */
val GameListFilterState.hasTimeToBeatFilter: Boolean
    get() = toQuery().groups.singleOrNull().orEmpty().any { it is TimeToBeat }
