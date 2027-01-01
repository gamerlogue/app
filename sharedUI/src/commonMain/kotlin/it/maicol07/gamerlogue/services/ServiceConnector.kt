@file:Suppress("TooManyFunctions")

package it.maicol07.gamerlogue.services

import at.released.igdbclient.model.Game
import it.maicol07.gamerlogue.data.GameLibraryStatus
import it.maicol07.gamerlogue.data.LibraryEntrySchema.CompletionStatus
import kotlinx.serialization.Serializable

/**
 * A game as seen on an external store: its store-specific [uid] (Steam appid, GOG/Epic product id,
 * PSN concept id, Xbox title id) and a human [name] used for the IGDB name-fallback match. Trackers
 * also deliver the game's play [status] (scripts emit the [GameLibraryStatus] entry name). A
 * [gameId] is an explicit IGDB id, read from tracker metadata or echoed by a [ServiceConnector.statusWrite] result.
 */
@Serializable
data class ExternalGameRef(
    val uid: String,
    val name: String = "",
    val status: GameLibraryStatus? = null,
    val gameId: Int? = null,
    /** The game's IGDB slug, when the service links to IGDB: matched exactly instead of by name. */
    val igdbSlug: String? = null,
    /** The game's Steam app id, when the service knows it: matched exactly via IGDB's Steam mapping. */
    val steamAppId: String? = null,
    /** The user's rating of the game on the service, already scaled to 0–[it.maicol07.gamerlogue.data.MAX_RATING]. */
    val rating: Int? = null,
    /** The user's review text on the service. */
    val review: String? = null,
    /** The user's play time on the service, in minutes. */
    val playedMinutes: Int? = null,
    /** When the user last played the game on the service, in epoch seconds. */
    val lastPlayedAt: Long? = null,
    /** How far the user completed the game, for services that tell completion levels apart. */
    val completion: CompletionStatus? = null,
    /** IGDB platform ids the service states outright (Infinite Backlog stores them); see [resolvePlatformIds]. */
    val platformIds: List<Int> = emptyList(),
    /** The service's own names for the platforms the user plays the game on; see [resolvePlatformIds]. */
    val platformNames: List<String> = emptyList(),
    /** When the user started and finished the game on the service, as a plain `yyyy-MM-dd` day. */
    val startDate: String? = null,
    val endDate: String? = null,
    /** When the game was added to the user's collection on the service: a plain `yyyy-MM-dd` day or an
     *  ISO-8601 instant, as the service reports it (see `added_at` in `docs/CONTRACTS.md`). */
    val addedDate: String? = null,
    /** When the user last changed the game on the service, in the same two shapes as [addedDate]. */
    val updatedDate: String? = null,
    /** For one game of a store bundle, the uid of the bundle [GameMatcher] split; the [uid] is then made up. */
    val bundleUid: String? = null,
)

/**
 * One status to write onto a tracker: the IGDB [gameId] and [name] of a Gamerlogue game, its tracker
 * [uid] when it is already there (null = add it, found by [name] or id), the tracker's current status
 * [from] (null when absent; trackers that toggle shelves need it to clear the old one) and the target [to].
 * [platformIds] are the IGDB platforms to add a missing game on, for trackers that need one (empty = unknown).
 */
@Serializable
data class StatusChange(
    val gameId: Int,
    val name: String,
    val uid: String?,
    val from: GameLibraryStatus?,
    val to: GameLibraryStatus,
    val platformIds: List<Int> = emptyList(),
    /** IGDB platform names and abbreviations for matching a tracker's own platform catalog. */
    val platformNames: Map<Int, List<String>> = emptyMap(),
    /** Ownership for a new library entry; updates keep the remote entry's ownership. */
    val owned: Boolean = false,
    /** Gamerlogue's completion of a [GameLibraryStatus.COMPLETED] game, for trackers with [ServiceConnector.syncCompletions]. */
    val completion: CompletionStatus? = null,
    /** Gamerlogue's play time (minutes) when higher than the tracker's, and the days the tracker has none of, for
     *  trackers that write them ([ServiceConnector.writableMetadata]); null = leave the tracker's as it is. */
    val playedMinutes: Int? = null,
    val startDate: String? = null,
    val endDate: String? = null,
)

/** A metadata field a tracker can be written: see [ServiceConnector.writableMetadata]. */
enum class MetadataField { PLAY_TIME, START_DATE, END_DATE }

/** The `yyyy-MM-dd` day of a date attribute, which the backend sends with a time and offset; null when unset. */
internal fun calendarDay(date: String?): String? = date?.take("yyyy-MM-dd".length)?.takeIf { it.length == "yyyy-MM-dd".length }

/**
 * The logged-in user's identity on a store: their [username], optional [avatarUrl] and [profileUrl]
 * (a public page for the account). Shown per connected service in the linked-services list.
 */
@Serializable
data class ServiceProfile(val username: String, val avatarUrl: String? = null, val profileUrl: String? = null)

/**
 * One automation step: navigate the WebView to [url], then run [script].
 *
 * Scripts push their result to Kotlin through the WebView JS bridge (so it works even where
 * `evaluateJavascript` can't return a value). A [SyncScripts.wrap]ped body just
 * assigns the `out` array of `{uid,name}`; the wrapper handles the bridge call and bridge readiness.
 * With [reload] false, an already matching page is reused, retaining its per-flow JavaScript state.
 * [bounceUrl] is the start of the URL the store may detour through on its way to [url] (renewing an expired session):
 * the script waits for the page to leave it.
 */
data class WebStep(
    val url: String,
    val script: String,
    val reload: Boolean = true,
    val bounceUrl: String? = null,
)

/**
 * How one store read resolves. Every read is EITHER same-origin in the WebView OR off-WebView from
 * Kotlin — a connector never needs both for one operation, so this is a two-case choice, not two
 * parallel methods + a flag.
 *
 * - [Web]: run [Web.step] in the WebView and [Web.parse] its bridge result.
 * - [Api]: grab a credential in the WebView (via [Api.credentialStep]), then [Api.fetch] from Kotlin
 *   (no browser CORS); falls back to [Api.default] on a blank credential or a failed fetch. The fetch reports what it
 *   leaves out to its `onSkip`, as a script does with `__glSkip`.
 */
sealed interface DataSource<T> {
    data class Web<T>(val step: WebStep, val parse: (String?) -> T) : DataSource<T>
    data class Api<T>(
        val credentialStep: WebStep,
        val default: T,
        val fetch: suspend (credential: String, onSkip: (SkippedWrite) -> Unit) -> T,
    ) : DataSource<T>
}

/**
 * How wishlist writes are performed. [Batch] sends all refs in a single step (stores with a write
 * endpoint, e.g. Steam/GOG); [PerGame] opens each game's store page and acts on it (PSN/Xbox/Epic);
 * [PerGameResolved] first loads an intermediate page ([PerGameResolved.resolve]) whose result's first uid is the real
 * product URL, then acts on that (Nintendo: the IGDB URL is a www.nintendo.com page whose eShop link
 * carries the numeric title id needed to reach the ec.nintendo.com product page with the add button);
 * [SearchByName] searches the store by title and acts on the matching result (Ubisoft: games are
 * name-matched with no IGDB store URL, so there's no `storeUrl` to open a product page with);
 * [ById] writes by IGDB id directly.
 */
sealed interface WishlistWrite {
    data class Batch(val step: (refs: List<ExternalGameRef>) -> WebStep) : WishlistWrite
    data class PerGame(val step: (storeUrl: String, name: String) -> WebStep?) : WishlistWrite

    /** Finds each game's store page from its name ([resolve], null when the store has none), off-WebView or through
     *  the [run] steps it's given, then writes there ([step]): for a store whose pages IGDB can't link to (Nintendo:
     *  its ids are per region). [account] runs once first and delivers, as its first ref's uid, what [resolve] needs
     *  to know of the account (Nintendo: its country and language); none when it can't be written to this way. */
    data class ResolvedByName(
        val account: WebStep,
        val resolve: suspend (
            name: String,
            account: String,
            run: suspend (WebStep) -> List<ExternalGameRef>,
        ) -> String?,
        val step: (pageUrl: String) -> WebStep,
    ) : WishlistWrite

    data class SearchByName(val step: (name: String) -> WebStep) : WishlistWrite

    /** Sends all games in a single step keyed by their IGDB id, for trackers whose game ids are IGDB ids
     *  ([IgdbKey.GAME_ID], e.g. Backloggd) — no store page or search needed. */
    data class ById(val step: (gameIds: List<Int>) -> WebStep) : WishlistWrite

    /** A free-text tracker needs the game's name and platforms rather than a store URL. */
    data class ByGame(val step: (games: List<LibrarySync.OutgoingGame>) -> WebStep) : WishlistWrite

    /** Whether writes reach a game through its store page, so pushing needs each game's store URL. */
    val needsStorePage: Boolean get() = this is Batch || this is PerGame
}

/** Web read delivering a `[{uid,name}, …]` list (owned games / wishlist). */
internal fun webRefs(step: WebStep): DataSource<List<ExternalGameRef>> = DataSource.Web(step, ::parseRefsJson)

/** Web read delivering a `{username, avatarUrl, profileUrl}` profile. */
internal fun webProfile(step: WebStep): DataSource<ServiceProfile?> = DataSource.Web(step, ::parseProfileJson)

/** API read of the user's games; empty on a blank credential or a failed fetch. */
internal fun apiRefs(
    credentialStep: WebStep,
    fetch: suspend (credential: String, onSkip: (SkippedWrite) -> Unit) -> List<ExternalGameRef>,
): DataSource<List<ExternalGameRef>> = DataSource.Api(credentialStep, emptyList(), fetch)

/** API read of the user's profile; null on a blank credential or a failed fetch. */
internal fun apiProfile(
    credentialStep: WebStep,
    fetch: suspend (credential: String) -> ServiceProfile?,
): DataSource<ServiceProfile?> = DataSource.Api(credentialStep, null) { credential, _ -> fetch(credential) }

/**
 * The single per-service object: identity ([service]), IGDB mapping metadata ([externalGameSource],
 * [storeUrl], [uidFromUrl]) and the WebView automation recipe (login + read/write [DataSource]s).
 *
 * We call no official API from the browser: the user logs into the store in a WebView and we drive
 * that authenticated, same-origin session with injected JavaScript (or, for [DataSource.Api] reads,
 * grab a credential there and fetch from Kotlin). Subclasses override only what differs from the
 * sensible defaults below (most just need URLs + the read/write sources).
 */
abstract class ServiceConnector(
    val service: ExternalService,
    /** Host that identifies a logged-in page of this store. */
    val host: String,
    /** IGDB `external_games.external_game_source` id for this store. */
    val externalGameSource: Int,
    /** Template (with `{id}`) for the IGDB-indexed store URL, or null if this store has no mapping. */
    private val storeUrlTemplate: String? = null,
) {
    /** IGDB `platform_family` id this store belongs to (PlayStation=1, Xbox=2, …), or null for PC
     *  stores (Steam/GOG/Epic) where games have no single family — used to flag wishlist pushes for
     *  games that don't release on this platform. */
    open val platformFamily: Int? = null

    /** The IGDB platforms the user can make the default of what is imported from here, for a store whose games run
     *  on several (see [platformIdsFor]); empty when there is no such choice. */
    open val platformChoices: List<Int> get() = emptyList()

    /** Page where the user signs in (defaults to the store root). */
    open val loginUrl: String get() = "https://$host/"

    /** Origins whose WebView cookies hold this store's authenticated session; cleared on disconnect so
     *  the next connect starts logged out. Defaults to the login origin; override when the session
     *  spans more hosts (e.g. Steam's community domain, PSN's Sony account domains). */
    open val sessionUrls: List<String> get() = listOf(loginUrl)

    /** True once the store session is established. Defaults to a URL check (on a store host, off any
     *  login page); override for stores where the URL alone is ambiguous and the session must be read
     *  from cookies instead (e.g. PSN, whose post-login URL is just the store host). */
    open suspend fun isLoggedIn(currentUrl: String): Boolean =
        currentUrl.contains(host) && LOGIN_MARKERS.none { currentUrl.contains(it) }

    /** JS injected once on the login landing page to kick off the store's sign-in flow (e.g. click the
     *  header sign-in button). Null (default) = the sign-in page is reached directly, no trigger needed.
     *  Fire-and-forget (no bridge result); must be a no-op when its target element isn't present. */
    @Suppress("SameReturnValue")
    open val loginTriggerScript: String? get() = null

    /** Match IGDB `external_games` on the numeric `uid` field instead of `url` — for stores whose
     *  IGDB url is slug-based and can't be rebuilt from the store uid (e.g. GOG). */
    open val idMatchesUid: Boolean = false

    /** Which IGDB value the service's game uid is, when it is one (Backloggd: the game id; Stash: the
     *  cover image id), so refs match exactly with no store-id lookup table. Null = a store-specific id. */
    open val igdbKey: IgdbKey? = null

    /** The service has no sign-in: the user gives their public username instead (Stash), stored under
     *  [ExternalService.settingsKey] [HANDLE_KEY] before the connect flow opens their profile page. */
    open val needsHandle: Boolean = false

    /** The IGDB-indexed store URL for [uid], or null when this service has no URL mapping. */
    fun storeUrl(uid: String): String? = storeUrlTemplate?.replace("{id}", uid)

    /** Extract the store uid back out of an IGDB `url` (inverse of [storeUrl]). */
    open fun uidFromUrl(url: String): String? = null

    /** For [WishlistWrite.SearchByName] connectors with no store URL to confirm a game belongs on this
     *  store: whether [game] plausibly does, so an unrelated backlog game isn't searched for and pushed
     *  onto a store it was never published on (e.g. Ubisoft: check IGDB's involved companies). Ignored
     *  by connectors that always have a store URL to confirm the match instead. */
    open fun matchesPublisher(game: Game): Boolean = true

    // --- Reads + wishlist write. One member per concern; each connector picks Web or Api per read. ---

    /** The user's owned/played games (every connector reads these). */
    abstract val ownedGames: DataSource<List<ExternalGameRef>>

    /** The user's store wishlist, or null if this store exposes none. */
    open val wishlist: DataSource<List<ExternalGameRef>>?
        @Suppress("SameReturnValue")
        get() = null

    /** The signed-in user's profile, or null if this store exposes none. */
    open val profile: DataSource<ServiceProfile?>?
        @Suppress("SameReturnValue")
        get() = null

    /** How to push backlog games onto the store wishlist, or null if writes aren't supported. */
    open val wishlistWrite: WishlistWrite?
        @Suppress("SameReturnValue")
        get() = null

    /** Statuses this tracker can store faithfully — a game whose Gamerlogue status is outside it isn't
     *  synced either way, or the two sides would keep "disagreeing". Empty for import-only services. */
    open val syncStatuses: Set<GameLibraryStatus> = emptySet()

    /** The completion levels this tracker stores for completed games, synced through [statusWrite] ([StatusChange.completion]);
     *  a level outside it is stored as the next lower one (see [storedCompletion]). Empty when completion doesn't sync. */
    open val syncCompletions: Set<CompletionStatus> = emptySet()

    /** The metadata [statusWrite] also writes ([StatusChange.playedMinutes], [StatusChange.startDate],
     *  [StatusChange.endDate]); see [metadataPushes]. Only fields the library read gives back belong here, or the
     *  sync would send them again every time. */
    open val writableMetadata: Set<MetadataField> = emptySet()

    /** Whether [statusWrite] can add a game the tracker doesn't have yet; when not, the sync only updates the
     *  games already there (HowLongToBeat: no reliable way to find a game by IGDB identity). */
    open val canAddGames: Boolean = true

    /** Writes [StatusChange]s onto the tracker in one step, delivering a ref (tracker uid + [ExternalGameRef.gameId])
     *  per game written; null when the service can only be imported from. */
    open val statusWrite: ((List<StatusChange>) -> WebStep)?
        @Suppress("SameReturnValue")
        get() = null

    /** Whether the library syncs: both ways with a [statusWrite], else only pulled from (a store: its new games). A
     *  review-only service has none. */
    val syncsLibrary: Boolean get() = statusWrite != null || service.category != ServiceCategory.REVIEWS

    /** Removes games from the tracker in one step, given their refs (tracker uid, name, current status, IGDB id), and
     *  delivers a ref per game removed; null when the tracker can't remove games. */
    open val statusRemove: ((List<ExternalGameRef>) -> WebStep)?
        @Suppress("SameReturnValue")
        get() = null

    /** Removes one game from the store wishlist, given its wishlist ref, and delivers that ref when it's gone; null
     *  when the store's wishlist can't be written to. */
    open val wishlistRemove: ((ExternalGameRef) -> WebStep)?
        @Suppress("SameReturnValue")
        get() = null

    /** For a store whose removal runs on a page only the wishlist links to: finds that page, delivering its URL as the
     *  uid of one ref (none when the game isn't on the wishlist). [wishlistRemove] then runs there. */
    open val wishlistRemovePage: ((ExternalGameRef) -> WebStep)?
        @Suppress("SameReturnValue")
        get() = null

    /** Writes [ReviewChange]s onto the service in one step, delivering a ref (uid + [ExternalGameRef.gameId]) per game
     *  written; null when its reviews can only be imported. */
    open val reviewWrite: ((List<ReviewChange>) -> WebStep)?
        @Suppress("SameReturnValue")
        get() = null

    /** For a service that posts new reviews somewhere other than where it updates them (Steam: the store creates, the
     *  community updates): writes the reviews of games without one there, so [reviewWrite] only updates. Null when
     *  [reviewWrite] does both. */
    open val reviewCreate: ((List<ReviewChange>) -> WebStep)?
        @Suppress("SameReturnValue")
        get() = null

    /** For a service written through its API rather than the WebView: writes the [ReviewChange]s from Kotlin with the
     *  credential its read grabs, delivering a ref per game written; null when [reviewWrite] does it, or nothing. */
    open val reviewApiWrite: ((List<ReviewChange>) -> DataSource<List<ExternalGameRef>>)?
        @Suppress("SameReturnValue")
        get() = null

    /** Whether the service's reviews can be written, so synced and not just imported. */
    val writesReviews: Boolean get() = reviewWrite != null || reviewApiWrite != null

    /** Whether the service's read carries the user's reviews, so they can be synced: only pulled without
     *  [writesReviews]. */
    open val readsReviews: Boolean get() = writesReviews

    /** Whether the review write can add a review of a game the service's read doesn't list, finding it by name (a
     *  [ReviewChange] with a blank uid): for review-only services, whose read holds only the games reviewed there. */
    open val canAddReviews: Boolean = false

    /** The step of the service's ratings on Gamerlogue's 0–100 scale (10 = half stars of five, 20 = five stars), or null
     *  when it has no rating, only a text. */
    open val reviewRatingStep: Int? = 1

    /** Adjust an IGDB store URL before navigating to it for a push (e.g. strip the locale segment). */
    open fun normalizePushUrl(url: String): String = url

    companion object {
        const val HANDLE_KEY = "handle"
        private val LOGIN_MARKERS = listOf("/login", "signin")
    }
}

/** An IGDB value a service's game uid can be ([ServiceConnector.igdbKey]). */
enum class IgdbKey { GAME_ID, COVER_IMAGE_ID }

// IGDB platform ids for PC stores (Steam/GOG/Epic/Ubisoft): platform_family is null for these
// AND for several unrelated platforms (Android, iOS, Web, DOS, Arcade, …), so an explicit allowlist
// is used instead of "family == null" to avoid tagging a cross-platform title with a mobile/web id.
private const val WINDOWS = 6
private const val LINUX = 3
private const val MAC = 14
private val PcPlatformIds = setOf(WINDOWS, LINUX, MAC)

/** The PC platforms a store can offer as [ServiceConnector.platformChoices], by name (never localized). */
internal val PC_PLATFORM_NAMES = mapOf(WINDOWS to "Windows", LINUX to "Linux", MAC to "Mac")

/**
 * IGDB platform ids [game] releases on, restricted to [ServiceConnector.platformFamily] (or, for PC
 * stores with a null family, to [PcPlatformIds]) — used to autofill `LibraryEntry.platformsIds` on
 * import, since a store [ExternalGameRef] carries no platform info of its own. When [game] releases on the
 * [preferred] one, only that.
 */
fun ServiceConnector.platformIdsFor(game: Game, preferred: Int?): List<Int> {
    // A tracker spans every platform, so it says nothing about which one the user plays on.
    if (service.category == ServiceCategory.TRACKER) return emptyList()
    val family = platformFamily
    val available = game.platforms
        .filter { platform ->
            if (family == null) {
                platform.id.toInt() in PcPlatformIds
            } else {
                platform.platform_family?.id?.toInt() == family
            }
        }
        .map { it.id.toInt() }
    return if (preferred in available) listOfNotNull(preferred) else available
}

/**
 * Whether a game wanted on [platforms] is wanted on this service: with none chosen it is wanted anywhere, and a service
 * that says nothing about the platform (a tracker, or a store IGDB knows no release of [game] for) never rules it out.
 */
fun ServiceConnector.wants(game: Game, platforms: List<Int>): Boolean {
    val here = platformIdsFor(game, preferred = null)
    return platforms.isEmpty() || here.isEmpty() || platforms.any { it in here }
}

/** JSON array literal of the refs' uids, e.g. `["12","34"]`, for embedding in an injected script. */
internal fun List<ExternalGameRef>.uidJsonArray(): String =
    joinToString(prefix = "[", postfix = "]") { """"${it.uid.replace("\"", "")}"""" }
