package it.maicol07.gamerlogue.ui.views.list

import it.maicol07.gamerlogue.data.LibraryEntry
import it.maicol07.gamerlogue.data.LibraryEntrySchema.CompletionStatus
import it.maicol07.gamerlogue.data.MINUTES_PER_HOUR
import it.maicol07.gamerlogue.extensions.ApicalypseQueryBuilderWhereBuilder
import it.maicol07.gamerlogue.extensions.alreadyReleased
import it.maicol07.gamerlogue.extensions.noBundlesOrAddons
import it.maicol07.gamerlogue.extensions.notYetReleased
import it.maicol07.gamerlogue.services.ExternalService
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.math.roundToInt

/**
 * What a list is filtered by: a game has to meet every condition of at least one of the [groups]. No group, or an empty
 * one, lets every game through.
 *
 * Outside the library [TimeToBeat] only works in a single group: IGDB keeps the times on an endpoint of their own, whose
 * results cannot be OR-ed with the other groups' while paging.
 */
data class FilterQuery(val groups: List<List<FilterCondition>>) {
    /** Without the conditions still waiting for a value, and the groups they leave empty. */
    fun complete() = FilterQuery(groups.map { it.filter(FilterCondition::isComplete) }.filter { it.isNotEmpty() })
}

sealed interface FilterCondition {
    /** False while there is no value to compare with, as in a condition just added. */
    val isComplete: Boolean
        get() = true
}

/** How a game's options, e.g. its genres, compare with the ones picked. [NONE] keeps the games without any. */
enum class OptionOperator { ANY, ALL, NONE }

/** A condition IGDB checks, as part of a `where`. */
sealed interface GameCondition : FilterCondition {
    fun ApicalypseQueryBuilderWhereBuilder.addClause()
}

/** A condition on the user's entry, checked by the app on the entries it has loaded. */
sealed interface LibraryCondition : FilterCondition {
    fun matches(entry: LibraryEntry): Boolean
}

/** A field of an IGDB game, by its name there. */
sealed interface GameField {
    val igdbName: String
}

/** [multiple] says a game can have several options. */
enum class GameOptionField(override val igdbName: String, val multiple: Boolean = true) : GameField {
    PLATFORM("platforms"),
    PLAYER_PERSPECTIVE("player_perspectives"),

    /** IGDB no longer fills the deprecated `category`; `game_type` ids match its values. */
    CATEGORY("game_type", multiple = false),
    STATUS("status", multiple = false),
    GENRE("genres"),
    THEME("themes"),
    GAME_MODE("game_modes"),
    FRANCHISE("franchises"),
    ENGINE("game_engines"),
    KEYWORD("keywords"),
    COLLECTION("collections"),
}

enum class GameNumberField(override val igdbName: String) : GameField {
    USER_RATING("rating"),
    CRITICS_RATING("aggregated_rating"),
    RELEASE_YEAR("first_release_date"),
}

/** [OptionOperator.ALL] is a syntax error on the fields that aren't [GameOptionField.multiple]. */
data class GameOptions(val field: GameOptionField, val operator: OptionOperator, val ids: Set<Int>) : GameCondition {
    override val isComplete get() = ids.isNotEmpty()

    override fun ApicalypseQueryBuilderWhereBuilder.addClause() {
        // An empty `= ()` is a syntax error on IGDB.
        if (ids.isEmpty()) return
        val values = ids.map(Int::toString)
        when (operator) {
            OptionOperator.ANY -> field.igdbName inAny values
            OptionOperator.ALL -> field.igdbName `in` values
            // IGDB answers `= !(…)` with a syntax error.
            OptionOperator.NONE -> field.igdbName notEqualTo values.joinToString(",", "(", ")")
        }
    }
}

/** A span with its bounds included; a null one is open. They are whole numbers: IGDB rejects a decimal one, `80.0` too. */
data class GameNumbers(val field: GameNumberField, val min: Int?, val max: Int?) : GameCondition {
    override val isComplete get() = min != null || max != null

    override fun ApicalypseQueryBuilderWhereBuilder.addClause() {
        if (field == GameNumberField.RELEASE_YEAR) {
            min?.let { field.igdbName greaterThanOrEqual startOfYear(it) }
            // Last second of the year: the start of the next one, minus one.
            max?.let { field.igdbName lessThanOrEqual startOfYear(it + 1) - 1 }
        } else {
            min?.let { field.igdbName greaterThanOrEqual it }
            max?.let { field.igdbName lessThanOrEqual it }
        }
    }

    private fun startOfYear(year: Int) = LocalDateTime(year, 1, 1, 0, 0).toInstant(TimeZone.UTC).epochSeconds
}

/** IGDB has no value for [field]. */
data class GameNotSet(val field: GameField) : GameCondition {
    override fun ApicalypseQueryBuilderWhereBuilder.addClause() {
        field.igdbName.isNull()
    }
}

data class GameReleased(val released: Boolean) : GameCondition {
    override fun ApicalypseQueryBuilderWhereBuilder.addClause() = if (released) alreadyReleased() else notYetReleased()
}

/**
 * Games any of the companies worked on, each in one of its [roles] or, without any, in whichever role.
 *
 * There is no other operator: IGDB checks `involved_companies.company` one company at a time, so a negation keeps every
 * game with some other company, and "all of" is a syntax error.
 */
data class GameCompanies(val ids: Set<Int>, val roles: Map<Int, Set<CompanyRole>>) : GameCondition {
    override val isComplete get() = ids.isNotEmpty()

    override fun ApicalypseQueryBuilderWhereBuilder.addClause() {
        if (ids.isEmpty()) return
        // Each company is its own-parenthesised group, so its roles apply to that company alone.
        val clause = ids.joinToString(" | ") { id ->
            val company = "involved_companies.company = $id"
            val roleClause = roles[id].orEmpty().joinToString(" | ") { "involved_companies.${it.igdbField} = true" }
            if (roleClause.isEmpty()) company else "($company & ($roleClause))"
        }
        raw(if (ids.size > 1) "($clause)" else clause)
    }
}

/** Hours of the "normal" completion time, bounds included; a null one is open. */
data class TimeToBeat(val minHours: Float?, val maxHours: Float?) : FilterCondition {
    override val isComplete get() = minHours != null || maxHours != null
}

enum class LibraryNumberField(val valueOf: (LibraryEntry) -> Double?) {
    RATING({ it.rating?.toDouble() }),

    /** In hours. */
    PLAYED_TIME({ entry -> entry.playedTime?.let { it.toDouble() / MINUTES_PER_HOUR } }),
}

enum class LibraryDateField(val valueOf: (LibraryEntry) -> LocalDate?) {
    START_DATE({ it.startLocalDate }),
    END_DATE({ it.endLocalDate }),
    ADDED_AT({ it.addedLocalDate }),
    SERVICE_UPDATED_AT({ it.serviceUpdatedLocalDate }),
}

/** A span with its bounds included; a null one is open. An entry without a value is out of any span. */
data class LibraryNumbers(val field: LibraryNumberField, val min: Double?, val max: Double?) : LibraryCondition {
    override val isComplete get() = min != null || max != null

    override fun matches(entry: LibraryEntry): Boolean {
        val value = field.valueOf(entry) ?: return false
        return (min == null || value >= min) && (max == null || value <= max)
    }
}

/** As [LibraryNumbers], by day. */
data class LibraryDates(val field: LibraryDateField, val span: DateSpan) : LibraryCondition {
    override val isComplete get() = span.from != null || span.to != null

    override fun matches(entry: LibraryEntry): Boolean {
        val value = field.valueOf(entry) ?: return false
        return (span.from == null || value >= span.from) && (span.to == null || value <= span.to)
    }
}

data class LibraryNumberNotSet(val field: LibraryNumberField) : LibraryCondition {
    override fun matches(entry: LibraryEntry) = field.valueOf(entry) == null
}

data class LibraryDateNotSet(val field: LibraryDateField) : LibraryCondition {
    override fun matches(entry: LibraryEntry) = field.valueOf(entry) == null
}

/** The entry's completion is one of [statuses]; null stands for none set. */
data class LibraryCompletion(val statuses: Set<CompletionStatus?>) : LibraryCondition {
    override val isComplete get() = statuses.isNotEmpty()

    override fun matches(entry: LibraryEntry) = entry.completionStatus in statuses
}

data class LibraryOwned(val owned: Boolean) : LibraryCondition {
    override fun matches(entry: LibraryEntry) = entry.owned == owned
}

/** [services] are `ExternalService` names, as in [LibraryEntry.ownedOn]. */
data class LibraryOwnedOn(val operator: OptionOperator, val services: Set<String>) : LibraryCondition {
    override val isComplete get() = services.isNotEmpty()

    override fun matches(entry: LibraryEntry) = when (operator) {
        OptionOperator.ANY -> services.any { it in entry.ownedOn }
        OptionOperator.ALL -> entry.ownedOn.containsAll(services)
        OptionOperator.NONE -> services.none { it in entry.ownedOn }
    }
}

/**
 * The `where` clause of the conditions IGDB checks, empty when every game passes. [hideAddons] leaves bundles and add-ons
 * out of the groups that don't ask for a category: they show up on their game's page.
 */
internal fun FilterQuery.gamesClause(hideAddons: Boolean): String {
    val clauses = groups.ifEmpty { listOf(emptyList()) }.map { it.gamesClause(hideAddons) }
    return when {
        clauses.any(String::isEmpty) -> ""
        clauses.size == 1 -> clauses.single()
        else -> clauses.joinToString(" | ", "(", ")") { "($it)" }
    }
}

private fun List<FilterCondition>.gamesClause(hideAddons: Boolean): String {
    val picksCategory = any { it is GameOptions && it.field == GameOptionField.CATEGORY && it.operator == OptionOperator.ANY }
    return ApicalypseQueryBuilderWhereBuilder().apply {
        filterIsInstance<GameCondition>().forEach { with(it) { addClause() } }
        if (hideAddons && !picksCategory) noBundlesOrAddons()
    }.build()
}

/**
 * The games of [entries] that match, whichever API knows about each condition: the app checks the entries, then
 * [gamesMatching] asks IGDB which of the ids left match a `where` clause, and [beatenWithin] which have such a time to
 * beat. Null when one of them fails.
 */
internal suspend fun FilterQuery.matchingGameIds(
    entries: List<LibraryEntry>,
    gamesMatching: suspend (ids: List<Int>, clause: String) -> Set<Int>?,
    beatenWithin: suspend (ids: List<Int>, time: TimeToBeat) -> Set<Int>?,
): Set<Int>? {
    if (groups.isEmpty()) return entries.mapTo(mutableSetOf()) { it.gameId }
    return groups.flatMapTo(mutableSetOf()) { conditions ->
        val own = conditions.filterIsInstance<LibraryCondition>()
        var ids = entries.filter { entry -> own.all { it.matches(entry) } }.map { it.gameId }
        val clause = conditions.gamesClause(hideAddons = false)
        if (clause.isNotEmpty() && ids.isNotEmpty()) ids = (gamesMatching(ids, clause) ?: return null).toList()
        conditions.filterIsInstance<TimeToBeat>().forEach { time ->
            if (ids.isNotEmpty()) ids = (beatenWithin(ids, time) ?: return null).toList()
        }
        ids
    }
}

/** The query in force: the advanced one, or the basic filters as at most one group, in the order of the filter sheet. */
internal fun GameListFilterState.toQuery(): FilterQuery {
    advanced?.let { return it.complete() }
    val conditions = library.conditions() + gameConditions()
    return FilterQuery(if (conditions.isEmpty()) emptyList() else listOf(conditions))
}

private fun GameListFilterState.gameConditions(): List<FilterCondition> = listOfNotNull(
    GameNumbers(
        GameNumberField.USER_RATING,
        min = minUserRating.roundToInt().takeIf { minUserRating > 0f },
        max = maxUserRating.roundToInt().takeIf { maxUserRating < MaxRating },
    ).takeIf { it.isComplete },
    GameNumbers(
        GameNumberField.CRITICS_RATING,
        min = minCriticsRating.roundToInt().takeIf { minCriticsRating > 0f },
        max = maxCriticsRating.roundToInt().takeIf { maxCriticsRating < MaxRating },
    ).takeIf { it.isComplete },
    when (releaseStatus) {
        ReleaseStatusFilter.ALL -> null
        ReleaseStatusFilter.RELEASED -> GameReleased(true)
        ReleaseStatusFilter.UPCOMING -> GameReleased(false)
    },
    GameNumbers(
        GameNumberField.RELEASE_YEAR,
        min = minReleaseYear.takeIf { minReleaseYear > MinReleaseYear },
        max = maxReleaseYear.takeIf { maxReleaseYear < MaxReleaseYear },
    ).takeIf { it.isComplete },
    TimeToBeat(
        minHours = minHoursToBeat.takeIf { it > 0f },
        maxHours = maxHoursToBeat.takeIf { it < MaxHoursToBeat },
    ).takeIf(TimeToBeat::isComplete),
) + listOf(
    GameOptionField.PLATFORM to platformIds,
    GameOptionField.PLAYER_PERSPECTIVE to playerPerspectiveIds,
    GameOptionField.CATEGORY to categoryIds,
    GameOptionField.STATUS to statusIds,
    GameOptionField.GENRE to genreIds,
    GameOptionField.THEME to themeIds,
    GameOptionField.GAME_MODE to gameModeIds,
    GameOptionField.FRANCHISE to franchiseIds,
    GameOptionField.ENGINE to gameEngineIds,
    GameOptionField.KEYWORD to keywordIds,
    GameOptionField.COLLECTION to collectionIds,
).filter { (_, ids) -> ids.isNotEmpty() }.map { (field, ids) -> GameOptions(field, OptionOperator.ANY, ids) } +
    listOfNotNull(GameCompanies(companyIds, companyRoles).takeIf { companyIds.isNotEmpty() })

private fun LibraryFilterState.conditions(): List<FilterCondition> = listOfNotNull(
    completionStatus?.let { LibraryCompletion(setOf(it)) },
    owned?.let(::LibraryOwned),
    ownedOn?.let { LibraryOwnedOn(OptionOperator.ANY, setOf(it.name)) },
    LibraryNumbers(
        LibraryNumberField.RATING,
        min = minRating.toDouble().takeIf { minRating > 0f },
        // Left at the end of the slider it is no bound: it would drop the unrated entries.
        max = maxRating.toDouble().takeIf { maxRating < MaxEntryRating },
    ).takeIf { hasRatingFilter },
    LibraryNumbers(LibraryNumberField.PLAYED_TIME, minPlayedTime?.toDouble(), maxPlayedTime?.toDouble())
        .takeIf { it.isComplete },
    startDate?.let { LibraryDates(LibraryDateField.START_DATE, it) },
    endDate?.let { LibraryDates(LibraryDateField.END_DATE, it) },
    addedAt?.let { LibraryDates(LibraryDateField.ADDED_AT, it) },
    serviceUpdatedAt?.let { LibraryDates(LibraryDateField.SERVICE_UPDATED_AT, it) },
)

/** The same search, sort and backlog choice, without filters. */
private fun GameListFilterState.withoutFilters() =
    GameListFilterState(searchQuery = searchQuery, backlogOnly = backlogOnly).withSortOf(this)

/** These filters in the advanced view, where they are one group. */
internal fun GameListFilterState.toAdvanced(): GameListFilterState = withoutFilters().copy(advanced = toQuery())

/** These filters in the basic view, or null when it has no way to express them. */
internal fun GameListFilterState.toBasic(): GameListFilterState? {
    val groups = (advanced ?: return this).complete().groups
    val conditions = groups.firstOrNull().orEmpty()
    val basic = conditions.fold(withoutFilters()) { filter, condition -> filter.with(condition) }
    // Whatever the basic view cannot hold, such as an operator, a value off its sliders or a field used twice, is lost on the way back.
    return basic.takeIf { groups.size <= 1 && it.toQuery().groups.flatten().toSet() == conditions.toSet() }
}

/** Every filter cleared but the search and the sort, which have their own affordances; the view stays the same. */
internal fun GameListFilterState.cleared(): GameListFilterState =
    withoutFilters().copy(backlogOnly = false, advanced = advanced?.let { FilterQuery(emptyList()) })

/** Whether the two lead to the same list, as when switching view or adding a condition that has no value yet. */
internal fun GameListFilterState.sameListAs(other: GameListFilterState): Boolean =
    withoutFilters() == other.withoutFilters() && toQuery() == other.toQuery()

@Suppress("CyclomaticComplexMethod")
private fun GameListFilterState.with(condition: FilterCondition): GameListFilterState = when (condition) {
    is GameOptions -> with(condition.field, condition.ids)
    is GameNumbers -> with(condition)
    is GameReleased -> copy(releaseStatus = if (condition.released) ReleaseStatusFilter.RELEASED else ReleaseStatusFilter.UPCOMING)
    is GameCompanies -> copy(companyIds = condition.ids, companyRoles = condition.roles)
    is TimeToBeat -> copy(minHoursToBeat = condition.minHours ?: 0f, maxHoursToBeat = condition.maxHours ?: MaxHoursToBeat)
    is LibraryCompletion -> copy(library = library.copy(completionStatus = condition.statuses.firstOrNull()))
    is LibraryOwned -> copy(library = library.copy(owned = condition.owned))
    is LibraryOwnedOn -> copy(
        library = library.copy(ownedOn = ExternalService.entries.find { it.name == condition.services.firstOrNull() })
    )
    is LibraryNumbers -> copy(library = library.with(condition))
    is LibraryDates -> copy(library = library.with(condition))
    is GameNotSet, is LibraryNumberNotSet, is LibraryDateNotSet -> this
}

@Suppress("CyclomaticComplexMethod")
private fun GameListFilterState.with(field: GameOptionField, ids: Set<Int>) = when (field) {
    GameOptionField.PLATFORM -> copy(platformIds = ids)
    GameOptionField.PLAYER_PERSPECTIVE -> copy(playerPerspectiveIds = ids)
    GameOptionField.CATEGORY -> copy(categoryIds = ids)
    GameOptionField.STATUS -> copy(statusIds = ids)
    GameOptionField.GENRE -> copy(genreIds = ids)
    GameOptionField.THEME -> copy(themeIds = ids)
    GameOptionField.GAME_MODE -> copy(gameModeIds = ids)
    GameOptionField.FRANCHISE -> copy(franchiseIds = ids)
    GameOptionField.ENGINE -> copy(gameEngineIds = ids)
    GameOptionField.KEYWORD -> copy(keywordIds = ids)
    GameOptionField.COLLECTION -> copy(collectionIds = ids)
}

private fun GameListFilterState.with(numbers: GameNumbers) = when (numbers.field) {
    GameNumberField.USER_RATING ->
        copy(minUserRating = numbers.min?.toFloat() ?: 0f, maxUserRating = numbers.max?.toFloat() ?: MaxRating)
    GameNumberField.CRITICS_RATING ->
        copy(minCriticsRating = numbers.min?.toFloat() ?: 0f, maxCriticsRating = numbers.max?.toFloat() ?: MaxRating)
    GameNumberField.RELEASE_YEAR ->
        copy(minReleaseYear = numbers.min ?: MinReleaseYear, maxReleaseYear = numbers.max ?: MaxReleaseYear)
}

private fun LibraryFilterState.with(numbers: LibraryNumbers) = when (numbers.field) {
    LibraryNumberField.RATING ->
        copy(minRating = numbers.min?.toFloat() ?: 0f, maxRating = numbers.max?.toFloat() ?: MaxEntryRating)
    LibraryNumberField.PLAYED_TIME -> copy(minPlayedTime = numbers.min?.toInt(), maxPlayedTime = numbers.max?.toInt())
}

private fun LibraryFilterState.with(dates: LibraryDates) = when (dates.field) {
    LibraryDateField.START_DATE -> copy(startDate = dates.span)
    LibraryDateField.END_DATE -> copy(endDate = dates.span)
    LibraryDateField.ADDED_AT -> copy(addedAt = dates.span)
    LibraryDateField.SERVICE_UPDATED_AT -> copy(serviceUpdatedAt = dates.span)
}
