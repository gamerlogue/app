package it.maicol07.gamerlogue.ui.views.list

import it.maicol07.gamerlogue.data.LibraryEntry
import it.maicol07.gamerlogue.data.LibraryEntrySchema.CompletionStatus
import it.maicol07.gamerlogue.data.MAX_RATING
import it.maicol07.gamerlogue.services.ExternalService
import it.maicol07.spraypaintkt.Scope
import kotlinx.datetime.LocalDate
import it.maicol07.spraypaintkt.SortDirection as ApiSortDirection

/** Upper bound of a library entry's rating. */
const val MaxEntryRating = MAX_RATING.toFloat()

/**
 * What the library is sorted by: an entry attribute, which the backend sorts by under its snake_case [attribute] name,
 * or the [gameField] of its game, which only IGDB knows: the app sorts by it, over the backend's order.
 */
enum class LibrarySortField(val attribute: String, val gameField: SortField? = null) {
    UPDATED_AT("updated_at"),

    /** The imported collection date, falling back to `created_at` where no service reported one (see CONTRACTS.md). */
    ADDED_AT("added_at"),

    /** The last change on the external service; entries with none come last, whichever direction. */
    SERVICE_UPDATED_AT("service_updated_at"),
    RATING("rating"),
    PLAYED_TIME("played_time"),
    START_DATE("start_date"),
    END_DATE("end_date"),
    GAME_NAME("updated_at", SortField.NAME),
    GAME_RELEASE_DATE("updated_at", SortField.RELEASE_DATE),
    GAME_USER_RATING("updated_at", SortField.USER_RATING),
    GAME_CRITICS_RATING("updated_at", SortField.CRITICS_RATING),
}

/** A span of calendar days; a null side is open. */
data class DateSpan(val from: LocalDate?, val to: LocalDate?)

/**
 * The library entry filters and sort of the library scope. Only the sort goes to the backend: the app checks the filters
 * on the entries, so they combine with the IGDB ones (see [FilterQuery]). Null means "any".
 */
data class LibraryFilterState(
    val sortField: LibrarySortField = LibrarySortField.UPDATED_AT,
    val sortDirection: SortDirection = SortDirection.DESC,
    val completionStatus: CompletionStatus? = null,
    val owned: Boolean? = null,
    val ownedOn: ExternalService? = null,
    val minRating: Float = 0f,
    val maxRating: Float = MaxEntryRating,
    val minPlayedTime: Int? = null,
    val maxPlayedTime: Int? = null,
    val startDate: DateSpan? = null,
    val endDate: DateSpan? = null,
    val addedAt: DateSpan? = null,
    val serviceUpdatedAt: DateSpan? = null,
)

/** True when the rating span is narrower than the full 0..[MaxEntryRating] slider. */
val LibraryFilterState.hasRatingFilter: Boolean
    get() = minRating > 0f || maxRating < MaxEntryRating

/** The sort of [filter] as the backend's `sort` parameter. */
fun Scope<LibraryEntry>.applySort(filter: LibraryFilterState): Scope<LibraryEntry> = apply {
    order(
        filter.sortField.attribute,
        if (filter.sortDirection == SortDirection.DESC) ApiSortDirection.DESC else ApiSortDirection.ASC
    )
}
