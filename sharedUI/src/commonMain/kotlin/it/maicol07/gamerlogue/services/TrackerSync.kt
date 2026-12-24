package it.maicol07.gamerlogue.services

import at.released.igdbclient.model.Game
import it.maicol07.gamerlogue.data.LibraryEntry
import it.maicol07.gamerlogue.extensions.igdb.baseGameId
import it.maicol07.gamerlogue.extensions.igdb.platformNames
import it.maicol07.gamerlogue.ui.views.library.GameLibraryStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import org.koin.core.annotation.Single

/** A game's state as of the last library sync with a tracker: its tracker [uid] and the agreed [status]. */
@Serializable
data class SyncedGame(val uid: String, val status: GameLibraryStatus)

/** Which side's status a [SyncChange] keeps. */
enum class SyncSide { LOCAL, REMOTE }

/**
 * One game whose status differs between Gamerlogue ([local]) and the tracker ([remote]); a null side is a
 * game missing there. [winner] is the side that changed since the last sync, or null for a conflict (both
 * changed, or no previous sync to tell) that the user has to settle.
 */
data class SyncChange(
    val gameId: Int,
    val uid: String?,
    val local: GameLibraryStatus?,
    val remote: GameLibraryStatus?,
    val winner: SyncSide?,
)

/**
 * The [changes] to make, the games already [agreed] on both sides (recorded as the new baseline), the baseline
 * games [forgotten] because they are gone from both sides (re-added later, they count as new) and the ones
 * [removedOnOneSide] since, still on the other: removals aren't propagated, so they are only reported.
 */
data class SyncPlan(
    val changes: List<SyncChange>,
    val agreed: Map<Int, SyncedGame>,
    val forgotten: Set<Int>,
    val removedOnOneSide: Set<Int>,
)

/**
 * Three-way plan of a library sync. [local] and [remote] are the current statuses by IGDB id (remote as
 * the tracker refs, carrying uid + status); [base] is the state of the last sync.
 *
 * - A game is synced only while its Gamerlogue status and its tracker status are both in [supported]:
 *   otherwise the two sides can't represent each other's status and would never agree.
 * - A game missing on one side is added there — unless [base] knows it, meaning it was removed on that
 *   side since: removals aren't propagated, so it is left alone. Once it's gone from both sides, it leaves [base].
 * - When both sides differ, the side still equal to [base] lost; if neither (or there is no base), it's a
 *   conflict.
 */
fun planSync(
    local: Map<Int, GameLibraryStatus>,
    remote: Map<Int, ExternalGameRef>,
    base: Map<Int, SyncedGame>,
    supported: Set<GameLibraryStatus>,
): SyncPlan {
    val changes = mutableListOf<SyncChange>()
    val agreed = mutableMapOf<Int, SyncedGame>()
    val removed = mutableSetOf<Int>()
    for (id in local.keys + remote.keys) {
        val l = local[id]
        val ref = remote[id]
        // A tracker game with no status of ours (e.g. on a custom list) counts as backlog.
        val r = ref?.let { it.status ?: GameLibraryStatus.BACKLOG }
        when {
            l != null && l !in supported -> Unit
            r != null && r !in supported -> Unit
            ref != null && r != null && r == l -> agreed[id] = SyncedGame(ref.uid, r)
            else -> when (val decision = decide(l, r, base[id])) {
                null -> removed += id
                else -> changes += SyncChange(id, ref?.uid, l, r, decision.winner)
            }
        }
    }
    return SyncPlan(changes, agreed, base.keys - local.keys - remote.keys, removed)
}

private enum class Decision(val winner: SyncSide?) { PULL(SyncSide.REMOTE), PUSH(SyncSide.LOCAL), CONFLICT(null) }

/** How [planSync] settles a game whose two sides differ; null = leave it alone (removed on one side since [synced]). */
private fun decide(local: GameLibraryStatus?, remote: GameLibraryStatus?, synced: SyncedGame?): Decision? = when {
    local == null -> Decision.PULL.takeIf { synced == null }
    remote == null -> Decision.PUSH.takeIf { synced == null }
    local == synced?.status -> Decision.PULL
    remote == synced?.status -> Decision.PUSH
    else -> Decision.CONFLICT
}

/**
 * One tracker ref per IGDB game. A game can have several tracker rows (Backloggery keeps one per platform): the
 * lowest uid wins, so the plan and what is recorded after it always agree on the same row. A game owned on its own wins
 * over the same one in a bundle, whose play time is only an estimate.
 */
internal fun List<Pair<Int, ExternalGameRef>>.onePerGame(): Map<Int, ExternalGameRef> =
    groupBy({ it.first }, { it.second }).mapValues { (_, refs) ->
        refs.minWith(compareBy({ it.bundleUid != null }, { it.uid }))
    }

/** JSON array literal of the refs, for embedding in a [ServiceConnector.statusRemove] script. */
internal fun List<ExternalGameRef>.refsJson(): String =
    scriptJson.encodeToString(ListSerializer(ExternalGameRef.serializer()), this)

/**
 * The tracker rows of an unattended run: by IGDB id the ones it can act on ([remote]: synced mappings and confident
 * matches), every game any row maps to, guesses included ([onTracker]), and the rows matched only by a guess or not
 * at all ([unsure]), which wait for the user.
 */
data class ResolvedRefs(
    val remote: Map<Int, ExternalGameRef>,
    val onTracker: Set<Int>,
    val unsure: List<GameMatcher.Match>,
)

/**
 * What a tracker lacks of Gamerlogue's [entries] among the [fields] it can write, for each game it lists with a status
 * ([remote], by IGDB id): Gamerlogue's play time when higher (a play time only grows, so the higher one wins, as on
 * import) and the days the tracker has none of. The tracker keeps its status: only the metadata changes. With the
 * same rules both ways, a pushed value reads back equal and is never sent twice.
 */
fun metadataPushes(
    entries: List<LibraryEntry>,
    remote: Map<Int, ExternalGameRef>,
    fields: Set<MetadataField>,
): List<StatusChange> =
    entries.mapNotNull { entry ->
        val ref = remote[entry.gameId] ?: return@mapNotNull null
        val status = ref.status ?: return@mapNotNull null
        val minutes = entry.playedTime?.takeIf { MetadataField.PLAY_TIME in fields && it > (ref.playedMinutes ?: 0) }
        val start = calendarDay(entry.startDate)?.takeIf { MetadataField.START_DATE in fields && ref.startDate == null }
        val end = calendarDay(entry.endDate)?.takeIf { MetadataField.END_DATE in fields && ref.endDate == null }
        if (minutes == null && start == null && end == null) return@mapNotNull null
        StatusChange(entry.gameId, ref.name, ref.uid, status, status, playedMinutes = minutes, startDate = start, endDate = end)
    }

/** The [StatusChange]s folded to one per game, so each is written once: a status change keeps its statuses and
 *  takes the completion and metadata the game's other changes carry. */
internal fun List<StatusChange>.mergedByGame(): List<StatusChange> = groupBy { it.gameId }.values.map { changes ->
    (changes.firstOrNull { it.from != it.to } ?: changes.first()).copy(
        completion = changes.firstNotNullOfOrNull { it.completion },
        playedMinutes = changes.firstNotNullOfOrNull { it.playedMinutes },
        startDate = changes.firstNotNullOfOrNull { it.startDate },
        endDate = changes.firstNotNullOfOrNull { it.endDate },
    )
}

/** JSON array literal of the changes, for embedding in a [ServiceConnector.statusWrite] script. */
internal fun List<StatusChange>.jsonArray(): String =
    scriptJson.encodeToString(ListSerializer(StatusChange.serializer()), this)

/** JSON array literal of the reviews, for embedding in a [ServiceConnector.reviewWrite] script. */
internal fun List<ReviewChange>.reviewsJson(): String =
    scriptJson.encodeToString(ListSerializer(ReviewChange.serializer()), this)

// Defaults are encoded too: the scripts read every field, and an omitted default (e.g. an empty
// `platformIds`) would reach them as `undefined` instead of an empty list.
private val scriptJson = Json { encodeDefaults = true }

/**
 * Tracker library sync: the plan/apply steps shared by the automatic run and the preview, plus the
 * persisted state per service — the last-synced status of each game, which doubles as the confirmed tracker
 * uid → IGDB id mapping (so later syncs don't re-ask for name-matched games) — and the outgoing changes
 * handed from the preview screen to the WebView that writes them.
 */
@Suppress("TooManyFunctions")
@Single
class TrackerSync(
    storage: SyncStorage,
    private val matcher: GameMatcher,
    private val librarySync: LibrarySync,
) {
    private val store = storage.dataStore(
        name = "library-sync",
        serializer = MapSerializer(
            ExternalService.serializer(),
            MapSerializer(Int.serializer(), SyncedGame.serializer()),
        ),
        default = emptyMap(),
    )

    /** The state of the last sync with [service], by IGDB id; empty before the first one. */
    @Suppress("RedundantSuspendModifier") // False positive: detekt has no serialization plugin, `data` resolves wrong.
    suspend fun base(service: ExternalService): Map<Int, SyncedGame> = store.data.first()[service].orEmpty()

    /** Merge [games] into the stored state of [service]. */
    suspend fun record(service: ExternalService, games: Map<Int, SyncedGame>) {
        if (games.isEmpty()) return
        store.updateData { it + (service to it[service].orEmpty() + games) }
    }

    /** Merge a store's [refs] (by IGDB id) as seen by a library sync. A store has no status: they're held as backlog. */
    suspend fun recordOwned(service: ExternalService, refs: Map<Int, ExternalGameRef>) =
        record(service, refs.mapValues { (_, ref) -> SyncedGame(ref.uid, GameLibraryStatus.BACKLOG) })

    /** Drop [ids] from the stored state of [service]. */
    suspend fun prune(service: ExternalService, ids: Set<Int>) {
        if (ids.isEmpty()) return
        store.updateData { it + (service to it[service].orEmpty() - ids) }
    }

    /** The IGDB id each game of [service] was synced as, by uid, as it changes. */
    fun matches(service: ExternalService): Flow<Map<String, Int>> = store.data.map { state ->
        state[service].orEmpty().entries.filter { it.value.uid.isNotEmpty() }.associate { (id, game) -> game.uid to id }
    }

    /**
     * Forget which game [service]'s [uid] was synced as, so the next sync matches it again. A tracker keeps the game
     * itself in the state, with no uid: it then counts as removed from the tracker, and is neither added there nor
     * deleted here without asking.
     */
    suspend fun unlink(service: ExternalService, uid: String) {
        store.updateData { state ->
            val games = state[service].orEmpty()
            val unlinked = if (service.category == ServiceCategory.TRACKER) {
                games.mapValues { (_, game) -> if (game.uid == uid) game.copy(uid = "") else game }
            } else {
                games.filterValues { it.uid != uid }
            }
            state + (service to unlinked)
        }
    }

    /** The completion sync that goes with the status sync, on the same storage. */
    val completions = CompletionSync(storage, librarySync)

    suspend fun forget(service: ExternalService) {
        store.updateData { it - service }
        completions.forget(service)
    }

    /** IGDB games identified by tracker metadata or the last sync, by tracker uid; metadata takes precedence. */
    suspend fun knownGames(service: ExternalService, refs: List<ExternalGameRef>): Map<String, Game> {
        val stored = base(service).entries.associate { (id, g) -> g.uid to id }
        val idByUid = refs.mapNotNull { ref ->
            (ref.gameId?.takeIf { it > 0 } ?: stored[ref.uid])?.let { ref.uid to it }
        }.toMap()
        val ids = refs.mapNotNull { idByUid[it.uid] }
        val games = matcher.gamesByIds(ids).associateBy { it.id.toInt() }
        return refs.mapNotNull { ref -> idByUid[ref.uid]?.let(games::get)?.let { ref.uid to it } }.toMap()
    }

    /** The tracker [refs] sorted for an unattended run ([ResolvedRefs]): a name guess is never acted on without the
     *  user confirming it. */
    suspend fun resolve(connector: ServiceConnector, refs: List<ExternalGameRef>): ResolvedRefs {
        val known = knownGames(connector.service, refs)
        val matches = matcher.match(connector, refs.filter { it.uid !in known })
        val matched = matches.filter { it.confident }
            .mapNotNull { m -> m.game?.let { it.baseGameId to m.ref.copy(gameId = it.id.toInt()) } }
        val knownRemote = refs.mapNotNull { ref -> known[ref.uid]?.let { it.baseGameId to ref.copy(gameId = it.id.toInt()) } }
        val remote = (knownRemote + matched).onePerGame()
        val onTracker = remote.keys + matches.mapNotNull { it.game?.baseGameId }
        return ResolvedRefs(remote, onTracker, matches.filterNot { it.confident })
    }

    /**
     * Plan a library sync with the tracker. The Gamerlogue wishlist (backlog, not owned) belongs to the
     * wishlist sync, so it isn't pushed here — except games already synced with this tracker, which came from
     * its library and must keep following it. [remote] only holds the tracker rows whose match is confirmed;
     * [onTracker] is every game any tracker row maps to, confirmed or not: such a game is on the tracker already,
     * so it's never added there, nor forgotten.
     */
    suspend fun plan(
        connector: ServiceConnector,
        remote: Map<Int, ExternalGameRef>,
        snapshot: List<LibraryEntry>? = null,
        onTracker: Set<Int> = emptySet(),
    ): SyncPlan {
        val base = base(connector.service)
        val local = (snapshot ?: librarySync.allEntries())
            .filterNot { it.status == GameLibraryStatus.BACKLOG && !it.owned && it.gameId !in base }
            .associate { it.gameId to it.status }
        val plan = planSync(local, remote, base, connector.syncStatuses)
        // A change with no remote status is an addition to the tracker. A tracker that can't add games only gets
        // status updates for the ones it already has.
        return plan.copy(
            changes = plan.changes.filter {
                // A tracker only pulled from takes nothing: what changed here stays here.
                (it.winner != SyncSide.LOCAL || connector.statusWrite != null) &&
                    (it.remote != null || (connector.canAddGames && it.gameId !in onTracker))
            },
            forgotten = plan.forgotten - onTracker,
            // A game on the tracker under an unconfirmed row isn't removed from it.
            removedOnOneSide = plan.removedOnOneSide - (onTracker - remote.keys),
        )
    }

    /** Apply the tracker side of [changes] to Gamerlogue and record them. Recorded only when every save
     *  succeeded: an unrecorded change is simply planned again next time, as is one whose game IGDB didn't
     *  return. Returns how many were saved. */
    suspend fun pull(
        service: ExternalService,
        changes: List<SyncChange>,
        snapshot: MutableList<LibraryEntry>? = null,
        remote: Map<Int, ExternalGameRef> = emptyMap(),
        onSaved: SaveProgress = NO_PROGRESS,
    ): Int {
        val pulled = changes.mapNotNull { c -> c.remote?.let { r -> c.uid?.let { c.gameId to SyncedGame(it, r) } } }.toMap()
        // The game to fetch for a change: the edition the tracker row was matched to, else the base game itself.
        val requested = pulled.keys.associateWith { remote[it]?.gameId ?: it }
        val gameById = matcher.gamesByIds(requested.values.toList()).associateBy { it.id.toInt() }
        val resolved = requested.mapNotNull { (key, id) -> gameById[id]?.let { key to it } }
        val saved = librarySync.applyStatuses(
            resolved.map { (key, game) -> game to pulled.getValue(key).status },
            snapshot,
            onSaved,
        )
        if (saved == resolved.size) record(service, resolved.associate { (key, _) -> key to pulled.getValue(key) })
        return saved
    }

    /**
     * The Gamerlogue side of [changes] as tracker writes, named from IGDB (trackers search new games by name).
     * A game's platforms are the user's own, or else the game's only platform — what the trackers' own add
     * forms default to; a multi-platform game the user set none for gets none, and isn't added there.
     */
    suspend fun outgoing(changes: List<SyncChange>, snapshot: List<LibraryEntry>? = null): List<StatusChange> {
        val pushed = changes.mapNotNull { c -> c.local?.let { c to it } }
        val games = matcher.gamesByIds(pushed.map { it.first.gameId }).associateBy { it.id.toInt() }
        // platformsIds throws on an entry that never had it set (see quickDraft): treat that as empty.
        val entries = (snapshot ?: librarySync.allEntries()).associateBy { it.gameId }
        return pushed.map { (c, to) ->
            val game = games[c.gameId]
            val entry = entries[c.gameId]
            val platforms = runCatching { entry?.platformsIds }.getOrNull().orEmpty()
                .ifEmpty { listOfNotNull(game?.platforms?.singleOrNull()?.id?.toInt()) }
            StatusChange(
                c.gameId,
                game?.name.orEmpty(),
                c.uid,
                c.remote,
                to,
                platforms,
                platformNames = game?.platformNames.orEmpty(),
                owned = entry?.owned == true,
                completion = entry?.completionStatus?.takeIf { to == GameLibraryStatus.COMPLETED },
            )
        }
    }

    /** Record what a [ServiceConnector.statusWrite] reported as written: each ref's uid + the status sent. */
    suspend fun recordWritten(service: ExternalService, sent: List<StatusChange>, written: List<ExternalGameRef>) {
        val statusOf = sent.associate { it.gameId to it.to }
        record(
            service,
            written.mapNotNull { ref -> ref.gameId?.let { id -> statusOf[id]?.let { id to SyncedGame(ref.uid, it) } } }.toMap(),
        )
    }

    /** Tracker writes of a reviewed sync, from the preview screen to the WebView that runs them. */
    val pendingWrites = mutableMapOf<ExternalService, List<StatusChange>>()
}
