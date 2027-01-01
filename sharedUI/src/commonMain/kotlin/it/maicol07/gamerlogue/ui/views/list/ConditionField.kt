package it.maicol07.gamerlogue.ui.views.list

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import at.released.igdbclient.model.GameMode
import at.released.igdbclient.model.Genre
import at.released.igdbclient.model.PlayerPerspective
import at.released.igdbclient.model.Theme
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.game__collections_title
import gamerlogue.sharedui.generated.resources.game__game_modes_title
import gamerlogue.sharedui.generated.resources.game__genres_title
import gamerlogue.sharedui.generated.resources.game__themes_title
import gamerlogue.sharedui.generated.resources.gamelist__all_of
import gamerlogue.sharedui.generated.resources.gamelist__any_of
import gamerlogue.sharedui.generated.resources.gamelist__choose_value
import gamerlogue.sharedui.generated.resources.gamelist__critics_rating
import gamerlogue.sharedui.generated.resources.gamelist__filter_categories
import gamerlogue.sharedui.generated.resources.gamelist__filter_companies
import gamerlogue.sharedui.generated.resources.gamelist__filter_engines
import gamerlogue.sharedui.generated.resources.gamelist__filter_franchises
import gamerlogue.sharedui.generated.resources.gamelist__filter_keywords
import gamerlogue.sharedui.generated.resources.gamelist__filter_platforms
import gamerlogue.sharedui.generated.resources.gamelist__filter_player_perspectives
import gamerlogue.sharedui.generated.resources.gamelist__filter_status
import gamerlogue.sharedui.generated.resources.gamelist__filter_time_to_beat
import gamerlogue.sharedui.generated.resources.gamelist__hours_range
import gamerlogue.sharedui.generated.resources.gamelist__hours_range_open
import gamerlogue.sharedui.generated.resources.gamelist__hours_range_up_to
import gamerlogue.sharedui.generated.resources.gamelist__library_sort_created
import gamerlogue.sharedui.generated.resources.gamelist__library_sort_service_updated
import gamerlogue.sharedui.generated.resources.gamelist__my_rating
import gamerlogue.sharedui.generated.resources.gamelist__none_of
import gamerlogue.sharedui.generated.resources.gamelist__not_set
import gamerlogue.sharedui.generated.resources.gamelist__release_status
import gamerlogue.sharedui.generated.resources.gamelist__release_year
import gamerlogue.sharedui.generated.resources.gamelist__search_collections
import gamerlogue.sharedui.generated.resources.gamelist__search_engines
import gamerlogue.sharedui.generated.resources.gamelist__search_franchises
import gamerlogue.sharedui.generated.resources.gamelist__search_keywords
import gamerlogue.sharedui.generated.resources.gamelist__user_rating
import gamerlogue.sharedui.generated.resources.library__completion_status
import gamerlogue.sharedui.generated.resources.library__end_date
import gamerlogue.sharedui.generated.resources.library__owned
import gamerlogue.sharedui.generated.resources.library__owned_on
import gamerlogue.sharedui.generated.resources.library__played_time
import gamerlogue.sharedui.generated.resources.library__start_date
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.CalendarMonthW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.CategoryW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.CheckCircleW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.CodeW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.DateRangeW500Rounded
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
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.StarW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.StorefrontW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.StyleW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.WandStarsW500Rounded
import it.maicol07.gamerlogue.extensions.igdb.icon
import it.maicol07.gamerlogue.extensions.igdb.localizedName
import it.maicol07.gamerlogue.ui.components.currentRatingScale
import it.maicol07.gamerlogue.ui.components.game.rememberPlatforms
import it.maicol07.gamerlogue.ui.components.labelRes
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * What the advanced view can filter by. [blank] is the condition it starts with, [notSet] the one matching the games
 * without a value, where that makes sense; [inLibrary] are the fields of the user's entry.
 */
internal enum class ConditionField(
    val label: StringResource,
    val icon: ImageVector,
    val blank: FilterCondition,
    val notSet: FilterCondition? = null,
    val inLibrary: Boolean = false,
) {
    COMPLETION(
        Res.string.library__completion_status,
        Icons.CheckCircleW500Rounded,
        LibraryCompletion(emptySet()),
        inLibrary = true
    ),
    OWNED(Res.string.library__owned, Icons.Inventory2W500Rounded, LibraryOwned(true), inLibrary = true),
    OWNED_ON(
        Res.string.library__owned_on,
        Icons.StorefrontW500Rounded,
        LibraryOwnedOn(OptionOperator.ANY, emptySet()),
        inLibrary = true
    ),
    MY_RATING(Res.string.gamelist__my_rating, Icons.StarW500Rounded, LibraryNumberField.RATING),
    PLAYED_TIME(Res.string.library__played_time, Icons.HourglassW500Rounded, LibraryNumberField.PLAYED_TIME),
    START_DATE(Res.string.library__start_date, Icons.CalendarMonthW500Rounded, LibraryDateField.START_DATE),
    END_DATE(Res.string.library__end_date, Icons.DateRangeW500Rounded, LibraryDateField.END_DATE),
    ADDED_AT(Res.string.gamelist__library_sort_created, Icons.CalendarMonthW500Rounded, LibraryDateField.ADDED_AT),
    SERVICE_UPDATED_AT(
        Res.string.gamelist__library_sort_service_updated,
        Icons.DateRangeW500Rounded,
        LibraryDateField.SERVICE_UPDATED_AT
    ),
    GENRE(Res.string.game__genres_title, Icons.CategoryW500Rounded, GameOptionField.GENRE),
    PLATFORM(Res.string.gamelist__filter_platforms, Icons.DevicesW500Rounded, GameOptionField.PLATFORM),
    USER_RATING(Res.string.gamelist__user_rating, Icons.StarW500Rounded, GameNumberField.USER_RATING),
    CRITICS_RATING(Res.string.gamelist__critics_rating, Icons.WandStarsW500Rounded, GameNumberField.CRITICS_RATING),
    RELEASE_YEAR(Res.string.gamelist__release_year, Icons.HistoryW500Rounded, GameNumberField.RELEASE_YEAR),
    RELEASE_STATUS(Res.string.gamelist__release_status, Icons.CalendarMonthW500Rounded, GameReleased(true)),
    TIME_TO_BEAT(Res.string.gamelist__filter_time_to_beat, Icons.HourglassW500Rounded, TimeToBeat(null, null)),
    THEME(Res.string.game__themes_title, Icons.PaletteW500Rounded, GameOptionField.THEME),
    GAME_MODE(Res.string.game__game_modes_title, Icons.JoystickW500Rounded, GameOptionField.GAME_MODE),
    PLAYER_PERSPECTIVE(
        Res.string.gamelist__filter_player_perspectives,
        Icons.ExploreW500Rounded,
        GameOptionField.PLAYER_PERSPECTIVE
    ),
    CATEGORY(Res.string.gamelist__filter_categories, Icons.LayersW500Rounded, GameOptionField.CATEGORY),
    STATUS(Res.string.gamelist__filter_status, Icons.InfoW500Rounded, GameOptionField.STATUS),
    COMPANY(Res.string.gamelist__filter_companies, Icons.DomainW500Rounded, GameCompanies(emptySet(), emptyMap())),
    FRANCHISE(Res.string.gamelist__filter_franchises, Icons.NewsstandW500Rounded, GameOptionField.FRANCHISE),
    COLLECTION(Res.string.game__collections_title, Icons.Inventory2W500Rounded, GameOptionField.COLLECTION),
    ENGINE(Res.string.gamelist__filter_engines, Icons.CodeW500Rounded, GameOptionField.ENGINE),
    KEYWORD(Res.string.gamelist__filter_keywords, Icons.StyleW500Rounded, GameOptionField.KEYWORD),
    ;

    constructor(label: StringResource, icon: ImageVector, field: GameOptionField) :
        this(label, icon, GameOptions(field, OptionOperator.ANY, emptySet()))

    constructor(label: StringResource, icon: ImageVector, field: GameNumberField) :
        this(label, icon, GameNumbers(field, null, null), GameNotSet(field))

    constructor(label: StringResource, icon: ImageVector, field: LibraryNumberField) :
        this(label, icon, LibraryNumbers(field, null, null), LibraryNumberNotSet(field), inLibrary = true)

    constructor(label: StringResource, icon: ImageVector, field: LibraryDateField) :
        this(label, icon, LibraryDates(field, DateSpan(null, null)), LibraryDateNotSet(field), inLibrary = true)
}

/** The fields a list of [scope] can be filtered by; the calendar only holds upcoming games, and ignores the time to beat. */
internal fun conditionFields(scope: FilterSheetScope): List<ConditionField> = when (scope) {
    FilterSheetScope.LIBRARY -> ConditionField.entries
    FilterSheetScope.GAMES -> ConditionField.entries.filterNot { it.inLibrary }
    FilterSheetScope.CALENDAR -> ConditionField.entries.filterNot {
        it.inLibrary || it == ConditionField.RELEASE_STATUS || it == ConditionField.TIME_TO_BEAT
    }
}

internal val FilterCondition.conditionField: ConditionField
    get() = ConditionField.entries.first { it.blank.key == key }

/** What tells the conditions on a field from the others. */
private val FilterCondition.key: Any
    get() = when (this) {
        is GameOptions -> field
        is GameNumbers -> field
        is GameNotSet -> field
        is LibraryNumbers -> field
        is LibraryNumberNotSet -> field
        is LibraryDates -> field
        is LibraryDateNotSet -> field
        is GameReleased, is GameCompanies, is TimeToBeat, is LibraryCompletion, is LibraryOwned, is LibraryOwnedOn -> this::class
    }

/** The section whose options are looked up on IGDB, or null for the fields with a [fixed list][fixedOptions]. */
internal val GameOptionField.searchTarget: FilterSearchTarget?
    get() = when (this) {
        GameOptionField.FRANCHISE -> FilterSearchTarget.FRANCHISE
        GameOptionField.ENGINE -> FilterSearchTarget.ENGINE
        GameOptionField.KEYWORD -> FilterSearchTarget.KEYWORD
        GameOptionField.COLLECTION -> FilterSearchTarget.COLLECTION
        else -> null
    }

internal val FilterSearchTarget.placeholder: StringResource?
    get() = when (this) {
        FilterSearchTarget.FRANCHISE -> Res.string.gamelist__search_franchises
        FilterSearchTarget.ENGINE -> Res.string.gamelist__search_engines
        FilterSearchTarget.KEYWORD -> Res.string.gamelist__search_keywords
        FilterSearchTarget.COLLECTION -> Res.string.gamelist__search_collections
        FilterSearchTarget.COMPANY -> null
    }

internal data class FixedOption(val id: Int, val name: String, val icon: ImageVector? = null)

/** The options of a field that are not looked up, as the basic view offers them; empty for the others. */
@Composable
internal fun GameOptionField.fixedOptions(): List<FixedOption> = when (this) {
    GameOptionField.PLATFORM -> PopularPlatforms.map { FixedOption(it.id, it.name, it.icon) }
    GameOptionField.PLAYER_PERSPECTIVE ->
        PlayerPerspectiveIds.map { id -> PlayerPerspective(id.toLong()).let { FixedOption(id, it.localizedName, it.icon) } }
    GameOptionField.CATEGORY -> FilterCategories.map { FixedOption(it.ordinal, it.localizedName) }
    GameOptionField.STATUS -> FilterStatuses.map { FixedOption(it.ordinal, it.localizedName) }
    GameOptionField.GENRE -> GenreIds.map { id -> Genre(id.toLong()).let { FixedOption(id, it.localizedName, it.icon) } }
    GameOptionField.THEME -> ThemeIds.map { id -> Theme(id.toLong()).let { FixedOption(id, it.localizedName, it.icon) } }
    GameOptionField.GAME_MODE -> GameModeIds.map { id -> GameMode(id.toLong()).let { FixedOption(id, it.localizedName, it.icon) } }
    GameOptionField.FRANCHISE, GameOptionField.ENGINE, GameOptionField.KEYWORD, GameOptionField.COLLECTION -> emptyList()
}

/**
 * The names of [ids]. A list can be opened on an option that is not among the ones offered: [preset] names it, or for a
 * platform the whole catalog does.
 */
@Composable
internal fun GameOptionField.names(
    ids: Set<Int>,
    knownOptions: Map<FilterSearchTarget, Map<Int, NamedSearchResult>>,
    preset: GameListPreset?,
): Map<Int, String> {
    val target = searchTarget
    val names = if (target != null) {
        knownOptions[target].orEmpty().mapValues { it.value.name }
    } else {
        fixedOptions().associate { it.id to it.name } +
            listOfNotNull(preset?.takeIf { it.type.name == name }).associate { it.id to it.name }
    }
    val unknown = if (this == GameOptionField.PLATFORM) ids.filterNot(names::containsKey) else emptyList()
    val platforms = rememberPlatforms(unknown).associate { it.id.toInt() to it.name }
    return ids.associateWith { names[it] ?: platforms[it] ?: it.toString() }
}

/** What the condition asks of its field, in a few words. */
@Composable
internal fun FilterCondition.summary(
    knownOptions: Map<FilterSearchTarget, Map<Int, NamedSearchResult>>,
    preset: GameListPreset?,
): String = if (!isComplete) {
    stringResource(Res.string.gamelist__choose_value)
} else {
    when (this) {
        is GameOptions -> operator.summary(field.names(ids, knownOptions, preset).values)
        is GameCompanies -> OptionOperator.ANY.summary(
            ids.map { knownOptions[FilterSearchTarget.COMPANY]?.get(it)?.name ?: it.toString() }
        )
        is GameNumbers -> spanText(min, max) { it.toString() }
        is GameReleased -> stringResource((if (released) ReleaseStatusFilter.RELEASED else ReleaseStatusFilter.UPCOMING).label)
        is TimeToBeat -> hoursText(minHours?.toInt(), maxHours?.toInt())
        is LibraryNumbers -> when (field) {
            LibraryNumberField.RATING -> currentRatingScale().let { scale -> spanText(min, max) { scale.format(it) } }
            LibraryNumberField.PLAYED_TIME -> hoursText(min?.toInt(), max?.toInt())
        }
        is LibraryDates -> span.label()
        is LibraryCompletion -> OptionOperator.ANY.summary(statuses.map { stringResource(it?.displayName ?: Res.string.gamelist__not_set) })
        is LibraryOwned -> stringResource(owned.ownedLabel)
        is LibraryOwnedOn -> operator.summary(StoreServices.filter { it.name in services }.map { stringResource(it.labelRes()) })
        is GameNotSet, is LibraryNumberNotSet, is LibraryDateNotSet -> stringResource(Res.string.gamelist__not_set)
    }
}

@Composable
private fun OptionOperator.summary(names: Collection<String>): String {
    val list = names.joinToString()
    return when (this) {
        OptionOperator.ANY -> if (names.size == 1) list else stringResource(Res.string.gamelist__any_of, list)
        OptionOperator.ALL -> if (names.size == 1) list else stringResource(Res.string.gamelist__all_of, list)
        OptionOperator.NONE -> stringResource(Res.string.gamelist__none_of, list)
    }
}

private fun <T> spanText(min: T?, max: T?, format: (T) -> String): String = when {
    min != null && max != null -> "${format(min)} – ${format(max)}"
    min != null -> "≥ ${format(min)}"
    max != null -> "≤ ${format(max)}"
    else -> ""
}

@Composable
private fun hoursText(min: Int?, max: Int?): String = when {
    min != null && max != null -> stringResource(Res.string.gamelist__hours_range, min, max)
    min != null -> stringResource(Res.string.gamelist__hours_range_open, min)
    else -> stringResource(Res.string.gamelist__hours_range_up_to, max ?: 0)
}
