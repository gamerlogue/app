package it.maicol07.gamerlogue.services

import at.released.igdbclient.model.Game
import com.github.michaelbull.result.get
import it.maicol07.gamerlogue.core.ExceptionReporter
import it.maicol07.gamerlogue.core.LibraryChange
import it.maicol07.gamerlogue.core.LibraryChanges
import it.maicol07.gamerlogue.core.safeRequest
import it.maicol07.gamerlogue.data.GameLibraryStatus
import it.maicol07.gamerlogue.data.IgdbLookup
import it.maicol07.gamerlogue.data.LibraryEntry
import it.maicol07.gamerlogue.data.ProfileApi
import it.maicol07.gamerlogue.extensions.allPages
import it.maicol07.gamerlogue.extensions.currentUserEntriesForGames
import it.maicol07.gamerlogue.extensions.detachedCopy
import it.maicol07.gamerlogue.extensions.igdb.baseGameId
import it.maicol07.gamerlogue.extensions.igdb.isReleased
import it.maicol07.gamerlogue.extensions.quickDraft
import it.maicol07.gamerlogue.extensions.recreated
import it.maicol07.gamerlogue.ui.views.library.components.AddToLibrarySheetViewModel.Companion.UNRATED_STATUSES
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.koin.core.annotation.Single
import kotlin.uuid.Uuid

/** What to do to the library entries of the games selected in a list. */
sealed interface BulkEdit {
    /** Adds the games not in the library yet. */
    data class SetStatus(val status: GameLibraryStatus) : BulkEdit

    /** Only games already in the library. */
    data class SetOwned(val owned: Boolean) : BulkEdit

    /** Only games already in the library, each on those of [platformIds] it runs on. */
    data class AddPlatforms(val platformIds: Set<Int>) : BulkEdit

    data object Remove : BulkEdit
}

/** One game's entry [before] (null: not in the library) and [after] the edit (null: removed). Never both null. */
data class BulkChange(val before: LibraryEntry?, val after: LibraryEntry?) {
    val gameId: Int get() = checkNotNull(before ?: after).gameId
    val losesReview: Boolean get() = before?.hasReview == true && after?.hasReview != true
}

/** The entries an edit changes, out of the [selected] games. */
class BulkPlan(val edit: BulkEdit, val changes: List<BulkChange>, val selected: Int) {
    val losesReviews: Boolean get() = changes.any { it.losesReview }
}

/** How a [BulkPlan] went: the changes [done], and the games left as they were. */
class BulkReport(val edit: BulkEdit, val done: List<BulkChange>, val unchanged: Int) {
    /** Like for a single game, a deleted review can't be brought back whole: its likes and comments are gone. */
    val canUndo: Boolean get() = done.isNotEmpty() && done.none { it.after == null && it.losesReview }
}

/** Edits the library entries of several games at once, and takes the edit back. */
@Single
class LibraryBulkEditor(
    private val lookup: IgdbLookup,
    private val profileApi: ProfileApi,
    private val exceptionReporter: ExceptionReporter,
    private val libraryChanges: LibraryChanges,
) {
    /**
     * Works out what [edit] changes for [gameIds], reading their entries again: the ones on screen may be stale or
     * another user's. Null when they can't be read, since writing blindly would duplicate entries.
     */
    suspend fun plan(edit: BulkEdit, gameIds: List<Int>): BulkPlan? = exceptionReporter.safeRequest {
        val games = lookup.games(gameIds).values
        val entries = (gameIds + games.map { it.baseGameId }).distinct().chunked(ENTRIES_CHUNK)
            .flatMap { LibraryEntry.currentUserEntriesForGames(it).allPages() }
            .associateBy { it.gameId }
        // Editions share their base game's entry: one change for all of them.
        val changes = if (edit == BulkEdit.Remove) {
            // Without IGDB: an entry is removable even when its game is gone from there.
            val baseIds = games.associate { it.id.toInt() to it.baseGameId }
            gameIds.mapNotNull { entries[it] ?: entries[baseIds[it]] }.distinctBy { it.gameId }.map { BulkChange(it, null) }
        } else {
            games.distinctBy { it.baseGameId }.mapNotNull { game ->
                val existing = entries[game.baseGameId] ?: entries[game.id.toInt()]
                edit.draft(game, existing)?.let { BulkChange(existing, it) }
            }
        }
        BulkPlan(edit, changes, gameIds.size)
    }.get()

    suspend fun apply(plan: BulkPlan): BulkReport {
        val done = saveEach(plan.changes) { change, batch ->
            when {
                change.after == null -> change.before?.destroy()
                // A single game is an ordinary edit, with an activity of its own.
                plan.changes.size == 1 -> change.after.save()
                else -> profileApi.saveImported(change.after, batch)
            }
        }
        val toBacklog = plan.edit == BulkEdit.SetStatus(GameLibraryStatus.BACKLOG)
        if (done.isNotEmpty()) {
            libraryChanges.notifyChanged(LibraryChange.BulkEdited(done.associate { it.gameId to it.after?.status }, toBacklog))
        }
        return BulkReport(plan.edit, done, unchanged = plan.selected - done.size)
    }

    /** Takes back every change of [report]; a failed one is reported and stays. */
    suspend fun undo(report: BulkReport) {
        val undone = saveEach(report.done) { (before, after), batch ->
            when {
                before == null -> after?.destroy()
                after == null -> profileApi.saveImported(before.recreated(), batch)
                else -> {
                    val restored = after.detachedCopy(::LibraryEntry)
                    if (EntryUndo.of(before, after)?.restore(restored) == true) profileApi.saveImported(restored, batch)
                }
            }
        }
        if (undone.isNotEmpty()) {
            libraryChanges.notifyChanged(LibraryChange.Unpushed(undone.associate { it.gameId to it.before?.status }))
        }
    }

    /**
     * Runs [save] on each change, a few at a time, and returns the ones that went through. They share a batch id, for
     * the followers' feed to show one activity instead of one per game.
     */
    private suspend fun saveEach(
        changes: List<BulkChange>,
        save: suspend (change: BulkChange, batch: String) -> Unit,
    ): List<BulkChange> = coroutineScope {
        val batch = Uuid.random().toString()
        val inFlight = Semaphore(MAX_CONCURRENT_SAVES)
        changes
            .map { change ->
                async { change.takeIf { inFlight.withPermit { exceptionReporter.safeRequest { save(change, batch) }.isOk } } }
            }
            .awaitAll()
            .filterNotNull()
    }

    private companion object {
        /** Ids per request: they travel in the URL. */
        const val ENTRIES_CHUNK = 50
        const val MAX_CONCURRENT_SAVES = 4
    }
}

/** The entry of [game] as this edit leaves it, on a copy of [existing]; null when it doesn't apply or changes nothing. */
internal fun BulkEdit.draft(game: Game, existing: LibraryEntry?): LibraryEntry? = when (this) {
    is BulkEdit.SetStatus -> statusDraft(game, existing, status)
    // Like in the entry editor, an unreleased game can't become owned.
    is BulkEdit.SetOwned ->
        existing
            ?.takeIf { it.owned != owned && (!owned || game.isReleased()) }
            ?.detachedCopy(::LibraryEntry)
            ?.also { it.changeOwned(owned) }
    is BulkEdit.AddPlatforms -> existing?.let { entry ->
        val added = game.platforms.map { it.id.toInt() }.filter { it in platformIds && it !in entry.platformsIds }
        if (added.isEmpty()) null else entry.detachedCopy(::LibraryEntry).apply { platformsIds = entry.platformsIds + added }
    }
    BulkEdit.Remove -> null
}

/** Clears what the entry editor clears for [status]: play data for an unplayed game, the review for an unfinished one. */
private fun statusDraft(game: Game, existing: LibraryEntry?, status: GameLibraryStatus): LibraryEntry? {
    val allowed = status == GameLibraryStatus.BACKLOG || game.isReleased()
    if (!allowed || existing?.status == status) return null
    val draft = LibraryEntry.quickDraft(game, status, existing?.detachedCopy(::LibraryEntry))
    if (status == GameLibraryStatus.OWNED) draft.owned = true
    if (existing == null) return draft
    if (status.isUnplayed) {
        draft.startDate = null
        draft.playedTime = null
    }
    if (status in UNRATED_STATUSES) {
        draft.endDate = null
        draft.rating = null
        draft.ratingDetails = null
        draft.review = ""
        draft.reviewSpoiler = false
    }
    return draft
}

/** Like in the entry editor: not owned means on no platform, and newly owned with one platform means on that one. */
private fun LibraryEntry.changeOwned(value: Boolean) {
    owned = value
    when {
        !value -> ownedPlatformsIds = emptyList()
        ownedPlatformsIds.isEmpty() -> platformsIds.singleOrNull()?.let { ownedPlatformsIds = listOf(it) }
    }
}
