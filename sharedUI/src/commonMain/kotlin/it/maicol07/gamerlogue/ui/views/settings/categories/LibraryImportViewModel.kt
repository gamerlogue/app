package it.maicol07.gamerlogue.ui.views.settings.categories

import androidx.lifecycle.viewModelScope
import at.released.igdbclient.model.Game
import co.touchlab.kermit.Logger
import it.maicol07.gamerlogue.core.StateViewModel
import it.maicol07.gamerlogue.data.GameLibraryStatus
import it.maicol07.gamerlogue.data.LibraryEntry
import it.maicol07.gamerlogue.extensions.igdb.baseGameId
import it.maicol07.gamerlogue.services.EntryChange
import it.maicol07.gamerlogue.services.ExternalGameRef
import it.maicol07.gamerlogue.services.ExternalService
import it.maicol07.gamerlogue.services.GameMatcher
import it.maicol07.gamerlogue.services.IgdbUnavailableException
import it.maicol07.gamerlogue.services.LibraryLoadException
import it.maicol07.gamerlogue.services.LibrarySync
import it.maicol07.gamerlogue.services.SaveProgress
import it.maicol07.gamerlogue.services.ServiceConnector
import it.maicol07.gamerlogue.services.SkippedWrite
import it.maicol07.gamerlogue.services.SyncChange
import it.maicol07.gamerlogue.services.SyncSide
import it.maicol07.gamerlogue.services.SyncedGame
import it.maicol07.gamerlogue.services.TrackerSync
import it.maicol07.gamerlogue.services.completionImports
import it.maicol07.gamerlogue.services.entryChanges
import it.maicol07.gamerlogue.services.isMatchable
import it.maicol07.gamerlogue.services.mergedByGame
import it.maicol07.gamerlogue.services.metadataPushes
import it.maicol07.gamerlogue.services.onePerGame
import it.maicol07.gamerlogue.services.platformIdsFor
import it.maicol07.gamerlogue.services.playedStatuses
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel
import kotlin.time.Clock

/** Which library the preview imports into: owned games, the wishlist (→ backlog), a tracker's games
 *  (→ the status the tracker gave each) or a two-way [SYNC] with a tracker. */
@Serializable
enum class ImportMode {
    OWNED,
    WISHLIST,
    TRACKED,

    /** Two steps: confirm the tracker → IGDB matches, then review the sync plan and settle conflicts. */
    SYNC,

    /** Confirm tracker → IGDB matches before updating only the tracker metadata. */
    ID_SYNC,
}

/**
 * Hands the games list read from a store's WebView to the import-preview screen, which is in a
 * different nav entry, with what the read left out ([takeExcluded]).
 */
object ImportHandoff {
    private val pending = mutableMapOf<ExternalService, List<ExternalGameRef>>()

    private val excluded = mutableMapOf<ExternalService, List<SkippedWrite>>()

    fun put(service: ExternalService, refs: List<ExternalGameRef>, excluded: List<SkippedWrite> = emptyList()) {
        pending[service] = refs
        this.excluded[service] = excluded
    }

    fun take(service: ExternalService): List<ExternalGameRef> = pending.remove(service).orEmpty()

    fun takeExcluded(service: ExternalService): List<SkippedWrite> = excluded.remove(service).orEmpty()
}

/**
 * Drives the editable mapping preview for a library import: matches each store game to an IGDB game,
 * lets the user toggle inclusion or swap the match via name search, then persists the chosen games.
 */
@KoinViewModel
class LibraryImportViewModel(
    @InjectedParam val service: ExternalService,
    @InjectedParam private val mode: ImportMode,
    connectors: Map<ExternalService, ServiceConnector>,
    private val matcher: GameMatcher,
    private val librarySync: LibrarySync,
    private val trackerSync: TrackerSync,
) : StateViewModel<LibraryImportViewModel.UiState>(UiState()) {

    private val connector: ServiceConnector = connectors.getValue(service)

    val canPushWishlist: Boolean get() = mode == ImportMode.WISHLIST && connector.wishlistWrite != null
    val hasNextStep: Boolean get() = mode == ImportMode.SYNC || mode == ImportMode.ID_SYNC || canPushWishlist

    /** Whether [ImportMode.SYNC] writes the tracker too, or only pulls from it. */
    val writesLibrary: Boolean get() = connector.statusWrite != null

    /** The user's library by IGDB game id, to tell new games from known ones; left empty by the syncs. */
    private var existing: Map<Int, LibraryEntry> = emptyMap()

    /** Wishlist games removed from the library since a past sync (see [Row.removedLocally]). */
    private var removedIds: Set<Int> = emptySet()

    /** The agreed games of the reviewed sync plan, recorded once the plan is applied (or when it has nothing to apply). */
    private var agreed: Map<Int, SyncedGame> = emptyMap()

    /** A fresh library each time: it is never cached, so a failed load can be retried and a write never runs on a stale one. */
    private suspend fun loadLibrary(): MutableList<LibraryEntry> = librarySync.allEntries().toMutableList()

    private fun onLibraryFailed(e: LibraryLoadException) {
        Logger.w(tag = "LibraryImport", throwable = e) { "library load failed" }
        update { copy(importing = false, libraryFailed = true) }
    }

    /**
     * A store game and its editable IGDB match.
     * [changes] = what importing it changes on its library entry; null when the match isn't in the library.
     */
    data class Row(
        val ref: ExternalGameRef,
        val game: Game?,
        val included: Boolean,
        val changes: List<EntryChange>? = null,
        // True for an exact store-id match or a user-confirmed pick. Name-fallback guesses start false
        // and can't be selected until the user confirms/changes the match.
        val confident: Boolean = false,
        // The user picked this match, so it's remembered for the next matching of this game.
        val picked: Boolean = false,
        // The store page URL for this game (for the "open store" link), or null if unknown.
        val sourceUrl: String? = null,
        // The automatic match for this game hasn't come back yet.
        val searching: Boolean = false,
        /** IGDB didn't answer the name search for this row, so it has no match to show (not "no match"). */
        val searchFailed: Boolean = false,
        // Removed from the library since the last wishlist sync: selectable, but not preselected.
        val removedLocally: Boolean = false,
        /** The store's platforms the matched game releases on, and the ones of them it is imported on. */
        val platformOptions: List<Int> = emptyList(),
        val platforms: List<Int> = emptyList(),
    ) {
        /** Whether there is a platform to choose: only saving the game itself writes it. */
        val choosesPlatform: Boolean
            get() = confident && platformOptions.size > 1 && (changes == null || changes.any { it.savesEntry })

        /** In the library with nothing to update (the mapping can still be changed in case it's wrong). */
        val alreadyPresent: Boolean get() = changes?.isEmpty() == true

        /** In the library, but the import would change its entry. */
        val isUpdate: Boolean get() = !changes.isNullOrEmpty()

        /** Only confident matches with something to import can be selected. */
        val isSelectable: Boolean get() = confident && !alreadyPresent
    }

    data class UiState(
        val loading: Boolean = true,
        val matching: Boolean = false,
        val processed: Int = 0,
        val total: Int = 0,
        val rows: List<Row> = emptyList(),
        /** What the read left out of [rows] because it isn't a full game, each with its reason. */
        val excluded: List<SkippedWrite> = emptyList(),
        val importing: Boolean = false,
        /** While [importing]: the saves done and planned so far, over every save phase of the run. */
        val saved: Int = 0,
        val toSave: Int = 0,
        val importedCount: Int? = null,
        /** The games already in the library whose entry the import updated. */
        val updatedCount: Int = 0,
        val editingIndex: Int? = null,
        /** The library could not be loaded; nothing was written, and confirming again retries the load. */
        val libraryFailed: Boolean = false,
        /** [ImportMode.SYNC] second step: the reviewed changes, once the matches are confirmed. */
        val plan: List<PlanRow>? = null,
        /** [ImportMode.SYNC]: games removed on one side since the last sync and left on the other. */
        val removedOnOneSide: Int = 0,
        /** The reviewed wishlist or library sync has outgoing writes left, to run in the WebView. */
        val pushPending: Boolean = false,
    )

    /** One change of the sync plan, labelled with its IGDB [game]; [choice] is the side kept (conflicts
     *  start on Gamerlogue's) and [conflict] whether the user may switch it. Any other row can be left out
     *  ([included] = false) instead. */
    data class PlanRow(
        val change: SyncChange,
        val game: Game?,
        val choice: SyncSide,
        val conflict: Boolean,
        val included: Boolean = true,
    )

    init {
        val refs = ImportHandoff.take(service)
        val excluded = ImportHandoff.takeExcluded(service)
        update {
            copy(
                loading = false,
                matching = refs.isNotEmpty(),
                total = refs.size,
                excluded = excluded,
                rows = refs.map {
                    Row(it, game = null, included = false, sourceUrl = connector.storeUrl(it.uid), searching = true)
                },
            )
        }
        viewModelScope.launch {
            if (refs.isEmpty()) return@launch
            // The whole library is only needed to flag games already in it, so it loads alongside the matching
            // instead of holding it up: rows matched before it arrives get flagged (and deselected) once it does.
            // A sync touches games already in the library too, so none is "already present" there.
            val existingLoad = if (mode == ImportMode.ID_SYNC || mode == ImportMode.SYNC) {
                null
            } else {
                launch {
                    val entries = try {
                        loadLibrary()
                    } catch (e: LibraryLoadException) {
                        onLibraryFailed(e)
                        return@launch
                    }
                    existing = entries.associateBy { it.gameId }
                    if (mode == ImportMode.WISHLIST) removedIds = librarySync.wishlistState.base(service) - existing.keys
                    update {
                        copy(
                            rows = rows.map { row ->
                                val changes = row.game?.let { changesFor(it, row, existing) }
                                val removed = row.game?.baseGameId in removedIds
                                row.copy(
                                    changes = changes,
                                    removedLocally = removed,
                                    included = row.included && changes?.isEmpty() != true && !removed,
                                )
                            },
                        )
                    }
                }
            }
            // Games synced before keep their confirmed match instead of being matched again.
            val known = if (mode == ImportMode.SYNC || mode == ImportMode.ID_SYNC) {
                trackerSync.knownGames(service, refs)
            } else {
                emptyMap()
            }
            update {
                copy(
                    processed = known.size,
                    rows = rows.map { row -> known[row.ref.uid]?.let { row.withMatch(it, confident = true) } ?: row },
                )
            }
            // Stream matches in as each batch resolves so the list fills progressively.
            try {
                matcher.match(connector, refs.filter { it.uid !in known }) { batch ->
                    update { withMatches(batch) }
                }
            } catch (e: IgdbUnavailableException) {
                Logger.w(tag = "LibraryImport", throwable = e) { "matching failed" }
                // The games still searching got no answer, which isn't "no match".
                update {
                    copy(
                        matching = false,
                        rows = rows.map { if (it.searching) it.copy(searching = false, searchFailed = true) else it },
                    )
                }
                return@launch
            }
            // Confirming stays disabled until the library is in too, so no already-present game is still selected.
            existingLoad?.join()
            update { copy(matching = false) }
        }
    }

    /** The matches of [batch] put on their rows; a bundle's row gives way to one per game in it. */
    private fun UiState.withMatches(batch: List<GameMatcher.Match>): UiState {
        val byUid = batch.groupBy { it.ref.bundleUid ?: it.ref.uid }
        val matched = rows.map { row ->
            byUid[row.ref.uid]?.map { row.copy(ref = it.ref).withMatch(it.game, it.confident) } ?: listOf(row)
        }
        val split = matched.flatten()
        return copy(
            processed = processed + batch.size,
            total = total + split.size - rows.size,
            rows = split,
            // The row being edited moves down with the ones added above it.
            editingIndex = editingIndex?.let { index -> matched.take(index).sumOf { it.size } },
        )
    }

    /**
     * Apply a match to a row: flag already-present games and pre-select only confident matches with something to import.
     * Name-fallback guesses ([confident] = false) stay unselected until the user confirms them.
     */
    private fun Row.withMatch(game: Game?, confident: Boolean): Row {
        val placed = copy(
            platformOptions = game?.let { connector.platformIdsFor(it, preferred = null) }.orEmpty(),
            platforms = game?.let { librarySync.platformsFor(connector, it) }.orEmpty(),
        )
        val changes = game?.let { changesFor(it, placed, existing) }
        val removed = game != null && game.baseGameId in removedIds
        return placed.copy(
            game = game,
            changes = changes,
            confident = confident,
            picked = false,
            included = game != null && changes?.isEmpty() != true && confident && !removed,
            searching = false,
            searchFailed = false,
            removedLocally = removed,
        )
    }

    /** What importing [row] as [game] changes on its entry in [library]; null when it has none. */
    private fun changesFor(game: Game, row: Row, library: Map<Int, LibraryEntry>): List<EntryChange>? =
        library[game.baseGameId]?.let {
            entryChanges(it, game, row.ref, connector, asOwned = mode == ImportMode.OWNED, row.platforms)
        }

    /** Import a row's game on [platforms] instead of the default ones. */
    fun choosePlatforms(index: Int, platforms: List<Int>) = update {
        copy(
            rows = rows.mapIndexed { i, row ->
                if (i != index) return@mapIndexed row
                val placed = row.copy(platforms = platforms)
                placed.copy(changes = row.game?.let { changesFor(it, placed, existing) })
            },
        )
    }

    fun toggleIncluded(index: Int) = update {
        copy(
            rows = rows.mapIndexed { i, row ->
                if (i == index && row.isSelectable) row.copy(included = !row.included) else row
            },
        )
    }

    /** Select or deselect the selectable rows among [indices] (the ones the search shows). */
    fun setAllIncluded(included: Boolean, indices: Set<Int>) = update {
        copy(rows = rows.mapIndexed { i, row -> if (i in indices && row.isSelectable) row.copy(included = included) else row })
    }

    fun startEdit(index: Int) = update { copy(editingIndex = index) }

    fun chooseMatchId(id: Int) {
        val index = state.editingIndex ?: return
        viewModelScope.launch {
            // Same rule as the automatic matching: an edition is accepted through its base game.
            val game = matcher.gamesByIds(listOf(id)).firstOrNull { it.id.toInt() == id && it.isMatchable }
            if (game != null) {
                chooseMatch(index, game)
            } else {
                update { copy(editingIndex = editingIndex.takeUnless { it == index }) }
            }
        }
    }

    fun chooseMatch(game: Game) {
        val index = state.editingIndex ?: return
        chooseMatch(index, game)
    }

    /** Accept the suggested (non-confident) match of a row as if the user had picked it. */
    fun confirmMatch(index: Int) {
        state.rows.getOrNull(index)?.game?.let { chooseMatch(index, it) }
    }

    private fun chooseMatch(index: Int, game: Game) = update {
        // A manual pick is a confirmation → confident.
        copy(
            rows = rows.mapIndexed { i, row ->
                if (i == index) row.withMatch(game, confident = true).copy(picked = true) else row
            },
            editingIndex = editingIndex.takeUnless { it == index },
        )
    }

    /** Persist the selected games — or, for [ImportMode.SYNC], plan the sync over the confirmed matches. */
    fun confirm() = viewModelScope.launch {
        try {
            doConfirm()
        } catch (e: LibraryLoadException) {
            onLibraryFailed(e)
        }
    }

    /** The progress of a save phase starting now, counted after the phases before it. */
    private fun savePhase(): SaveProgress {
        val before = state.saved
        return { done, total -> update { copy(saved = before + done, toSave = before + total) } }
    }

    private suspend fun doConfirm() {
        update { copy(importing = true, saved = 0, toSave = 0) }
        // Every pick is remembered, selected or not: it says what the game is, not whether to import it.
        matcher.memory.remember(service, picks)
        val included = state.rows.filter { it.included }
        if (mode == ImportMode.ID_SYNC) {
            ImportHandoff.put(
                service,
                state.rows.map { row ->
                    row.ref.copy(gameId = row.game?.takeIf { row.included && row.confident }?.id?.toInt())
                }
            )
            update { copy(importing = false, importedCount = 0, pushPending = true) }
            return
        }
        if (mode == ImportMode.SYNC) {
            // Games on the tracker under any row, confirmed or not, are never added to it; only the confirmed,
            // selected rows say what their status there is.
            val onTracker = state.rows.mapNotNull { it.game?.baseGameId }.toSet()
            val entries = loadLibrary()
            val plan = trackerSync.plan(connector, confirmedRemote(), entries, onTracker)
            // Reviews and the other metadata are only imported, so they need no plan.
            librarySync.importReviews(matchedRefs(), entries, savePhase())
            // A tracker with its own completion merge settles it in applySync; the others only fill a missing one.
            val filled = if (connector.syncCompletions.isEmpty()) completionImports(entries, matchedRefs()) else emptyMap()
            librarySync.importMetadata(matchedRefs(), entries, matchedGames(), filled, savePhase())
            // Agreed games are recorded (with their confirmed matches) once the plan is applied: recording them now
            // would make this look like a synced library, and the next unattended run would apply unreviewed changes.
            // With nothing to apply there is nothing to approve, so they are recorded right away.
            if (plan.changes.isEmpty()) trackerSync.record(service, plan.agreed) else agreed = plan.agreed
            // Gone from both sides: nothing to review.
            trackerSync.prune(service, plan.forgotten)
            val games = matcher.gamesByIds(plan.changes.map { it.gameId }).associateBy { it.id.toInt() }
            val rows = plan.changes.map { c ->
                PlanRow(c, games[c.gameId], choice = c.winner ?: SyncSide.LOCAL, conflict = c.winner == null)
            }
            update {
                copy(
                    importing = false,
                    libraryFailed = false,
                    plan = rows,
                    removedOnOneSide = plan.removedOnOneSide.size,
                )
            }
            return
        }
        importSelected(included)
    }

    /** Import the [included] rows: the new games, and the updates of the ones already in the library. */
    private suspend fun importSelected(included: List<Row>) {
        // Read now rather than at preview time, so what changed in the meantime isn't overwritten.
        val entries = loadLibrary()
        val library = entries.associateBy { it.gameId }
        // An update of the metadata or the review alone is left to the imports below.
        val toSave = included.filter { row ->
            row.game?.let { game -> changesFor(game, row, library)?.any { it.savesEntry } != false } == true
        }
        val games = toSave.mapNotNull { it.game }
        if (games.isNotEmpty()) {
            val platforms = toSave.mapNotNull { row -> row.game?.let { it.id to row.platforms } }.toMap()
            val platformsOf = { game: Game -> platforms.getValue(game.id) }
            when (mode) {
                ImportMode.OWNED -> {
                    val played = playedStatuses(matchedRefs(), Clock.System.now())
                    librarySync.importOwned(connector, games, entries, savePhase(), played, platformsOf)
                }

                ImportMode.WISHLIST -> librarySync.importWishlist(connector, games, entries, savePhase(), platformsOf)
                // A game already in the library keeps its status: it is only here to gain an edition.
                ImportMode.TRACKED -> librarySync.applyStatuses(
                    toSave.mapNotNull { row ->
                        row.game?.let { it to (library[it.baseGameId]?.status ?: row.ref.status ?: GameLibraryStatus.BACKLOG) }
                    },
                    entries,
                    savePhase(),
                )

                ImportMode.SYNC, ImportMode.ID_SYNC -> error("sync confirmation is handled above")
            }
        }
        librarySync.importReviews(matchedRefs(), entries, savePhase())
        val refs = matchedRefs()
        librarySync.importMetadata(refs, entries, matchedGames(), completionImports(entries, refs), savePhase())
        finishImport(included, entries)
    }

    /** Count what the import of the [included] rows left in [entries], and record the baselines. */
    private suspend fun finishImport(included: List<Row>, entries: List<LibraryEntry>) {
        val saved = entries.associateBy { it.gameId }
        val (updates, additions) = included.partition { it.isUpdate }
        val imported = additions.mapNotNull { it.game?.baseGameId }.distinct().count { it in saved }
        // Updated = nothing left to change on the saved entry, so a failed save isn't counted.
        val updated = updates.mapNotNull { row ->
            row.game?.takeIf { changesFor(it, row, saved)?.isEmpty() == true }?.baseGameId
        }.distinct().size
        if (mode == ImportMode.WISHLIST) finishWishlist(imported, entries)
        if (mode == ImportMode.OWNED) recordOwnedBase()
        update {
            copy(
                importing = false,
                libraryFailed = false,
                importedCount = imported,
                updatedCount = updated,
                pushPending = canPushWishlist,
            )
        }
    }

    /** Baseline of the store library sync: what the user saw here, imported or not, it never adds later. */
    private suspend fun recordOwnedBase() = trackerSync.recordOwned(
        service,
        state.rows.filter { it.confident }
            .mapNotNull { row -> row.game?.let { it.baseGameId to row.ref.copy(gameId = it.id.toInt()) } }
            .onePerGame(),
    )

    /** Prepare the outgoing step of the reviewed wishlist, if any, and record the wishlist baseline. */
    private suspend fun finishWishlist(imported: Int, entries: List<LibraryEntry>) {
        // Every matched row is on the wishlist, whether or not its match was confirmed: same as the automatic path.
        val wishlistIds = state.rows.mapNotNull { it.game?.baseGameId }.toSet()
        if (canPushWishlist) {
            val outgoing = librarySync.computeWishlistPush(connector, emptyList(), entries, wishlistIds)
            // The previews already flag what was removed on one side.
            librarySync.pendingWishlistImports[service] =
                LibrarySync.WishlistResult(imported, outgoing, removedOnOneSide = 0)
        }
        librarySync.wishlistState.record(service, wishlistIds, entries)
    }

    /** The IGDB id the user picked, by store uid. */
    private val picks: Map<String, Int>
        get() = state.rows.filter { it.picked }
            .mapNotNull { row -> row.game?.let { row.ref.uid to it.id.toInt() } }
            .toMap()

    /** Tracker refs by IGDB game from the confirmed, selected rows, each carrying its matched IGDB id. */
    private fun confirmedRemote(): Map<Int, ExternalGameRef> = state.rows.filter { it.included }.mapNotNull { row ->
        row.game?.let { it.baseGameId to row.ref.copy(gameId = it.id.toInt()) }
    }.onePerGame()

    /** The IGDB games of the confirmed rows, by base game id: what [matchedRefs] names, for platform matching. */
    private fun matchedGames(): Map<Int, Game> =
        state.rows.filter { it.confident }.mapNotNull { it.game }.associateBy { it.baseGameId }

    /** Service refs by IGDB game from every confirmed row, except the updates the user left out. */
    private fun matchedRefs(): Map<Int, ExternalGameRef> =
        state.rows.filter { it.confident && (it.included || !it.isUpdate) }.mapNotNull { row ->
            row.game?.let { it.baseGameId to row.ref }
        }.onePerGame()

    fun choose(index: Int, side: SyncSide) = update {
        copy(plan = plan?.mapIndexed { i, row -> if (i == index && row.conflict) row.copy(choice = side) else row })
    }

    /** Leave a settled (non-conflict) row out of the sync, or put it back. */
    fun togglePlanRow(index: Int) = update {
        copy(
            plan = plan?.mapIndexed { i, row ->
                if (i == index && !row.conflict) row.copy(included = !row.included) else row
            }
        )
    }

    /** Apply the reviewed plan: tracker → Gamerlogue now, Gamerlogue → tracker handed to the WebView. */
    fun applySync() = viewModelScope.launch {
        try {
            doApplySync()
        } catch (e: LibraryLoadException) {
            onLibraryFailed(e)
        }
    }

    private suspend fun doApplySync() {
        val rows = state.plan?.filter { it.included } ?: return
        update { copy(importing = true, saved = 0, toSave = 0) }
        // Read now: the plan may have been open for a while.
        val entries = loadLibrary()
        val incoming = rows.filter { it.choice == SyncSide.REMOTE }.map { it.change }
        val pulled = trackerSync.pull(service, incoming, entries, confirmedRemote(), savePhase())
        trackerSync.record(service, agreed)
        val kept = rows.filter { it.choice == SyncSide.LOCAL }.map { it.change }
        if (!writesLibrary) {
            // Only pulled from: keeping Gamerlogue's status settles the conflict, so later runs don't ask again.
            trackerSync.record(
                service,
                kept.mapNotNull { c -> c.uid?.let { uid -> c.remote?.let { c.gameId to SyncedGame(uid, it) } } }.toMap(),
            )
        }
        // After the pull, so a game just completed here takes the tracker's completion too.
        val completions = trackerSync.completions.sync(connector, confirmedRemote(), entries)
        val metadata = metadataPushes(entries, confirmedRemote(), connector.writableMetadata)
        val outgoing = if (writesLibrary) (trackerSync.outgoing(kept, entries) + completions + metadata).mergedByGame() else emptyList()
        trackerSync.pendingWrites[service] = outgoing
        update {
            copy(importing = false, libraryFailed = false, importedCount = pulled, pushPending = outgoing.isNotEmpty())
        }
    }
}
