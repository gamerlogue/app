package it.maicol07.gamerlogue.ui.views.list

import at.released.igdbclient.apicalypse.ApicalypseQueryBuilder
import at.released.igdbclient.apicalypse.SortOrder
import at.released.igdbclient.dsl.field.IgdbRequestField
import at.released.igdbclient.dsl.field.IgdbRequestFieldDsl
import at.released.igdbclient.dsl.field.field
import at.released.igdbclient.model.Game
import com.github.michaelbull.result.get
import it.maicol07.gamerlogue.extensions.ApicalypseQueryBuilderWhereBuilder
import it.maicol07.gamerlogue.extensions.alreadyReleased
import it.maicol07.gamerlogue.extensions.noBundlesOrAddons
import it.maicol07.gamerlogue.extensions.notYetReleased
import it.maicol07.gamerlogue.extensions.sort
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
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
)

/**
 * Editions show up on their base game's page only, bundles and add-ons on their game's page; a
 * category the user picked explicitly wins, bundles and add-ons included.
 */
internal fun ApicalypseQueryBuilderWhereBuilder.baseGamesOnly(filter: GameListFilterState) {
    Game.field.version_parent.isNull()
    if (filter.categoryIds.isEmpty()) noBundlesOrAddons()
}

/** The `where` clauses of every filter the user can set, ordered as they appear in the filter sheet. */
@Suppress("CyclomaticComplexMethod")
internal fun ApicalypseQueryBuilderWhereBuilder.applyFilters(filter: GameListFilterState) {
    if (filter.minUserRating > 0f) {
        Game.field.rating greaterThanOrEqual filter.minUserRating.toDouble()
    }
    if (filter.maxUserRating < MaxRating) {
        Game.field.rating lessThanOrEqual filter.maxUserRating.toDouble()
    }

    if (filter.minCriticsRating > 0f) {
        Game.field.aggregated_rating greaterThanOrEqual filter.minCriticsRating.toDouble()
    }
    if (filter.maxCriticsRating < MaxRating) {
        Game.field.aggregated_rating lessThanOrEqual filter.maxCriticsRating.toDouble()
    }

    when (filter.releaseStatus) {
        ReleaseStatusFilter.RELEASED -> alreadyReleased()
        ReleaseStatusFilter.UPCOMING -> notYetReleased()
        ReleaseStatusFilter.ALL -> {}
    }

    if (filter.minReleaseYear > MinReleaseYear) {
        val startEpoch = LocalDateTime(filter.minReleaseYear, 1, 1, 0, 0).toInstant(TimeZone.UTC).epochSeconds
        Game.field.first_release_date greaterThanOrEqual startEpoch
    }
    if (filter.maxReleaseYear < MaxReleaseYear) {
        // Last second of the year: the start of the next one, minus one.
        val endEpoch = LocalDateTime(filter.maxReleaseYear + 1, 1, 1, 0, 0).toInstant(TimeZone.UTC).epochSeconds - 1
        Game.field.first_release_date lessThanOrEqual endEpoch
    }

    anyOf(Game.field.platforms, filter.platformIds)
    anyOf(Game.field.player_perspectives, filter.playerPerspectiveIds)
    // IGDB no longer fills the deprecated `category`; `game_type` ids match its values.
    anyOf(Game.field.game_type, filter.categoryIds)
    anyOf(Game.field.status, filter.statusIds)
    anyOf(Game.field.genres, filter.genreIds)
    anyOf(Game.field.themes, filter.themeIds)
    anyOf(Game.field.game_modes, filter.gameModeIds)
    anyOf(Game.field.franchises, filter.franchiseIds)
    anyOf(Game.field.game_engines, filter.gameEngineIds)
    anyOf(Game.field.keywords, filter.keywordIds)
    anyOf(Game.field.collections, filter.collectionIds)

    filter.companiesClause()?.let { raw(it) }
}

/** `inAny` over an id set, skipped when the set is empty (an empty `= ()` is an IGDB syntax error). */
private fun ApicalypseQueryBuilderWhereBuilder.anyOf(field: IgdbRequestField<*>, ids: Set<Int>) {
    if (ids.isNotEmpty()) field inAny ids.map(Int::toString)
}

private fun ApicalypseQueryBuilderWhereBuilder.anyOf(field: IgdbRequestFieldDsl<*, *>, ids: Set<Int>) {
    if (ids.isNotEmpty()) field inAny ids.map(Int::toString)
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

internal val DefaultFilterState = GameListFilterState()

/**
 * True when anything beyond the section's own default query is set.
 *
 * Compared against the default instance rather than field by field: a new filter is covered the
 * moment it is added to [GameListFilterState], with no second list to keep in sync.
 */
val GameListFilterState.isActive: Boolean
    get() = this != DefaultFilterState

/**
 * True when a filter other than the search bar query is set.
 *
 * The query has its own visible affordance, so it must not light up the filter button.
 */
val GameListFilterState.hasActiveFilters: Boolean
    get() = copy(searchQuery = "").isActive

/** True when the time-to-beat range is narrower than the full slider span. */
val GameListFilterState.hasTimeToBeatFilter: Boolean
    get() = minHoursToBeat > 0f || maxHoursToBeat < MaxHoursToBeat

/**
 * The `involved_companies` clause, or null when no company is selected.
 *
 * Each company is its own-parenthesised group, so its roles apply to that company alone; the groups
 * are OR-ed together, as are the roles inside a group. A company with no role matches any role.
 */
private fun GameListFilterState.companiesClause(): String? = companyIds
    .takeIf { it.isNotEmpty() }
    ?.joinToString(" | ") { companyId ->
        val roles = companyRoles[companyId].orEmpty()
        if (roles.isEmpty()) {
            "involved_companies.company = $companyId"
        } else {
            val roleClause = roles.joinToString(" | ") { "involved_companies.${it.igdbField} = true" }
            "(involved_companies.company = $companyId & ($roleClause))"
        }
    }
    ?.let { if (companyIds.size > 1) "($it)" else it }
