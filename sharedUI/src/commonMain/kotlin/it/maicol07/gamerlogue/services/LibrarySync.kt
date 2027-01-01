package it.maicol07.gamerlogue.services

import at.released.igdbclient.model.Game
import co.touchlab.kermit.Logger
import com.github.michaelbull.result.get
import com.github.michaelbull.result.getError
import it.maicol07.gamerlogue.core.AppPreferences
import it.maicol07.gamerlogue.core.ExceptionReporter
import it.maicol07.gamerlogue.core.LibraryChange
import it.maicol07.gamerlogue.core.LibraryChanges
import it.maicol07.gamerlogue.core.safeRequest
import it.maicol07.gamerlogue.data.GameLibraryStatus
import it.maicol07.gamerlogue.data.LibraryEntry
import it.maicol07.gamerlogue.data.LibraryEntrySchema.CompletionStatus
import it.maicol07.gamerlogue.data.MAX_RATING
import it.maicol07.gamerlogue.data.ProfileApi
import it.maicol07.gamerlogue.extensions.allPages
import it.maicol07.gamerlogue.extensions.currentUserEntries
import it.maicol07.gamerlogue.extensions.detachedCopy
import it.maicol07.gamerlogue.extensions.igdb.baseGameId
import it.maicol07.gamerlogue.extensions.igdb.platformNames
import it.maicol07.gamerlogue.extensions.quickDraft
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.SetSerializer
import kotlinx.serialization.builtins.serializer
import org.koin.core.annotation.Single
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** Called after each save of a batch with how many are done of the batch's total (failed saves count as done). */
typealias SaveProgress = (done: Int, total: Int) -> Unit

/** A [SaveProgress] nobody follows: the unattended flows. */
val NO_PROGRESS: SaveProgress = { _, _ -> }

/** The user's library could not be loaded. Never read it as an empty library: writing against one duplicates entries. */
class LibraryLoadException(message: String) : IllegalStateException(message)

/**
 * The wishlist baseline after a sync: the [previous] games still on one side (one missing from a side was removed
 * there, so the other side keeps it out of the merge) plus the ones now on both the store [wishlist] and in the [library].
 */
internal fun nextWishlistBase(previous: Set<Int>, wishlist: Set<Int>, library: Set<Int>): Set<Int> =
    (previous + (wishlist intersect library)) intersect (wishlist + library)

/**
 * The platforms the store wishlist's [games] add to the [entries] wanted elsewhere only (by IGDB id): being on that
 * wishlist, they are wanted there too. Not the [placed] ones: wanted there at a past sync, it's the user who took that
 * platform off since.
 */
internal fun wantedPlatformAdditions(
    connector: ServiceConnector,
    games: List<Game>,
    entries: List<LibraryEntry>,
    placed: Set<Int>,
    platformsOf: (Game) -> List<Int>,
): Map<Int, List<Int>> {
    val wished = entries.filter { it.isWished }.associateBy { it.gameId }
    return games.mapNotNull { game ->
        val entry = wished[game.baseGameId]?.takeIf { it.gameId !in placed } ?: return@mapNotNull null
        (entry.gameId to entry.chosenPlatforms + platformsOf(game)).takeUnless { connector.wants(game, entry.chosenPlatforms) }
    }.toMap()
}

/** Whether the entry belongs on a wishlist: an owned game isn't "wished for". */
private val LibraryEntry.isWished: Boolean get() = status == GameLibraryStatus.BACKLOG && !owned

/** `platformsIds`, which throws on an entry that never had it set: that is none chosen. */
private val LibraryEntry.chosenPlatforms: List<Int>
    get() = runCatching { platformsIds }.getOrDefault(emptyList())

/**
 * The entries that take a service review: each one with no review of its own whose game's [refs] entry (by IGDB id)
 * carries a rating or a text. A review written in Gamerlogue is never replaced: reviews are only imported.
 */
internal fun reviewImports(
    entries: List<LibraryEntry>,
    refs: Map<Int, ExternalGameRef>,
): List<Pair<LibraryEntry, ExternalGameRef>> =
    entries.filterNot { it.hasReview }.mapNotNull { entry ->
        refs[entry.gameId]?.takeIf { it.rating in 0..MAX_RATING || !it.review.isNullOrBlank() }?.let { entry to it }
    }

/** The games [metadataImports] needs to resolve platforms: those of the entries with no platform of their own
 *  whose service ref names one. Fetching only these keeps a sync from loading the whole library from IGDB. */
internal fun platformLookups(entries: List<LibraryEntry>, refs: Map<Int, ExternalGameRef>): List<Int> =
    entries.filter { entry ->
        val ref = refs[entry.gameId]
        ref != null && (ref.platformIds.isNotEmpty() || ref.platformNames.isNotEmpty()) &&
            runCatching { entry.platformsIds }.getOrDefault(emptyList()).isEmpty()
    }.map { it.gameId }

/** What a service ref adds to an entry: see [metadataImports]. */
data class EntryMetadata(
    val playedMinutes: Int? = null,
    val completion: CompletionStatus? = null,
    val startDate: String? = null,
    val endDate: String? = null,
    val platformIds: List<Int> = emptyList(),
    val addedAt: String? = null,
    val serviceUpdatedAt: String? = null,
)

/** A service date — a plain `yyyy-MM-dd` day (midnight UTC) or an ISO-8601 instant — as an instant, null if neither. */
internal fun serviceInstant(value: String): Instant? = runCatching { Instant.parse(value) }
    .recoverCatching { LocalDate.parse(value).atStartOfDayIn(TimeZone.UTC) }.getOrNull()

/** [candidate] when the entry should take it over its [current] value, by [wins]; null when it shouldn't. */
private inline fun pickDate(candidate: String?, current: String?, wins: (Instant, Instant) -> Boolean): String? {
    val value = candidate?.let(::serviceInstant) ?: return null
    val stored = current?.let(::serviceInstant) ?: return candidate
    return candidate.takeIf { wins(value, stored) }
}

/** The earliest of the two: several services may hold the same game, and the first sighting is when it was added. */
internal fun earlierDate(candidate: String?, current: String?): String? =
    pickDate(candidate, current) { value, stored -> value < stored }

/** The latest of the two: a service change is news only when it comes after the one already recorded. The server
 *  keeps whole seconds, so comparing the milliseconds would send the same date again at every sync. */
internal fun laterDate(candidate: String?, current: String?): String? =
    pickDate(candidate, current) { value, stored -> value.epochSeconds > stored.epochSeconds }

/**
 * What each of the [entries] would gain from its game's [refs] entry (by IGDB id): a play time higher than its own
 * (a service's play time only grows, so the higher one wins whatever the status), its [completions] entry, and the
 * dates and platforms ([resolvePlatformIds] against the game in [games]) it has none of — a value set in Gamerlogue
 * is never replaced. The collection dates are merged across services instead: the earliest `added_at`
 * ([earlierDate]) and the latest `service_updated_at` ([laterDate]) win. Entries that would gain nothing are left out.
 */
internal fun metadataImports(
    entries: List<LibraryEntry>,
    refs: Map<Int, ExternalGameRef>,
    games: Map<Int, Game>,
    completions: Map<Int, CompletionStatus>,
): Map<Int, EntryMetadata> = entries.mapNotNull { entry ->
    val ref = refs[entry.gameId] ?: return@mapNotNull null
    // platformsIds throws on an entry that never had it set (see quickDraft): treat that as empty.
    val platforms = runCatching { entry.platformsIds }.getOrDefault(emptyList())
    val metadata = EntryMetadata(
        playedMinutes = ref.playedMinutes?.takeIf { it > (entry.playedTime ?: 0) },
        completion = completions[entry.gameId],
        startDate = ref.startDate?.takeIf { entry.startDate == null },
        endDate = ref.endDate?.takeIf { entry.endDate == null },
        platformIds = games[entry.gameId]?.takeIf { platforms.isEmpty() }?.let { resolvePlatformIds(ref, it) }.orEmpty(),
        addedAt = earlierDate(ref.addedDate, entry.addedAt),
        serviceUpdatedAt = laterDate(ref.updatedDate, entry.serviceUpdatedAt),
    )
    (entry.gameId to metadata).takeUnless { metadata == EntryMetadata() }
}.toMap()

/** The status a new entry of each game the service reports play time for starts with (by IGDB id): PLAYING when it was
 *  last played no earlier than [since], else PAUSED, also when the service doesn't tell when. */
internal fun playedStatuses(refs: Map<Int, ExternalGameRef>, since: Instant): Map<Int, GameLibraryStatus> =
    refs.filterValues { (it.playedMinutes ?: 0) > 0 }.mapValues { (_, ref) ->
        val recent = ref.lastPlayedAt?.let { Instant.fromEpochSeconds(it) >= since } == true
        if (recent) GameLibraryStatus.PLAYING else GameLibraryStatus.PAUSED
    }

/** The service completion of each completed one of the [entries] with none, from its game's [refs] entry (by IGDB id). */
internal fun completionImports(entries: List<LibraryEntry>, refs: Map<Int, ExternalGameRef>): Map<Int, CompletionStatus> =
    entries.filter { it.status == GameLibraryStatus.COMPLETED && it.completionStatus == null }.mapNotNull { entry ->
        refs[entry.gameId]?.completion?.let { entry.gameId to it }
    }.toMap()

/** The persisted wishlist baseline of each service (see [nextWishlistBase]). */
@Single
class WishlistSyncState(storage: SyncStorage) {
    private val store = storage.dataStore(
        name = "wishlist-sync",
        serializer = MapSerializer(ExternalService.serializer(), SetSerializer(Int.serializer())),
        default = emptyMap(),
    )

    private val placedStore = storage.dataStore(
        name = "wishlist-placed",
        serializer = MapSerializer(ExternalService.serializer(), SetSerializer(Int.serializer())),
        default = emptyMap(),
    )

    /** IGDB ids on the [service] wishlist that were wanted there at a past sync (see [ServiceConnector.wants]). */
    @Suppress("RedundantSuspendModifier") // As in [base].
    suspend fun placed(service: ExternalService): Set<Int> = placedStore.data.first()[service].orEmpty()

    /** IGDB ids on both the [service] wishlist and in the library at a past wishlist sync, and still on one side. */
    @Suppress("RedundantSuspendModifier") // False positive: detekt has no serialization plugin, `data` resolves wrong.
    suspend fun base(service: ExternalService): Set<Int> = store.data.first()[service].orEmpty()

    /** Record the baselines of [service] after a sync that saw [wishlist] on the store, [entries] locally and the
     *  [wished] ones among them. A game not wanted there and gone from the store is forgotten: wanted again, it is sent. */
    suspend fun record(
        service: ExternalService,
        wishlist: Set<Int>,
        entries: List<LibraryEntry>,
        wished: List<LibrarySync.OutgoingGame>,
    ) {
        val (wanted, unwanted) = wished.partition { it.wanted }
        val library = entries.mapTo(mutableSetOf()) { it.gameId } - unwanted.mapTo(mutableSetOf()) { it.gameId }
        val wantedIds = wanted.mapTo(mutableSetOf()) { it.gameId }
        placedStore.updateData { it + (service to (it[service].orEmpty() + wantedIds intersect wishlist)) }
        store.updateData { it + (service to nextWishlistBase(it[service].orEmpty(), wishlist, library)) }
    }

    /** Count [ids] as synced with [service], so the merge doesn't add them back on the side they're missing from. */
    suspend fun keep(service: ExternalService, ids: Set<Int>) {
        store.updateData { it + (service to it[service].orEmpty() + ids) }
    }

    suspend fun forget(service: ExternalService) {
        store.updateData { it - service }
        placedStore.updateData { it - service }
    }
}

/**
 * Writes Gamerlogue [LibraryEntry]s from data read off an external store, reusing the JSON:API CRUD.
 *
 * Two flows: [importOwned] (store → Gamerlogue, one-way, after the user confirms the mapping preview)
 * and [pullWishlist] (bidirectional additive merge; wishlist ≡ [GameLibraryStatus.BACKLOG]; a game removed on one
 * side since the last sync isn't added back there, see [WishlistSyncState]).
 */
// The imports, the wishlist merge and the review saves share the library's load and save path.
@Suppress("TooManyFunctions")
@Single
class LibrarySync(
    private val matcher: GameMatcher,
    private val exceptionReporter: ExceptionReporter,
    private val libraryChanges: LibraryChanges,
    private val profileApi: ProfileApi,
    val wishlistState: WishlistSyncState,
    private val preferences: AppPreferences,
) {
    /** Entries imported by the reviewed wishlist flow before its outgoing WebView step. */
    val pendingWishlistImports: MutableMap<ExternalService, WishlistResult> = mutableMapOf()

    private companion object {
        /** Parallel save requests during an import. */
        const val MAX_CONCURRENT_SAVES = 4
    }

    /** [added] = entries created in Gamerlogue or given the store's platforms, [addedGames] their games; [toPush] = backlog games to add to the store
     *  wishlist; [removedOnOneSide] = games removed on one side since the last sync and left on the other. */
    data class WishlistResult(
        val added: Int,
        val toPush: List<OutgoingGame>,
        val removedOnOneSide: Int,
        val addedGames: List<Game> = emptyList(),
        /** The store games matched only by a guess or not at all: left out, waiting for the user. */
        val unsure: List<GameMatcher.Match> = emptyList(),
        /** The games removed from the library since a past sync, or no longer wanted on the store's platforms, and still
         *  on the store wishlist, by IGDB id. */
        val removedHere: Map<Int, ExternalGameRef> = emptyMap(),
    )

    /** A Gamerlogue backlog game about to be pushed to a store wishlist (for the outgoing preview).
     *  [onPlatform] is false when the game doesn't release on the store's platform family (shown in a
     *  separate, non-pushable section); pushable rows need both [onPlatform] and a non-null [storeUrl] —
     *  except for by-name, by-id and full-game writes. Those need [matchesPublisher]
     *  ([ServiceConnector.matchesPublisher]) to confirm the game belongs on the target service. */
    data class OutgoingGame(
        val gameId: Int,
        val uid: String,
        val name: String,
        val coverImageId: String?,
        val storeUrl: String?,
        val onPlatform: Boolean = true,
        /** Already on the store wishlist — shown in the preview but disabled/deselected, not pushed. */
        val alreadyOnWishlist: Boolean = false,
        /** Removed from the store wishlist since the last sync — shown in the preview, but not preselected. */
        val removedFromStore: Boolean = false,
        val matchesPublisher: Boolean = true,
        /** Whether the platforms chosen in the library include the store's ([ServiceConnector.wants]); never pushed if not. */
        val wanted: Boolean = true,
        val platformIds: List<Int> = emptyList(),
        val platformNames: Map<Int, List<String>> = emptyMap(),
    ) {
        /** Use a platform explicitly selected in the library, or the game's sole platform. */
        val defaultPlatformId: Int?
            get() = platformNames.filterValues { it.isNotEmpty() }.let { available ->
                platformIds.firstOrNull { it in available } ?: available.keys.singleOrNull()
            }

        /** [defaultPlatformId], else — for a game with no platform in the library — the first of the user's
         *  [preferred] platforms it releases on. */
        fun preselectedPlatformId(preferred: List<Int>): Int? = defaultPlatformId
            ?: preferred.takeIf { platformIds.isEmpty() }?.firstOrNull { platformNames[it].orEmpty().isNotEmpty() }

        companion object {
            /** The platforms of the [confirmed] games, most used first, ahead of the [previous] preference. */
            fun rankPlatforms(confirmed: List<OutgoingGame>, previous: List<Int>): List<Int> {
                val used = confirmed.mapNotNull { it.platformIds.firstOrNull() }
                    .groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { it.key }
                return used + (previous - used.toSet())
            }
        }
    }

    /** The platforms [game] is imported on from [connector]'s service: the user's default there when it releases on it. */
    fun platformsFor(connector: ServiceConnector, game: Game): List<Int> =
        connector.platformIdsFor(game, preferences.importPlatform(connector.service))

    /** Persist confirmed IGDB [games] as owned on the [connector]'s service. Existing entries keep their
     *  status/ratings and only gain `owned=true`, the service in `ownedOn` and its platforms ([platformsOf]) in
     *  `ownedPlatformsIds`; a new one gets its status from its [refs] entry ([playedStatuses]), or
     *  [AppPreferences.ownedImportStatus] when the store reports no play time, and those platforms as `platformsIds`
     *  too. Returns how many saved successfully. */
    suspend fun importOwned(
        connector: ServiceConnector,
        games: List<Game>,
        snapshot: MutableList<LibraryEntry>? = null,
        onSaved: SaveProgress = NO_PROGRESS,
        refs: Map<Int, ExternalGameRef> = emptyMap(),
        platformsOf: (Game) -> List<Int> = { platformsFor(connector, it) },
    ): Int {
        val entries = snapshot ?: allEntries().toMutableList()
        val existing = entries.associateBy { it.gameId }
        val unplayedStatus = preferences.ownedImportStatus.value
        val played = playedStatuses(refs, since = Clock.System.now() - preferences.recentlyPlayedDays.value.days)
        return persistEach(games, entries, onSaved) { game ->
            val platforms = platformsOf(game)
            LibraryEntry.quickDraft(
                game,
                existing[game.baseGameId]?.status ?: played[game.baseGameId] ?: unplayedStatus,
                existing = existing[game.baseGameId]?.detachedCopy(::LibraryEntry),
                platformsIds = platforms,
            ).apply {
                owned = true
                ownedOn = (ownedOn + connector.service.name).distinct()
                ownedPlatformsIds = (ownedPlatformsIds + platforms).distinct()
            }
        }.size
    }

    /** Persist confirmed wishlisted [games] as BACKLOG (owned=false), skipping games already tracked.
     *  [platformsOf] gives the `platformsIds` of the new entries. Returns how many entries
     *  were created: an existing entry that only gains an edition isn't counted. */
    suspend fun importWishlist(
        connector: ServiceConnector,
        games: List<Game>,
        snapshot: MutableList<LibraryEntry>? = null,
        onSaved: SaveProgress = NO_PROGRESS,
        platformsOf: (Game) -> List<Int> = { platformsFor(connector, it) },
    ): Int {
        val entries = snapshot ?: allEntries().toMutableList()
        val existing = entries.associateBy { it.gameId }
        val missing = games.filter { game ->
            val entry = existing[game.baseGameId]
            entry == null || (
                game.version_parent != null &&
                    game.id.toInt() !in runCatching { entry.editionsIds }.getOrDefault(emptyList())
                )
        }
        return persistEach(missing, entries, onSaved) { game ->
            val entry = existing[game.baseGameId]
            val owned = entry?.owned ?: false
            LibraryEntry.quickDraft(
                game,
                entry?.status ?: GameLibraryStatus.BACKLOG,
                existing = entry?.detachedCopy(::LibraryEntry),
                platformsIds = platformsOf(game),
            ).apply { this.owned = owned }
        }.count { it.gameId !in existing }
    }

    /** Give the entries of the store wishlist's [games] its platforms (see [wantedPlatformAdditions]); returns the ids saved. */
    suspend fun addWantedPlatforms(connector: ServiceConnector, games: List<Game>, entries: MutableList<LibraryEntry>): Set<Int> {
        val placed = wishlistState.placed(connector.service)
        val additions = wantedPlatformAdditions(connector, games, entries, placed) { platformsFor(connector, it) }
        return saveChanges(entries, additions, NO_PROGRESS) { platformsIds = it }
    }

    /** Set each game's status: existing entries are updated in place (keeping `owned`), missing ones are
     *  created as not owned. Returns how many saved successfully. */
    suspend fun applyStatuses(
        games: List<Pair<Game, GameLibraryStatus>>,
        snapshot: MutableList<LibraryEntry>? = null,
        onSaved: SaveProgress = NO_PROGRESS,
    ): Int {
        val entries = snapshot ?: allEntries().toMutableList()
        val existing = entries.associateBy { it.gameId }
        val statusOf = games.associate { (game, status) -> game.id to status }
        return persistEach(games.map { it.first }, entries, onSaved) { game ->
            val entry = existing[game.baseGameId]
            val owned = entry?.owned ?: false
            LibraryEntry.quickDraft(game, statusOf.getValue(game.id), existing = entry?.detachedCopy(::LibraryEntry))
                .apply { this.owned = owned }
        }.size
    }

    /** Give the [entries] with no review the rating and text of their game's service ref in [refs] (by IGDB id; see
     *  [reviewImports]). Returns how many saved successfully. */
    suspend fun importReviews(
        refs: Map<Int, ExternalGameRef>,
        entries: MutableList<LibraryEntry>,
        onSaved: SaveProgress = NO_PROGRESS,
    ): Int =
        saveChanges(entries, reviewImports(entries, refs).associate { (entry, ref) -> entry.gameId to ref }, onSaved) { ref ->
            ref.rating?.takeIf { it in 0..MAX_RATING }?.let { rating = it }
            ref.review?.takeIf { it.isNotBlank() }?.let { review = it }
        }.size

    /** Copy onto the [entries] what their game's service ref in [refs] adds (by IGDB id; see [metadataImports]), in
     *  one save each. [completions] is the completion decided for each game: the sync settles it against its own
     *  baseline, an import takes [completionImports]. Returns how many saved successfully. */
    suspend fun importMetadata(
        refs: Map<Int, ExternalGameRef>,
        entries: MutableList<LibraryEntry>,
        games: Map<Int, Game>,
        completions: Map<Int, CompletionStatus>,
        onSaved: SaveProgress = NO_PROGRESS,
    ): Int = saveChanges(entries, metadataImports(entries, refs, games, completions), onSaved) { metadata ->
        metadata.playedMinutes?.let { playedTime = it }
        metadata.completion?.let { completionStatus = it }
        metadata.startDate?.let { startDate = it }
        metadata.endDate?.let { endDate = it }
        metadata.platformIds.takeIf { it.isNotEmpty() }?.let { platformsIds = it }
        metadata.addedAt?.let { addedAt = it }
        metadata.serviceUpdatedAt?.let { serviceUpdatedAt = it }
    }.size

    /** Set the completion of the [entries] named in [completions] (by IGDB id). Returns the ids saved. */
    suspend fun applyCompletions(completions: Map<Int, CompletionStatus>, entries: MutableList<LibraryEntry>): Set<Int> =
        saveChanges(entries, completions, NO_PROGRESS) { completionStatus = it }

    /** Replace the reviews of the [entries] named in [reviews] (by IGDB id) with those, sections included: a pulled
     *  review is a plain one. Returns the ids saved. */
    suspend fun applyReviews(reviews: Map<Int, ReviewValue>, entries: MutableList<LibraryEntry>): Set<Int> =
        saveChanges(entries, reviews, NO_PROGRESS) { value ->
            rating = value.rating
            review = value.text
            ratingDetails = null
        }

    /** Saves each of the [entries] named in [changes] with its change [apply]'d, and returns the ids saved. */
    private suspend fun <T> saveChanges(
        entries: MutableList<LibraryEntry>,
        changes: Map<Int, T>,
        onSaved: SaveProgress,
        apply: LibraryEntry.(T) -> Unit,
    ): Set<Int> {
        val batch = Uuid.random().toString()
        val journal = currentCoroutineContext()[SyncJournal]
        val targets = entries.filter { it.gameId in changes }
        // ponytail: one save at a time; fine for reviews, slow for a first import of many play times: reuse persistEach's
        // pool if that shows.
        val saved = targets.mapIndexedNotNull { i, entry ->
            exceptionReporter.safeRequest {
                entry.detachedCopy(::LibraryEntry).apply {
                    apply(changes.getValue(entry.gameId))
                    profileApi.saveImported(this, batch)
                    gameId = entry.gameId
                    journal?.entrySaved(entry, this)
                }
            }.get().also { onSaved(i + 1, targets.size) }
        }
        val ids = saved.mapTo(mutableSetOf()) { it.gameId }
        entries.removeAll { it.gameId in ids }
        entries.addAll(saved)
        if (saved.isNotEmpty()) libraryChanges.notifyChanged(LibraryChange.Unpushed(saved.associate { it.gameId to it.status }))
        return ids
    }

    /** Saves one entry per base game and returns the saved ones. */
    private suspend fun persistEach(
        games: List<Game>,
        entries: MutableList<LibraryEntry>,
        onSaved: SaveProgress,
        draft: (Game) -> LibraryEntry,
    ): List<LibraryEntry> = coroutineScope {
        // One import batch per sync: the server sums its new entries into one `library_imported` activity.
        val batch = Uuid.random().toString()
        val journal = currentCoroutineContext()[SyncJournal]
        val before = entries.associateBy { it.gameId }
        // Distinct by id: several store entries (game + demo/DLC) can map to one IGDB game; saving the
        // same gameId twice would create a duplicate / be rejected, leaving fewer entries than expected.
        val distinct = games.groupBy { it.baseGameId }
        // An import is one request per game; running them strictly one at a time makes a few hundred
        // games a few hundred serial round-trips. The semaphore keeps the backend from seeing a burst.
        val inFlight = Semaphore(MAX_CONCURRENT_SAVES)
        distinct.values.map { editions ->
            val game = editions.first()
            async {
                val result = inFlight.withPermit {
                    exceptionReporter.safeRequest {
                        val entry = draft(game)
                        val editionIds = editions.filter { it.version_parent != null }.map { it.id.toInt() }
                        if (editionIds.isNotEmpty()) {
                            entry.editionsIds =
                                (runCatching { entry.editionsIds }.getOrDefault(emptyList()) + editionIds).distinct()
                        }
                        profileApi.saveImported(entry, batch)
                        // An entry saved under an edition's id (legacy) is still looked up by its base game.
                        entry.gameId = game.baseGameId
                        journal?.entrySaved(before[entry.gameId], entry)
                        entry
                    }
                }
                val saved = result.get()
                if (saved == null) {
                    Logger.w(tag = "LibrarySync", throwable = result.getError()) {
                        "import failed: ${game.name} (${game.id})"
                    }
                }
                saved
            }
            // Awaited in order, so the count only grows from one place (a slow early save holds it back a little).
        }.mapIndexedNotNull { i, save -> save.await().also { onSaved(i + 1, distinct.size) } }.also { saved ->
            if (saved.size < distinct.size) {
                // A failed save may still have reached the server (a timeout, an unreadable response): reload, so the
                // next write of this flow doesn't create a duplicate of it.
                entries.refill(allEntries())
            } else {
                val ids = saved.mapTo(mutableSetOf()) { it.gameId }
                entries.removeAll { it.gameId in ids }
                entries.addAll(saved)
            }
            if (saved.isNotEmpty()) libraryChanges.notifyChanged(LibraryChange.Unpushed(saved.associate { it.gameId to it.status }))
        }
    }

    private fun MutableList<LibraryEntry>.refill(fresh: List<LibraryEntry>) {
        clear()
        addAll(fresh)
    }

    /**
     * Backlog games not yet on the store wishlist, by IGDB id, labelled with name/cover and the
     * connector's store URL (from IGDB `external_games.url`) for the outgoing preview and push.
     * "Already on the wishlist" is decided by IGDB id (so it works whether the store gave uids or names).
     */
    suspend fun computeWishlistPush(
        connector: ServiceConnector,
        storeWishlist: List<ExternalGameRef>,
        snapshot: List<LibraryEntry>? = null,
        matchedWishlistIds: Set<Int>? = null,
    ): List<OutgoingGame> {
        val entries = snapshot ?: allEntries()
        val backlogIds = entries.filter { it.isWished }.map { it.gameId }
        if (backlogIds.isEmpty()) return emptyList()
        val onWishlistIds =
            matchedWishlistIds ?: matcher.match(connector, storeWishlist).mapNotNull { it.game?.baseGameId }.toSet()
        val base = wishlistState.base(connector.service)

        // Name, IGDB-id and full-game writes never open a store page: looking the pages up is wasted requests.
        val needsUrls = connector.wishlistWrite?.needsStorePage == true
        val urls = if (needsUrls) matcher.urlsForGames(connector, backlogIds) else emptyMap()
        val games = matcher.gamesByIds(backlogIds).associateBy { it.id.toInt() }
        val platforms = entries.associate { it.gameId to it.chosenPlatforms }
        val family = connector.platformFamily
        // Show every backlog game in the preview: ones already on the store wishlist are flagged so the UI
        // disables/deselects them, games with no store mapping (storeUrl=null) are shown disabled, and
        // games that don't release on this store's platform family are flagged (null family = PC = all ok).
        return backlogIds.map { id ->
            val url = urls[id]
            val game = games[id]
            val onPlatform = family == null ||
                game?.platforms?.any { it.platform_family?.id?.toInt() == family } == true
            val wanted = game == null || connector.wants(game, platforms[id].orEmpty())
            OutgoingGame(
                id,
                url?.let { connector.uidFromUrl(it) } ?: id.toString(),
                game?.name.orEmpty(),
                game?.cover?.image_id,
                url?.let { connector.normalizePushUrl(it) },
                onPlatform,
                alreadyOnWishlist = id in onWishlistIds,
                removedFromStore = wanted && id in base && id !in onWishlistIds,
                matchesPublisher = game != null && connector.matchesPublisher(game),
                wanted = wanted,
                platformIds = platforms[id].orEmpty(),
                platformNames = game?.platformNames.orEmpty(),
            )
        }
    }

    /**
     * Merge the store wishlist with the Gamerlogue backlog (additive both ways; removals aren't propagated).
     * Adds wishlisted games missing from the library as backlog (owned=false), and returns the backlog
     * games not yet on the store wishlist so the caller can push them (except the [OutgoingGame.removedFromStore] ones).
     * One added on the store while wanted elsewhere only is now wanted there too ([addWantedPlatforms]); one whose
     * store platforms the user took off since the last sync is offered for removal there ([WishlistResult.removedHere]).
     */
    suspend fun pullWishlist(connector: ServiceConnector, serviceWishlist: List<ExternalGameRef>): WishlistResult {
        val matches = matcher.match(connector, serviceWishlist)
        val entries = allEntries().toMutableList()
        val onWishlist = matches.mapNotNull { it.game?.baseGameId }.toSet()
        // Removed from the library since a past sync: not imported again.
        val removed = wishlistState.base(connector.service) - entries.mapTo(mutableSetOf()) { it.gameId }
        val incoming = matches.filter { it.confident }.mapNotNull { it.game }.filterNot { it.baseGameId in removed }
        val known = entries.mapTo(mutableSetOf()) { it.gameId }
        val added = importWishlist(connector, incoming, entries)
        val placed = wishlistState.placed(connector.service)
        val widened = addWantedPlatforms(connector, incoming, entries)
        val toPush = computeWishlistPush(connector, serviceWishlist, entries, onWishlist)
        wishlistState.record(connector.service, onWishlist, entries, toPush)
        val unwanted = toPush.filter { !it.wanted && it.gameId in placed }.map { it.gameId }
        return WishlistResult(
            added + widened.size,
            toPush,
            (removed intersect onWishlist).size + toPush.count { it.removedFromStore },
            // The games that made new entries or gained platforms, which is what `added` counts.
            incoming.filter { it.baseGameId !in known || it.baseGameId in widened }.distinctBy { it.baseGameId },
            matches.filterNot { it.confident },
            // One game of a bundle can't be taken off the store wishlist without the others.
            matches.filter { it.ref.bundleUid == null }
                .mapNotNull { m -> m.game?.baseGameId?.takeIf { it in removed || it in unwanted }?.let { it to m.ref } }.toMap(),
        )
    }

    /**
     * Every entry of the user's library, keyed by base game: an entry saved under an edition's id (before editions
     * were folded into their base game) is read as the base game, with the edition kept in `editionsIds`.
     * @throws LibraryLoadException when the library could not be loaded; an empty result is a real empty library.
     */
    suspend fun allEntries(): List<LibraryEntry> {
        val entries = exceptionReporter.safeRequest { allPages { LibraryEntry.currentUserEntries() } }.get()
            ?: throw LibraryLoadException("The library could not be loaded")
        val parents = matcher.editionParents(entries.map { it.gameId })
        entries.filter { it.gameId in parents }.forEach { entry ->
            val edition = entry.gameId
            entry.gameId = parents.getValue(edition)
            entry.editionsIds = (runCatching { entry.editionsIds }.getOrDefault(emptyList()) + edition).distinct()
        }
        return entries
    }
}
