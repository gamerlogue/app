package it.maicol07.gamerlogue.ui.views.list

import it.maicol07.gamerlogue.data.LibraryEntry
import it.maicol07.gamerlogue.data.LibraryEntrySchema.CompletionStatus
import it.maicol07.gamerlogue.data.MAX_RATING
import it.maicol07.gamerlogue.data.MINUTES_PER_HOUR
import it.maicol07.gamerlogue.services.ExternalService
import it.maicol07.spraypaintkt.Scope
import kotlinx.datetime.LocalDate
import it.maicol07.spraypaintkt.SortDirection as ApiSortDirection

/** Upper bound of a library entry's rating. */
const val MaxEntryRating = MAX_RATING.toFloat()

/** A library entry attribute the backend sorts by, under its snake_case [attribute] name. */
enum class LibrarySortField(val attribute: String) {
    UPDATED_AT("updated_at"),

    /** The imported collection date, falling back to `created_at` where no service reported one (see CONTRACTS.md). */
    ADDED_AT("added_at"),

    /** The last change on the external service; entries with none come last, whichever direction. */
    SERVICE_UPDATED_AT("service_updated_at"),
    RATING("rating"),
    PLAYED_TIME("played_time"),
    START_DATE("start_date"),
    END_DATE("end_date"),
}

/** A span of calendar days; a null side is open. */
data class DateSpan(val from: LocalDate?, val to: LocalDate?)

/**
 * The library entry filters and sort of the library scope, sent to the backend; the IGDB filters of
 * [GameListFilterState] still apply on top of the games it returns. Null means "any".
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

/** [filter] as the backend's `filter[…]` and `sort` parameters. */
fun Scope<LibraryEntry>.applyFilter(filter: LibraryFilterState): Scope<LibraryEntry> = apply {
    order(
        filter.sortField.attribute,
        if (filter.sortDirection == SortDirection.DESC) ApiSortDirection.DESC else ApiSortDirection.ASC
    )
    filter.completionStatus?.let { where("completion_status", it.name) }
    filter.owned?.let { where("owned", it) }
    filter.ownedOn?.let { where("owned_on", it.name) }
    if (filter.minRating > 0f) range("rating", "gte", filter.minRating.toInt())
    if (filter.maxRating < MaxEntryRating) range("rating", "lte", filter.maxRating.toInt())
    // The bounds are hours; `played_time` is in minutes.
    filter.minPlayedTime?.let { range("played_time", "gte", it * MINUTES_PER_HOUR) }
    filter.maxPlayedTime?.let { range("played_time", "lte", it * MINUTES_PER_HOUR) }
    filter.startDate?.let { dateSpan("start_date", it) }
    filter.endDate?.let { dateSpan("end_date", it) }
    filter.addedAt?.let { dateSpan("added_at", it) }
    filter.serviceUpdatedAt?.let { dateSpan("service_updated_at", it) }
}

/** `filter[attribute][operator]`: spraypaintkt's `where` only builds the operator-less form. */
private fun Scope<LibraryEntry>.range(attribute: String, operator: String, value: Any) {
    extraParam("filter[$attribute][$operator]", value.toString())
}

/** Dates go as `yyyy-MM-dd`: the backend compares them by day. */
private fun Scope<LibraryEntry>.dateSpan(attribute: String, span: DateSpan) {
    span.from?.let { range(attribute, "gte", it) }
    span.to?.let { range(attribute, "lte", it) }
}
