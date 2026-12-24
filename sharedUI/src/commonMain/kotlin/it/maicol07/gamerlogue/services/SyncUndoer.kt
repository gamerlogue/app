package it.maicol07.gamerlogue.services

import co.touchlab.kermit.Logger
import it.maicol07.gamerlogue.core.ExceptionReporter
import it.maicol07.gamerlogue.core.LibraryChange
import it.maicol07.gamerlogue.core.LibraryChanges
import it.maicol07.gamerlogue.core.safeRequest
import it.maicol07.gamerlogue.data.LibraryEntry
import it.maicol07.gamerlogue.data.ProfileApi
import it.maicol07.gamerlogue.extensions.igdb.baseGameId
import it.maicol07.gamerlogue.ui.components.SyncPhase
import it.maicol07.gamerlogue.ui.components.WebSession
import it.maicol07.gamerlogue.ui.components.writeBatches
import it.maicol07.gamerlogue.ui.views.library.GameLibraryStatus
import kotlinx.coroutines.TimeoutCancellationException
import org.koin.core.annotation.Single
import kotlin.uuid.Uuid

/** How undoing one change ended: [CHANGED] ones were edited since the sync, so they're left alone for good. */
enum class UndoResult { DONE, CHANGED, FAILED }

/** How many games an undo left as they were: [changed] since the sync, or [failed] and still there to undo again. */
data class UndoReport(val changed: Int, val failed: Int)

/**
 * Takes back what a recorded run did, on both sides: the library entries it created or changed, and what it wrote to
 * the service. Each change is undone only while it is still as the run left it.
 *
 * The baselines stay as the run left them, so an undone change counts as made by the user after it: the next sync
 * carries it to the other side instead of redoing the run, and a game taken off one side isn't added back.
 */
// Undoing touches everything a sync writes.
@Suppress("LongParameterList")
@Single
class SyncUndoer(
    private val connectors: Map<ExternalService, ServiceConnector>,
    private val coordinator: SyncCoordinator,
    private val runner: SyncRunner,
    private val librarySync: LibrarySync,
    private val trackerSync: TrackerSync,
    private val reviewState: ReviewSyncState,
    private val matcher: GameMatcher,
    private val history: SyncHistory,
    private val profileApi: ProfileApi,
    private val exceptionReporter: ExceptionReporter,
    private val libraryChanges: LibraryChanges,
) {
    /** Undoes [run], or only its [gameId]; null when the user cancelled it ([SyncCoordinator.cancelManual]). */
    suspend fun undo(run: SyncRun, gameId: Int?): UndoReport? = coordinator.exclusively(run.service) {
        // Read again: another undo may have ended while this one waited.
        val undo = history.undoOf(run.id)
        val entries = undo.entries.filter { gameId == null || it.gameId == gameId }
        val sent = undo.sent.filter { gameId == null || it.gameId == gameId }
        val here = if (entries.isEmpty()) emptyMap() else undoEntries(run, entries)
        history.settleUndo(run.id, entries = here)
        val there = if (sent.isEmpty()) emptyMap() else undoSent(run, sent)
        history.settleUndo(run.id, sent = there)
        val left = { result: UndoResult -> (here.filterValues { it == result }.keys + there.filterValues { it == result }.keys).size }
        UndoReport(left(UndoResult.CHANGED), left(UndoResult.FAILED))
    }

    private suspend fun undoEntries(run: SyncRun, undos: List<EntryUndo>): Map<Int, UndoResult> {
        val entries = try {
            librarySync.allEntries().associateBy { it.gameId }
        } catch (error: LibraryLoadException) {
            Logger.e(error) { "Undo of the ${run.service} sync failed" }
            return undos.associate { it.gameId to UndoResult.FAILED }
        }
        val batch = Uuid.random().toString()
        val results = undos.associate { it.gameId to undoEntry(it, entries[it.gameId], batch) }
        // Gone from here only: the next sync isn't to ask whether to remove them from the service too.
        undos.filter { it.before == null && results[it.gameId] == UndoResult.DONE }
            .forEach { history.settleRemoved(run.service, run.kind, it.gameId, keep = true) }
        libraryChanges.notifyChanged(LibraryChange.Other)
        return results
    }

    private suspend fun undoEntry(undo: EntryUndo, entry: LibraryEntry?, batch: String): UndoResult {
        val created = undo.before == null
        return when {
            entry == null -> if (created) UndoResult.DONE else UndoResult.CHANGED
            created && !undo.isUntouched(entry) -> UndoResult.CHANGED
            !created && !undo.restore(entry) -> UndoResult.CHANGED
            else -> {
                val saved = exceptionReporter.safeRequest {
                    if (created) entry.destroy() else profileApi.saveImported(entry, batch)
                }
                if (saved.isOk) UndoResult.DONE else UndoResult.FAILED
            }
        }
    }

    /** Takes [sent] back from the service in a background session; one the service doesn't confirm failed. */
    private suspend fun undoSent(run: SyncRun, sent: List<SentUndo>): Map<Int, UndoResult> {
        val failed = { error: Exception ->
            Logger.e(error) { "Undo of the sync on ${run.service} failed" }
            emptyMap<Int, UndoResult>()
        }
        val connector = connectors.getValue(run.service)
        val results = try {
            coordinator.inBackground { session ->
                session.awaitLogin(connector)
                when (run.kind) {
                    SyncKind.LIBRARY -> undoStatuses(connector, session, sent)
                    SyncKind.WISHLIST -> undoWishlist(connector, session, sent)
                    SyncKind.REVIEWS -> undoReviews(connector, session, sent)
                }
            }
        } catch (error: LoginRequiredException) {
            failed(error)
        } catch (error: CheckRequiredException) {
            failed(error)
        } catch (error: ServiceReadException) {
            failed(error)
        } catch (error: IgdbUnavailableException) {
            failed(error)
        } catch (error: ScriptWriteException) {
            failed(error)
        } catch (error: TimeoutCancellationException) {
            failed(error)
        }
        return sent.associate { it.gameId to (results[it.gameId] ?: UndoResult.FAILED) }
    }

    private suspend fun undoStatuses(
        connector: ServiceConnector,
        session: WebSession,
        sent: List<SentUndo>,
    ): Map<Int, UndoResult> {
        val service = connector.service
        val remote = trackerSync.resolve(connector, session.read(connector.ownedGames, SyncPhase.READING)).remote
        // A game with no status of ours counts as backlog, as in planSync.
        val (same, changed) = sent.partition { undo ->
            remote[undo.gameId]?.let { (it.status ?: GameLibraryStatus.BACKLOG) == undo.to } == true
        }
        val done = mutableSetOf<Int>()
        val (added, updated) = same.partition { it.from == null }
        val remove = connector.statusRemove
        if (added.isNotEmpty() && remove != null) {
            val refs = added.map { remote.getValue(it.gameId).copy(gameId = it.gameId) }
            val gone = session.run(remove(refs)).mapTo(mutableSetOf()) { it.uid }
            val removed = refs.filter { it.uid in gone }.mapNotNull { it.gameId }
            removed.forEach { history.settleRemoved(service, SyncKind.LIBRARY, it, keep = true) }
            done += removed
        }
        val changes = updated.mapNotNull { undo ->
            val from = undo.from ?: return@mapNotNull null
            val completion = undo.completion.takeIf { from == GameLibraryStatus.COMPLETED }
            StatusChange(undo.gameId, undo.name, remote.getValue(undo.gameId).uid, undo.to, from, completion = completion)
        }
        connector.statusWrite?.let { write ->
            session.writeBatches(changes, write) { _, written -> done += written.mapNotNull { it.gameId } }
        }
        return changed.associate { it.gameId to UndoResult.CHANGED } + done.associateWith { UndoResult.DONE }
    }

    private suspend fun undoWishlist(
        connector: ServiceConnector,
        session: WebSession,
        sent: List<SentUndo>,
    ): Map<Int, UndoResult> {
        val wishlist = connector.wishlist ?: return emptyMap()
        // A guess is enough here: it leads to a game this app put there. One game of a bundle can't be taken off alone.
        val refs = matcher.match(connector, session.read(wishlist, SyncPhase.READING))
            .filter { it.ref.bundleUid == null }
            .mapNotNull { match -> match.game?.let { it.baseGameId to match.ref } }.toMap()
        val (listed, gone) = sent.partition { it.gameId in refs }
        val games = listed.map { SyncGame(it.gameId, it.name, uid = refs.getValue(it.gameId).uid) }
        val removed = if (games.isEmpty()) {
            emptySet()
        } else {
            runner.removeFromService(connector.service, SyncKind.WISHLIST, session, games)
        }
        // Still in the backlog: known as synced, so the next sync doesn't send them again.
        librarySync.wishlistState.keep(connector.service, removed)
        removed.forEach { history.settleRemoved(connector.service, SyncKind.WISHLIST, it, keep = true) }
        return gone.associate { it.gameId to UndoResult.CHANGED } + removed.associateWith { UndoResult.DONE }
    }

    private suspend fun undoReviews(
        connector: ServiceConnector,
        session: WebSession,
        sent: List<SentUndo>,
    ): Map<Int, UndoResult> {
        val service = connector.service
        val step = connector.reviewRatingStep
        val remote = trackerSync.resolve(connector, session.read(connector.ownedGames, SyncPhase.READING)).remote
        val base = reviewState.base(service)
        val (same, changed) = sent.partition { undo ->
            val ref = remote[undo.gameId] ?: return@partition false
            // ponytail: until a sync reads back how the service stored the review, an edit made there can't be told
            // from the service's own markup, and is replaced.
            val stored = base[undo.gameId]?.remote ?: return@partition true
            sameReview(ReviewValue(ref.rating?.takeIf { step != null }, ref.review), stored, step)
        }
        val reviews = same.mapNotNull { undo -> undo.review?.let { undo.gameId to it } }.toMap()
        val changes = same.mapNotNull { undo ->
            val before = undo.review?.remote ?: return@mapNotNull null
            ReviewChange(undo.gameId, remote.getValue(undo.gameId).uid, undo.name, before.rating, before.text)
        }
        val done = mutableSetOf<Int>()
        val record: suspend (List<ReviewChange>, List<ExternalGameRef>) -> Unit = { _, written ->
            val ids = written.mapNotNull { it.gameId }
            done += ids
            // Both sides as they are now: neither review is sent over the other until one changes.
            reviewState.record(service, reviews.filterKeys { it in ids })
        }
        val apiWrite = connector.reviewApiWrite
        connector.reviewWrite?.let { session.writeBatches(changes, it, record) }
            ?: if (apiWrite != null && changes.isNotEmpty()) {
                record(changes, session.read(apiWrite(changes), SyncPhase.WRITING))
            } else {
                Unit
            }
        return changed.associate { it.gameId to UndoResult.CHANGED } + done.associateWith { UndoResult.DONE }
    }
}
