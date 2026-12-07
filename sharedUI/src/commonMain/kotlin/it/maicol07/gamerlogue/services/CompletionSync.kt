package it.maicol07.gamerlogue.services

import it.maicol07.gamerlogue.data.LibraryEntry
import it.maicol07.gamerlogue.data.LibraryEntrySchema.CompletionStatus
import it.maicol07.gamerlogue.ui.views.library.GameLibraryStatus
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer

/** [completion] as a tracker storing only [levels] keeps it: the highest of them up to it, else the lowest. */
fun storedCompletion(completion: CompletionStatus, levels: Set<CompletionStatus>): CompletionStatus =
    levels.filter { it <= completion }.maxOrNull() ?: levels.minOrNull() ?: completion

/** A completed game's completion at the last sync with a tracker: Gamerlogue's ([local], null for none) and the tracker's. */
@Serializable
data class SyncedCompletion(val local: CompletionStatus?, val remote: CompletionStatus)

/** One completed game whose completion the sync changes: the [winner] side's value is copied onto the other. */
data class CompletionChange(
    val gameId: Int,
    val uid: String,
    val name: String,
    val local: CompletionStatus?,
    val remote: CompletionStatus,
    val winner: SyncSide,
)

/** The [changes] to make and the games whose completion already [agreed], recorded as the new baseline. */
data class CompletionPlan(val changes: List<CompletionChange>, val agreed: Map<Int, SyncedCompletion>)

/**
 * Three-way plan of the completion of the games completed on both sides: [local] holds Gamerlogue's completed games
 * (by IGDB id), [remote] the tracker refs, [base] the state of the last sync. A tracker keeps only its [levels], so the
 * sides agree once Gamerlogue's level is stored as the tracker's ([storedCompletion]). The side that changed since the
 * last sync wins; both changed, or no earlier sync to tell, the higher level wins, since a completion mostly grows.
 * A completion cleared in Gamerlogue isn't propagated, a missing one is filled. A tracker only pulled from
 * ([canWrite] false) is never written.
 */
fun planCompletionSync(
    local: Map<Int, CompletionStatus?>,
    remote: Map<Int, ExternalGameRef>,
    base: Map<Int, SyncedCompletion>,
    levels: Set<CompletionStatus>,
    canWrite: Boolean,
): CompletionPlan {
    val changes = mutableListOf<CompletionChange>()
    val agreed = mutableMapOf<Int, SyncedCompletion>()
    for ((id, ref) in remote) {
        val r = ref.completion?.takeIf { id in local && ref.status == GameLibraryStatus.COMPLETED } ?: continue
        val l = local.getValue(id)
        val synced = base[id]
        if (l?.let { storedCompletion(it, levels) } == r) {
            if (synced != SyncedCompletion(l, r)) agreed[id] = SyncedCompletion(l, r)
        } else {
            completionWinner(l?.let { storedCompletion(it, levels) }, r, l, synced)
                ?.takeIf { it == SyncSide.REMOTE || canWrite }
                ?.let { changes += CompletionChange(id, ref.uid, ref.name, l, r, it) }
        }
    }
    return CompletionPlan(changes, agreed)
}

/** The side whose completion wins when Gamerlogue's level [l] ([stored] as the tracker would) and the tracker's [r]
 *  differ, against the [synced] baseline; null to leave the game alone. */
private fun completionWinner(stored: CompletionStatus?, r: CompletionStatus, l: CompletionStatus?, synced: SyncedCompletion?): SyncSide? {
    val lChanged = synced == null || l != synced.local
    val rChanged = synced == null || r != synced.remote
    return when {
        stored == null -> SyncSide.REMOTE.takeIf { rChanged }
        lChanged && rChanged -> if (stored > r) SyncSide.LOCAL else SyncSide.REMOTE
        lChanged -> SyncSide.LOCAL
        rChanged -> SyncSide.REMOTE
        else -> null
    }
}

/**
 * Completion sync with the trackers that store completion levels ([ServiceConnector.syncCompletions]), alongside the
 * status sync of their library: pulls are saved here, pushes go out as [StatusChange]s through the tracker's status
 * write. Keeps each tracker's baseline ([SyncedCompletion]) by IGDB id; part of [TrackerSync].
 */
class CompletionSync(storage: SyncStorage, private val librarySync: LibrarySync) {
    private val store = storage.dataStore(
        name = "completion-sync",
        serializer = MapSerializer(
            ExternalService.serializer(),
            MapSerializer(Int.serializer(), SyncedCompletion.serializer()),
        ),
        default = emptyMap(),
    )

    @Suppress("RedundantSuspendModifier") // False positive: detekt has no serialization plugin, `data` resolves wrong.
    private suspend fun base(service: ExternalService): Map<Int, SyncedCompletion> = store.data.first()[service].orEmpty()

    private suspend fun record(service: ExternalService, games: Map<Int, SyncedCompletion>) {
        if (games.isEmpty()) return
        store.updateData { it + (service to it[service].orEmpty() + games) }
    }

    suspend fun forget(service: ExternalService) {
        store.updateData { it - service }
    }

    /**
     * Plans the completion of [remote] (tracker refs by IGDB id) against the [entries], saves and records the pulls,
     * and returns the pushes for the tracker's status write, recorded once written ([recordWritten]).
     */
    suspend fun sync(
        connector: ServiceConnector,
        remote: Map<Int, ExternalGameRef>,
        entries: MutableList<LibraryEntry>,
    ): List<StatusChange> {
        val levels = connector.syncCompletions
        if (levels.isEmpty()) return emptyList()
        val service = connector.service
        val local = entries.filter { it.status == GameLibraryStatus.COMPLETED }.associate { it.gameId to it.completionStatus }
        val plan = planCompletionSync(local, remote, base(service), levels, connector.statusWrite != null)
        record(service, plan.agreed)
        val (pulls, pushes) = plan.changes.partition { it.winner == SyncSide.REMOTE }
        val pulled = librarySync.applyCompletions(pulls.associate { it.gameId to it.remote }, entries)
        record(service, pulls.filter { it.gameId in pulled }.associate { it.gameId to SyncedCompletion(it.remote, it.remote) })
        // The status stays: only the completion of a game already on the tracker changes.
        val done = GameLibraryStatus.COMPLETED
        return pushes.map { StatusChange(it.gameId, it.name, it.uid, done, done, completion = it.local) }
    }

    /** Records the completion of the [sent] changes the tracker of [connector] confirmed [written]. */
    suspend fun recordWritten(connector: ServiceConnector, sent: List<StatusChange>, written: List<ExternalGameRef>) {
        val levels = connector.syncCompletions
        if (levels.isEmpty()) return
        val done = written.mapNotNullTo(mutableSetOf()) { it.gameId }
        record(
            connector.service,
            sent.filter { it.gameId in done && it.to == GameLibraryStatus.COMPLETED }
                .mapNotNull { c -> c.completion?.let { c.gameId to SyncedCompletion(it, storedCompletion(it, levels)) } }
                .toMap(),
        )
    }
}
