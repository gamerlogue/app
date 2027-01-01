package it.maicol07.gamerlogue.services

import at.released.igdbclient.model.Game
import co.touchlab.kermit.Logger
import com.russhwolf.settings.ObservableSettings
import it.maicol07.gamerlogue.data.GameLibraryStatus
import it.maicol07.gamerlogue.extensions.igdb.baseGameId
import kotlinx.coroutines.currentCoroutineContext
import org.koin.core.annotation.Single
import kotlin.time.Clock

/**
 * The store flows that run without a preview, shared by the sync screen and the background sync: each signs in
 * through the [WebSession], reads and writes the service, and returns its [SyncOutcome]. A failed read, library load,
 * write or sign-in throws; [SyncCoordinator] records which.
 */
// The shared flows plus the write helpers they need, moved together out of the view model.
@Suppress("TooManyFunctions", "LongParameterList")
@Single
class SyncRunner(
    private val connectors: Map<ExternalService, ServiceConnector>,
    private val settings: ObservableSettings,
    private val librarySync: LibrarySync,
    private val trackerSync: TrackerSync,
    private val matcher: GameMatcher,
    private val reviewState: ReviewSyncState,
    private val translations: ReviewTranslations,
) {
    /**
     * Whether [kind] can run for [service] with nobody to review it: the service supports it and, for a library
     * sync, the reviewed first sync happened, since nothing is written unattended before it.
     */
    suspend fun runsUnattended(service: ExternalService, kind: SyncKind): Boolean {
        val connector = connectors.getValue(service)
        return when (kind) {
            SyncKind.WISHLIST -> connector.wishlist != null
            SyncKind.LIBRARY -> connector.syncsLibrary && trackerSync.base(service).isNotEmpty()
            // A first sync can't overwrite anything unattended: with no baseline, two different reviews conflict.
            SyncKind.REVIEWS -> connector.readsReviews
        }
    }

    /** No service here deletes a review, so only one that replaced another can be taken back. */
    private suspend fun journalReplaced(sent: List<ReviewSyncChange>) {
        currentCoroutineContext()[SyncJournal]?.sent(
            sent.filterNot { it.remote.isEmpty }
                .map { SentUndo(it.gameId, it.name, review = SyncedReview(it.uid, it.local, it.remote)) },
        )
    }

    /**
     * Review sync: reads the service's games (their refs carry the reviews), plans against the baseline, lets the
     * session settle the plan ([WebSession.confirmReviews]: unattended, the conflicts wait), then pulls and pushes what
     * was kept and records it. Name guesses are left out, as in [syncLibrary]. Null for a service whose reviews can only
     * be imported; a service that can't write them is only pulled from.
     */
    suspend fun syncReviews(service: ExternalService, session: WebSession): SyncOutcome.ReviewsSynced? {
        val connector = connectors.getValue(service)
        if (!connector.readsReviews) return null
        session.awaitLogin(connector)
        val refs = session.read(connector.ownedGames, SyncPhase.READING)
        val entries = librarySync.allEntries().toMutableList()
        val (resolved, _, unsure) = trackerSync.resolve(connector, refs)
        // A bundle's review is of the whole pack, not of any of its games.
        val remote = resolved.filterValues { it.bundleUid == null }
        val step = connector.reviewRatingStep
        val local = entries.associate { it.gameId to localReview(it) }
        val canAdd = connector.canAddReviews
        val plan = planReviewSync(local, remote, reviewState.base(service), step, connector.writesReviews, canAdd)
            .let { if (translations.language(service) == null) it else it.keepingOriginals() }
        reviewState.record(service, plan.agreed)
        // Named and shown as IGDB knows the game, like the history.
        val games = gamesById(plan.changes.map { it.gameId })
        val chosen = session.confirmReviews(
            plan.changes.map { c -> games[c.gameId]?.let { c.copy(name = it.name, coverImageId = it.cover?.image_id) } ?: c },
        )
        val (pulls, kept) = chosen.partition { it.winner == SyncSide.REMOTE }
        // A service only pulled from: keeping Gamerlogue's review settles the conflict, so later runs don't ask again.
        val (toPush, held) = if (connector.writesReviews) kept to emptyList() else emptyList<ReviewSyncChange>() to kept
        reviewState.record(service, held.associate { it.gameId to SyncedReview(it.uid, it.local, it.remote) })
        val pulled = librarySync.applyReviews(pulls.associate { it.gameId to it.remote }, entries)
        reviewState.record(
            service,
            pulls.filter { it.gameId in pulled }.associate { it.gameId to SyncedReview(it.uid, it.remote, it.remote) },
        )
        val outgoing = outgoingReviews(connector, session, toPush, local)
        val pushes = toPush.filter { c -> outgoing.any { it.gameId == c.gameId } }
        val missed = mutableListOf<String>()
        val record: suspend (List<ReviewChange>, List<ExternalGameRef>) -> Unit = { batch, written ->
            missed += unconfirmed(batch, written) { listOf(it.gameId.toString(), it.uid, it.name) }.map { it.name }
            // A review added by name gets its uid from the write.
            val uids = written.associate { it.gameId to it.uid }
            val sent = pushes.filter { it.gameId in uids }
            // Unknown until the next read shows how the service stored it.
            reviewState.record(service, sent.associate { it.gameId to SyncedReview(uids.getValue(it.gameId), it.local, null) })
            journalReplaced(sent)
        }
        val fresh = pushes.filter { it.remote.isEmpty }.mapTo(mutableSetOf()) { it.gameId }
        val pushed = connector.reviewWrite?.let { writeReviews(connector, session, it, outgoing, fresh, record) }
            ?: connector.reviewApiWrite?.takeIf { outgoing.isNotEmpty() }
                ?.let { write -> session.read(write(outgoing), SyncPhase.WRITING).also { record(outgoing, it) }.size }
            ?: 0
        setLastSyncAt(service)
        val skipped = session.leftOut(missed, toPush.associate { it.name to it.gameId })
        val left = skipped.mapTo(mutableSetOf()) { it.name }
        return SyncOutcome.ReviewsSynced(
            pulled.size,
            pushed,
            skipped,
            conflicts = plan.changes.count { c -> c.winner == null && chosen.none { it.gameId == c.gameId } },
            received = pulled.map { syncGame(it, games, null) },
            sent = outgoing.filterNot { it.name in left }.map { syncGame(it.gameId, games, null, it.name) },
            toConfirm = unsure.map { it.pending() },
        )
    }

    /**
     * [changes] as the service gets them, their text in its language (see [ReviewTranslations]). The ones whose
     * translation isn't approved yet are reported and left out, so the next sync finds them again.
     */
    private suspend fun outgoingReviews(
        connector: ServiceConnector,
        session: WebSession,
        changes: List<ReviewSyncChange>,
        local: Map<Int, LocalReview>,
    ): List<ReviewChange> {
        val language = translations.language(connector.service)
        val step = connector.reviewRatingStep
        // A service with no rating compares texts only, so its changes carry none: the thumb comes from the entry's.
        val thumbsUpFrom = settings.getInt(connector.service.settingsKey(THUMBS_UP_KEY), DEFAULT_THUMBS_UP)
        return changes.mapNotNull { c ->
            val text = c.local.text?.let { if (language == null) it else translations.approved(c.gameId, language, it) }
            if (text == null && c.local.text != null) {
                session.reportSkip(SkippedWrite(c.name, SkipReason.TRANSLATION_TO_APPROVE))
                return@mapNotNull null
            }
            val rating = local.getValue(c.gameId).value.rating
            val recommended = rating?.takeIf { step == null }?.let { it >= thumbsUpFrom }
            val rounded = rating?.let { r -> step?.let { roundToStep(r, it) } }
            ReviewChange(c.gameId, c.uid, c.name, rounded, text, recommended)
        }
    }

    /**
     * Writes [outgoing] with [write]; the games with no review on the service yet ([fresh]) go through
     * [ServiceConnector.reviewCreate] instead, where it has one. Returns how many were written.
     */
    private suspend fun writeReviews(
        connector: ServiceConnector,
        session: WebSession,
        write: (List<ReviewChange>) -> WebStep,
        outgoing: List<ReviewChange>,
        fresh: Set<Int>,
        record: suspend (List<ReviewChange>, List<ExternalGameRef>) -> Unit,
    ): Int {
        val create = connector.reviewCreate ?: return session.writeBatches(outgoing, write, record)
        val (created, updated) = outgoing.partition { it.gameId in fresh }
        return session.writeBatches(created, create, record) + session.writeBatches(updated, write, record)
    }

    /** Two-way wishlist sync: pulls the store wishlist, then pushes the backlog games missing from it. */
    suspend fun syncWishlist(service: ExternalService, session: WebSession): SyncOutcome.WishlistSynced {
        val connector = connectors.getValue(service)
        session.awaitLogin(connector)
        val wishlist = wishlistRefs(connector, session)
        val result = librarySync.pullWishlist(connector, wishlist)
        val selected = when (service) {
            ExternalService.BACKLOGGERY -> session.confirmPush(markPresent(connector, session, result.toPush))
            else -> result.toPush.filterNot { it.removedFromStore }
        }
        val push = pushWishlist(connector, session, selected)
        setLastSyncAt(service)
        val skipped = session.leftOut(push.missed, selected.associate { it.name to it.gameId })
        if (connector.wishlistRemove != null) {
            currentCoroutineContext()[SyncJournal]?.sent(push.sent(skipped).map { SentUndo(it.gameId, it.name) })
        }
        // Offered for removal there only by a store that can do it.
        val removedHere = if (connector.wishlistRemove == null) emptyMap() else result.removedHere
        val games = gamesById(removedHere.keys)
        return SyncOutcome.WishlistSynced(
            result.added,
            push.count,
            skipped,
            result.removedOnOneSide,
            result.toPush.filter { it.removedFromStore }.map { it.asSyncGame() },
            received = result.addedGames.map {
                SyncGame(it.baseGameId, it.name, it.cover?.image_id, GameLibraryStatus.BACKLOG)
            },
            sent = push.sent(skipped).map { it.asSyncGame() },
            toConfirm = result.unsure.map { it.pending() },
            removedHere = removedHere.map { (id, ref) -> syncGame(id, games, null, ref.name).copy(uid = ref.uid) },
        )
    }

    /**
     * Unattended tracker library sync: synced mappings and confident matches only, and only the changes one
     * side made since the last sync — conflicts are counted and left for the reviewed sync. A tracker with no
     * [ServiceConnector.statusWrite] is only pulled from. Null for a service whose library doesn't sync.
     */
    suspend fun syncLibrary(service: ExternalService, session: WebSession): SyncOutcome.LibrarySynced? {
        val connector = connectors.getValue(service)
        if (!connector.syncsLibrary) return null
        if (service.category != ServiceCategory.TRACKER) return syncOwned(service, connector, session)
        session.awaitLogin(connector)
        val refs = session.read(connector.ownedGames, SyncPhase.READING)
        // A tracker that held games at the last sync and now reads none is a broken read, not an emptied library:
        // merged, it would look like every game was removed there and resend the rest as new.
        if (refs.isEmpty() && trackerSync.base(service).isNotEmpty()) {
            throw ServiceReadException("$service library read returned no games")
        }
        val entries = librarySync.allEntries().toMutableList()
        val (remote, onTracker, unsure) = trackerSync.resolve(connector, refs)
        val plan = trackerSync.plan(connector, remote, entries, onTracker)
        trackerSync.record(service, plan.agreed)
        trackerSync.prune(service, plan.forgotten)
        // Still in Gamerlogue, so it's the tracker that removed it.
        val removedOnTracker = plan.removedOnOneSide intersect entries.mapTo(mutableSetOf()) { it.gameId }
        // Gone from Gamerlogue, so removed here; offered for removal there only by a tracker that can do it.
        val removedHere = if (connector.statusRemove == null) emptySet() else plan.removedOnOneSide - removedOnTracker
        val incoming = plan.changes.filter { it.winner == SyncSide.REMOTE }
        val pulled = trackerSync.pull(service, incoming, entries, remote)
        librarySync.importReviews(remote, entries)
        // A tracker with its own completion merge settles it below; the others only fill a missing one.
        val filled = if (connector.syncCompletions.isEmpty()) completionImports(entries, remote) else emptyMap()
        librarySync.importMetadata(remote, entries, gamesById(platformLookups(entries, remote)), filled)
        val completions = trackerSync.completions.sync(connector, remote, entries)
        val metadata = metadataPushes(entries, remote, connector.writableMetadata)
        val outgoing = (trackerSync.outgoing(plan.changes.filter { it.winner == SyncSide.LOCAL }, entries) + completions + metadata)
            .mergedByGame()
        // Only pulled from: its plan has nothing outgoing.
        val (pushed, missed) = connector.statusWrite?.let { writeStatuses(service, session, it, outgoing, remote) }
            ?: (0 to emptyList())
        setLastSyncAt(service)
        val skipped = session.leftOut(missed, outgoing.associate { it.name to it.gameId })
        val games = gamesById(incoming.map { it.gameId } + outgoing.map { it.gameId } + removedOnTracker + removedHere)
        val statusOf = entries.associate { it.gameId to it.status }
        return SyncOutcome.LibrarySynced(
            pulled,
            pushed,
            skipped,
            plan.changes.count { it.winner == null },
            plan.removedOnOneSide.size,
            removedOnTracker.map { syncGame(it, games, statusOf[it]) },
            // ponytail: a pull that saved only some lists them all; it isn't recorded then, so it's planned again.
            received = if (pulled > 0) incoming.map { syncGame(it.gameId, games, it.remote) } else emptyList(),
            sent = outgoing.sentOf(skipped).map { syncGame(it.gameId, games, it.to, it.name) },
            toConfirm = unsure.map { it.pending() },
            removedHere = removedHere.mapNotNull { id ->
                remote[id]?.let { ref -> syncGame(id, games, ref.status, ref.name).copy(uid = ref.uid) }
            },
        )
    }

    /**
     * Unattended store library sync, only pulled from: the confident matches the last sync didn't see are imported as
     * owned. A game seen before stays as the user left it (removed here, it isn't added back), and one gone from the
     * store is kept. Name guesses wait for the user, as in [syncLibrary].
     */
    private suspend fun syncOwned(
        service: ExternalService,
        connector: ServiceConnector,
        session: WebSession,
    ): SyncOutcome.LibrarySynced {
        session.awaitLogin(connector)
        val refs = session.read(connector.ownedGames, SyncPhase.READING)
        val (remote, _, unsure) = trackerSync.resolve(connector, refs)
        val added = remote - trackerSync.base(service).keys
        // The matched game, edition included: the entry keeps it.
        val games = matcher.gamesByIds(added.values.mapNotNull { it.gameId })
        val entries = librarySync.allEntries().toMutableList()
        val pulled = librarySync.importOwned(connector, games, entries, refs = added)
        librarySync.importReviews(remote, entries)
        librarySync.importMetadata(remote, entries, gamesById(platformLookups(entries, remote)), completionImports(entries, remote))
        trackerSync.recordOwned(service, added)
        setLastSyncAt(service)
        val statusOf = entries.associate { it.gameId to it.status }
        return SyncOutcome.LibrarySynced(
            pulled,
            pushed = 0,
            skipped = emptyList(),
            conflicts = 0,
            removedOnOneSide = 0,
            received = games.map { SyncGame(it.baseGameId, it.name, it.cover?.image_id, statusOf[it.baseGameId]) },
            toConfirm = unsure.map { it.pending() },
        )
    }

    /**
     * Removes [games] from the [kind] side of [service] (its library or wishlist), as the user removed them from
     * Gamerlogue. Library games are forgotten as synced too (gone from both sides); the wishlist baseline drops them
     * at its next sync by itself. Returns the ones the service confirmed removed.
     */
    suspend fun removeFromService(
        service: ExternalService,
        kind: SyncKind,
        session: WebSession,
        games: List<SyncGame>,
    ): Set<Int> {
        val connector = connectors.getValue(service)
        val refs = games.mapNotNull { g -> g.uid?.let { ExternalGameRef(it, g.name, g.status, g.gameId) } }
        session.awaitLogin(connector)
        val removedUids = when (kind) {
            SyncKind.LIBRARY -> connector.statusRemove?.let { session.run(it(refs)) }.orEmpty()
            // One page per game: most stores remove through the game's own page or wishlist tile.
            SyncKind.WISHLIST -> {
                val remove = connector.wishlistRemove
                if (remove == null) emptyList() else refs.flatMap { removeFromWishlist(connector, session, remove, it) }
            }
            // Removals come from the library and wishlist syncs only.
            SyncKind.REVIEWS -> emptyList()
        }.mapTo(mutableSetOf()) { it.uid }
        val removed = refs.filter { it.uid in removedUids }.mapNotNullTo(mutableSetOf()) { it.gameId }
        if (kind == SyncKind.LIBRARY) trackerSync.prune(service, removed)
        return removed
    }

    /** Removes [ref] from the store wishlist, on the page [ServiceConnector.wishlistRemovePage] finds when it has one. */
    private suspend fun removeFromWishlist(
        connector: ServiceConnector,
        session: WebSession,
        remove: (ExternalGameRef) -> WebStep,
        ref: ExternalGameRef,
    ): List<ExternalGameRef> {
        val find = connector.wishlistRemovePage ?: return session.run(remove(ref))
        val page = session.run(find(ref)).firstOrNull()?.uid
        // Not on the wishlist any more: already removed.
        return if (page == null) listOf(ref) else session.run(remove(ref).copy(url = page))
    }

    /**
     * Writes the tracker side of a reviewed library sync, handed over by the preview screen. The plan stays
     * pending until the push succeeds, so a failed write or login can be retried. Null for an import-only service.
     */
    suspend fun applyReviewedLibrary(service: ExternalService, session: WebSession): SyncOutcome.LibrarySynced? {
        val connector = connectors.getValue(service)
        val write = connector.statusWrite ?: return null
        session.awaitLogin(connector)
        val pending = trackerSync.pendingWrites[service].orEmpty()
        val (pushed, missed) = writeStatuses(service, session, write, pending, before = emptyMap())
        trackerSync.pendingWrites.remove(service)
        setLastSyncAt(service)
        val skipped = session.leftOut(missed, pending.associate { it.name to it.gameId })
        val sent = pending.sentOf(skipped)
        val games = gamesById(sent.map { it.gameId })
        // The reviewed plan already showed what was removed on one side.
        return SyncOutcome.LibrarySynced(
            pulled = 0,
            pushed,
            skipped,
            conflicts = 0,
            removedOnOneSide = 0,
            sent = sent.map { syncGame(it.gameId, games, it.to, it.name) },
        )
    }

    /**
     * Review and push backlog games after the incoming wishlist has been confirmed. The reviewed import is
     * only held in memory, so after a screen recreation or process death there is nothing to push: null. It is
     * dropped once the push succeeds, so a failed one can be retried.
     */
    suspend fun pushReviewedWishlist(service: ExternalService, session: WebSession): SyncOutcome.WishlistSynced? {
        val connector = connectors.getValue(service)
        val pending = librarySync.pendingWishlistImports[service]
        if (pending == null) {
            Logger.w { "No reviewed wishlist import to push for $service" }
            return null
        }
        session.awaitLogin(connector)
        // Outgoing preview: let the user pick which backlog games to push to the store, then push them. A store
        // that can't be written to gets no checklist: every row would just read "no match".
        val selected = if (connector.wishlistWrite == null) {
            emptyList()
        } else {
            val reviewed = when (service) {
                ExternalService.BACKLOGGERY -> markPresent(connector, session, pending.toPush)
                else -> pending.toPush
            }
            session.confirmPush(reviewed)
        }
        val push = pushWishlist(connector, session, selected)
        librarySync.pendingWishlistImports.remove(service)
        val skipped = session.leftOut(push.missed, selected.associate { it.name to it.gameId })
        return SyncOutcome.WishlistSynced(
            pending.added,
            push.count,
            skipped,
            pending.removedOnOneSide,
            sent = push.sent(skipped).map { it.asSyncGame() },
        )
    }

    private fun setLastSyncAt(service: ExternalService) =
        settings.putLong(service.settingsKey(LAST_SYNC_AT), Clock.System.now().toEpochMilliseconds())

    /** Writes the (reviewed) [changes] and returns how many were written and the ones the tracker didn't confirm.
     *  [before] is what the tracker held of them, by IGDB id, for the run's undo. */
    private suspend fun writeStatuses(
        service: ExternalService,
        session: WebSession,
        write: (List<StatusChange>) -> WebStep,
        changes: List<StatusChange>,
        before: Map<Int, ExternalGameRef>,
    ): Pair<Int, List<String>> {
        val reviewed = if (service == ExternalService.BACKLOGGERY) session.confirmLibraryAdditions(changes) else changes
        val missed = mutableListOf<String>()
        val written = session.writeBatches(reviewed, write) { batch, written ->
            missed += unconfirmed(batch, written) { listOfNotNull(it.gameId.toString(), it.uid, it.name) }.map { it.name }
            trackerSync.recordWritten(service, batch, written)
            trackerSync.completions.recordWritten(connectors.getValue(service), batch, written)
            // Drop what's written from a pending reviewed plan, so a retry after a failure doesn't resend it.
            val done = written.mapNotNull { it.gameId }.toSet()
            val canRemove = connectors.getValue(service).statusRemove != null
            currentCoroutineContext()[SyncJournal]?.sent(undoable(batch.filter { it.gameId in done }, before, canRemove))
            trackerSync.pendingWrites[service]?.let { pending ->
                trackerSync.pendingWrites[service] = pending.filterNot { it.gameId in done }
            }
        }
        return written to missed
    }

    /**
     * The [missed] games of this flow's write: with the reason its script reported, else just unconfirmed. A game
     * named in [sent] (name to IGDB id, as this flow sent it) gets its id and cover, for the history to show it.
     * What the flow's reads left out was never to be written, so it isn't listed.
     */
    private suspend fun WebSession.leftOut(missed: List<String>, sent: Map<String, Int>): List<SkippedWrite> {
        val reported = skips.filterNot { it.reason.fromRead }
        val explained = reported.map { it.name }.toSet()
        val left = reported + missed.filterNot { it in explained }.map { SkippedWrite(it, SkipReason.UNCONFIRMED) }
        val ids = left.mapNotNull { sent[it.name] }.distinct()
        if (ids.isEmpty()) return left
        val covers = matcher.gamesByIds(ids).associate { it.id.toInt() to it.cover?.image_id }
        return left.map { skip -> sent[skip.name]?.let { skip.copy(gameId = it, coverImageId = covers[it]) } ?: skip }
    }

    /** The IGDB games of [ids], fetched at once for the history to name and show them. */
    private suspend fun gamesById(ids: Collection<Int>): Map<Int, Game> =
        if (ids.isEmpty()) emptyMap() else matcher.gamesByIds(ids.distinct()).associateBy { it.id.toInt() }

    /** Game [id] as the history lists it, named from [games] (else [name]) with [status]. */
    private fun syncGame(id: Int, games: Map<Int, Game>, status: GameLibraryStatus?, name: String = "") =
        SyncGame(id, games[id]?.name ?: name, games[id]?.cover?.image_id, status)

    /** The changes whose write went through: the ones [skipped] doesn't name. */
    private fun List<StatusChange>.sentOf(skipped: List<SkippedWrite>): List<StatusChange> {
        val left = skipped.mapTo(mutableSetOf()) { it.name }
        return filterNot { it.name in left }
    }

    private fun LibrarySync.OutgoingGame.asSyncGame() = SyncGame(gameId, name, coverImageId, GameLibraryStatus.BACKLOG)

    private fun GameMatcher.Match.pending() =
        PendingMatch(ref.uid, ref.name, game?.let { SyncGame(it.id.toInt(), it.name, it.cover?.image_id) })

    /** A wishlist push: the games the store confirmed, the names it did not, and the games it was asked to take. */
    private class WishlistPush(
        val count: Int,
        val missed: List<String>,
        val attempted: List<LibrarySync.OutgoingGame>
    ) {
        /** The [attempted] games that went through: the ones [skipped] doesn't name. */
        fun sent(skipped: List<SkippedWrite>): List<LibrarySync.OutgoingGame> {
            val left = skipped.mapTo(mutableSetOf()) { it.name }
            return attempted.filterNot { it.name in left }
        }
    }

    /** The [games] none of the [written] refs confirms, matched on any of their [keys] (IGDB id, store uid, name). */
    private fun <T> unconfirmed(games: List<T>, written: List<ExternalGameRef>, keys: (T) -> List<String>): List<T> {
        val confirmed = written.flatMap { listOfNotNull(it.gameId?.toString(), it.uid, it.name) }
            .filter { it.isNotBlank() }.toSet()
        return games.filterNot { game -> keys(game).any { it in confirmed } }
    }

    /**
     * Backloggery refuses to add a game its library already has (any ownership), so flag those for the review
     * like games already on the wishlist. Matched on the IGDB marker, else the title.
     *
     * ponytail: title-only match, ignoring the platform the push would pick; a same-title remake on another
     * platform gets flagged too. Match the platform as well if that turns out to hide real candidates.
     */
    private suspend fun markPresent(
        connector: ServiceConnector,
        session: WebSession,
        games: List<LibrarySync.OutgoingGame>,
    ): List<LibrarySync.OutgoingGame> {
        if (games.isEmpty()) return games
        val library = session.read(connector.ownedGames, SyncPhase.READING)
        val ids = library.mapNotNull { it.gameId }.toSet()
        val titles = library.map { it.name.trim().lowercase() }.toSet()
        return games.map { game ->
            val present = game.gameId in ids || game.name.trim().lowercase() in titles
            if (present) game.copy(alreadyOnWishlist = true) else game
        }
    }

    // The connector's [ServiceConnector.wishlist] source decides Web vs API internally; null = no wishlist.
    private suspend fun wishlistRefs(connector: ServiceConnector, session: WebSession): List<ExternalGameRef> =
        connector.wishlist?.let { session.read(it, SyncPhase.READING) }.orEmpty()

    /**
     * Pushes [games] to the store wishlist and returns how many the store confirmed (by the write results) and
     * the names of those it could push it didn't confirm.
     */
    private suspend fun pushWishlist(
        connector: ServiceConnector,
        session: WebSession,
        games: List<LibrarySync.OutgoingGame>,
    ): WishlistPush {
        val write = connector.wishlistWrite
        if (write == null || games.isEmpty()) return WishlistPush(0, emptyList(), emptyList())
        // Only games on this platform, wanted on it and not already wishlisted; URL-based strategies also need a store page.
        val onPlatform = games.filter { it.onPlatform && it.wanted && !it.alreadyOnWishlist }
        val withStorePage = onPlatform.filter { it.storeUrl != null }
        val missed = mutableListOf<LibrarySync.OutgoingGame>()
        val pushed = writeWishlist(write, session, onPlatform, withStorePage, missed)
        val attempted = if (write.needsStorePage) withStorePage else onPlatform
        return WishlistPush(pushed, missed.map { it.name }, attempted)
    }

    // One linear branch per WishlistWrite variant; splitting it would only scatter the dispatch.
    @Suppress("CyclomaticComplexMethod")
    private suspend fun writeWishlist(
        write: WishlistWrite,
        session: WebSession,
        onPlatform: List<LibrarySync.OutgoingGame>,
        withStorePage: List<LibrarySync.OutgoingGame>,
        missed: MutableList<LibrarySync.OutgoingGame>,
    ): Int {
        val record = { batch: List<LibrarySync.OutgoingGame>, written: List<ExternalGameRef> ->
            missed += unconfirmed(batch, written) { listOf(it.gameId.toString(), it.uid, it.name) }
        }
        return when (write) {
            is WishlistWrite.Batch ->
                if (withStorePage.isEmpty()) {
                    0
                } else {
                    session.run(write.step(withStorePage.map { ExternalGameRef(it.uid, it.name) }))
                        .also { record(withStorePage, it) }.size
                }
            // Per-game write: open each store page and click its add-to-wishlist button (e.g. PSN).
            is WishlistWrite.PerGame -> session.writeEach(withStorePage, missed) { g ->
                write.step(checkNotNull(g.storeUrl), g.name)?.let { session.run(it).size } ?: 0
            }
            // The store page found from the game's name off-WebView, then the write there (Nintendo).
            is WishlistWrite.ResolvedByName -> {
                val account = if (onPlatform.isEmpty()) null else session.run(write.account).firstOrNull()?.uid
                session.writeEach(onPlatform, missed) { g -> resolvedWrite(write, session, account, g) }
            }
            // Search-driven write: no store URL needed, the game's name drives the search (Ubisoft).
            is WishlistWrite.SearchByName -> session.writeEach(onPlatform, missed) { g ->
                session.run(write.step(g.name)).size
            }
            // IGDB-id write: the tracker's game ids are IGDB ids, so no store page is needed (Backloggd).
            is WishlistWrite.ById ->
                session.writeBatches(onPlatform, { batch -> write.step(batch.map { it.gameId }) }, record)
            is WishlistWrite.ByGame -> session.writeBatches(onPlatform, write.step, record)
        }
    }

    /** One [WishlistWrite.ResolvedByName] write for [g], with the [account] its step delivered (null: none). */
    private suspend fun resolvedWrite(
        write: WishlistWrite.ResolvedByName,
        session: WebSession,
        account: String?,
        g: LibrarySync.OutgoingGame,
    ): Int {
        if (account == null) {
            session.reportSkip(SkippedWrite(g.name, SkipReason.UNSUPPORTED_ACCOUNT))
            return 0
        }
        val page = write.resolve(g.name, account, session::run)
        return if (page == null) {
            session.reportSkip(SkippedWrite(g.name, SkipReason.NOT_FOUND))
            0
        } else {
            session.run(write.step(page)).size
        }
    }

    /** [writeEach] that adds to [missed] every game whose write confirmed nothing. */
    private suspend fun WebSession.writeEach(
        games: List<LibrarySync.OutgoingGame>,
        missed: MutableList<LibrarySync.OutgoingGame>,
        action: suspend (LibrarySync.OutgoingGame) -> Int,
    ): Int = writeEach(games) { g -> action(g).also { if (it == 0) missed += g } }

    companion object {
        /** The rating (0–100) from which a review sent to a service with only thumbs is a thumbs up. */
        const val THUMBS_UP_KEY = "thumbsUpFrom"
        const val DEFAULT_THUMBS_UP = 60

        const val LAST_SYNC_AT = "lastSyncAt"
    }
}
