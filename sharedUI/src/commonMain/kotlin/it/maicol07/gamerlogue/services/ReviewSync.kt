package it.maicol07.gamerlogue.services

import it.maicol07.gamerlogue.data.LibraryEntry
import it.maicol07.gamerlogue.data.MAX_RATING
import it.maicol07.gamerlogue.data.ReviewAspect
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import org.jetbrains.compose.resources.getString
import org.koin.core.annotation.Single
import kotlin.math.roundToInt

/** A review as one side holds it: its [rating] (0–[MAX_RATING]) and Markdown [text], each null when there is none. */
@Serializable
data class ReviewValue(val rating: Int? = null, val text: String? = null) {
    val isEmpty: Boolean get() = rating == null && text.isNullOrBlank()
}

/**
 * A game's review at the last sync with a service: its service [uid], what Gamerlogue held ([local]) and what the
 * service held ([remote]). The two can differ in form (a service stores its own scale and markup), so each side's
 * changes are told against its own value. [remote] is null after a push, until a read shows how the service stored it.
 */
@Serializable
data class SyncedReview(val uid: String, val local: ReviewValue, val remote: ReviewValue?)

/**
 * One game whose review the sync would change: Gamerlogue's [local] review and the service's [remote] one. [winner]
 * is the side whose review is kept, or null for a conflict (both changed, or no earlier sync to tell) the user
 * settles. [detailed] marks a local review with sections, which a pull would replace with a plain one.
 */
data class ReviewSyncChange(
    val gameId: Int,
    val uid: String,
    val name: String,
    val local: ReviewValue,
    val remote: ReviewValue,
    val winner: SyncSide?,
    val detailed: Boolean = false,
    /** The game's IGDB cover, for the plan to show. */
    val coverImageId: String? = null,
)

/** The [changes] to make and the games whose reviews already [agreed], recorded as the new baseline. */
data class ReviewPlan(val changes: List<ReviewSyncChange>, val agreed: Map<Int, SyncedReview>)

/**
 * One review to write onto a service: the IGDB [gameId] and [name] of the game, its service [uid], the [rating]
 * already rounded to the service's step (null = none) and the Markdown [text] (null = none). For a service with no
 * rating, [recommended] says whether the Gamerlogue rating reaches the user's thumbs-up threshold (null: no rating).
 */
@Serializable
data class ReviewChange(
    val gameId: Int,
    val uid: String,
    val name: String,
    val rating: Int?,
    val text: String?,
    val recommended: Boolean? = null,
)

/** A Gamerlogue review as the sync compares it: whether it has sections ([detailed]) and its [value]. */
data class LocalReview(val value: ReviewValue, val detailed: Boolean = false)

/**
 * Whether [a] and [b] are the same review for a service that stores ratings in steps of [step] (null: no rating at
 * all, only the text counts): ratings equal once rounded to the step, texts equal but for line endings and blank lines.
 */
internal fun sameReview(a: ReviewValue, b: ReviewValue, step: Int?): Boolean =
    (step == null || a.rating?.let { roundToStep(it, step) } == b.rating?.let { roundToStep(it, step) }) &&
        normalizeText(a.text) == normalizeText(b.text)

/** [rating] (0–[MAX_RATING]) on a service whose ratings go in steps of [step]. */
internal fun roundToStep(rating: Int, step: Int): Int = ((rating.toDouble() / step).roundToInt() * step).coerceIn(
    0,
    MAX_RATING
)

internal fun normalizeText(text: String?): String? =
    text?.replace("\r\n", "\n")?.replace(Regex("\n{3,}"), "\n\n")?.trim()?.ifEmpty { null }

/**
 * Three-way plan of a review sync. [local] holds every library game's review (an empty one included), [remote] the
 * service refs by IGDB id, [base] the state of the last sync. Only games on both sides take part. A side that changed
 * since the last sync wins; both changed into different reviews, or no earlier sync and two different reviews, is a
 * conflict. A cleared review isn't propagated, like a removal. A service with no review write ([canWrite] false) is
 * only pulled from; [step] is its rating step (null: it has no rating, which then never takes part). A service that
 * [canAdd] reviews also gets the local reviews of games it doesn't list, with a blank uid, unless they were synced
 * before (then the review was cleared there).
 */
fun planReviewSync(
    local: Map<Int, LocalReview>,
    remote: Map<Int, ExternalGameRef>,
    base: Map<Int, SyncedReview>,
    step: Int?,
    canWrite: Boolean,
    canAdd: Boolean,
): ReviewPlan {
    val changes = mutableListOf<ReviewSyncChange>()
    val agreed = mutableMapOf<Int, SyncedReview>()
    val comparable = { value: ReviewValue -> if (step == null) value.copy(rating = null) else value }
    if (canWrite && canAdd) {
        for ((id, here) in local.filterKeys { it !in remote && it !in base }) {
            val l = comparable(here.value)
            if (!l.isEmpty) changes += ReviewSyncChange(id, "", "", l, ReviewValue(), SyncSide.LOCAL, here.detailed)
        }
    }
    for ((id, ref) in remote.filterKeys { it in local }) {
        val here = local.getValue(id)
        val l = comparable(here.value)
        val r = ReviewValue(ref.rating?.takeIf { step != null }, ref.review?.takeIf { it.isNotBlank() })
        when (val decision = reviewDecision(l, r, base[id], step, canWrite)) {
            ReviewDecision.Agree -> agreed[id] = SyncedReview(ref.uid, l, r)
            ReviewDecision.Keep -> Unit
            // A pull over sections would drop them: the user decides.
            is ReviewDecision.Change -> changes += ReviewSyncChange(
                id,
                ref.uid,
                ref.name,
                l,
                r,
                decision.winner.takeUnless { it == SyncSide.REMOTE && here.detailed },
                here.detailed,
            )
        }
    }
    return ReviewPlan(changes, agreed)
}

/**
 * The plan for a service that holds translations: its review never replaces the one written in Gamerlogue without
 * asking, since even a new rating there comes with the translated text.
 */
internal fun ReviewPlan.keepingOriginals() =
    copy(changes = changes.map { if (it.winner == SyncSide.REMOTE && it.local.text != null) it.copy(winner = null) else it })

/** What [planReviewSync] does with one game: record it as agreed, leave it, or change it ([Change.winner] null: a conflict). */
private sealed interface ReviewDecision {
    data object Agree : ReviewDecision
    data object Keep : ReviewDecision
    data class Change(val winner: SyncSide?) : ReviewDecision
}

/** The three-way decision for one game's local [l] and remote [r] review against the [synced] baseline. */
// One branch per case of the three-way merge; splitting them would only hide the table.
@Suppress("CyclomaticComplexMethod")
private fun reviewDecision(
    l: ReviewValue,
    r: ReviewValue,
    synced: SyncedReview?,
    step: Int?,
    canWrite: Boolean,
): ReviewDecision {
    val lChanged = synced == null || !sameReview(l, synced.local, step)
    // Unknown since a push: whatever the service shows now is how it stored that push.
    val rChanged = synced == null || (synced.remote != null && !sameReview(r, synced.remote, step))
    val unknown = synced?.remote == null
    return when {
        l.isEmpty && r.isEmpty -> ReviewDecision.Keep
        sameReview(l, r, step) -> if (lChanged || rChanged || unknown) ReviewDecision.Agree else ReviewDecision.Keep
        !lChanged && !rChanged -> if (unknown) ReviewDecision.Agree else ReviewDecision.Keep
        l.isEmpty -> if (rChanged) ReviewDecision.Change(SyncSide.REMOTE) else ReviewDecision.Keep
        r.isEmpty -> if (lChanged && canWrite) ReviewDecision.Change(SyncSide.LOCAL) else ReviewDecision.Keep
        lChanged && rChanged -> ReviewDecision.Change(null)
        lChanged -> if (canWrite) ReviewDecision.Change(SyncSide.LOCAL) else ReviewDecision.Keep
        else -> ReviewDecision.Change(SyncSide.REMOTE)
    }
}

/**
 * The review of [entry] as the sync compares and sends it: its overall rating and text, with the sections of a
 * detailed review appended under their titles.
 */
suspend fun localReview(entry: LibraryEntry): LocalReview {
    val sections = entry.reviewSections
    val text = (
        listOfNotNull(entry.review?.takeIf { it.isNotBlank() }) + sections.map { section ->
            val title = ReviewAspect.of(section.key)?.let { getString(it.label) } ?: section.key
            val rating = section.rating?.let { " (${it.roundToInt()}/$MAX_RATING)" }.orEmpty()
            "**$title**$rating\n\n${section.review}".trim()
        }
        ).joinToString("\n\n").ifBlank { null }
    return LocalReview(ReviewValue(entry.rating?.toDouble()?.roundToInt(), text), detailed = sections.isNotEmpty())
}

/** The persisted review baseline of each service (see [SyncedReview]), by IGDB id. */
@Single
class ReviewSyncState(storage: SyncStorage) {
    private val store = storage.dataStore(
        name = "review-sync",
        serializer = MapSerializer(
            ExternalService.serializer(),
            MapSerializer(Int.serializer(), SyncedReview.serializer()),
        ),
        default = emptyMap(),
    )

    @Suppress("RedundantSuspendModifier") // False positive: detekt has no serialization plugin, `data` resolves wrong.
    suspend fun base(service: ExternalService): Map<Int, SyncedReview> = store.data.first()[service].orEmpty()

    /** Merge [reviews] into the baseline of [service]. */
    suspend fun record(service: ExternalService, reviews: Map<Int, SyncedReview>) {
        if (reviews.isEmpty()) return
        store.updateData { it + (service to it[service].orEmpty() + reviews) }
    }

    suspend fun forget(service: ExternalService) {
        store.updateData { it - service }
    }
}
