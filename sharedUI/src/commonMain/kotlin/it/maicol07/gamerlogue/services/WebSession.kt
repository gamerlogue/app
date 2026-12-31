package it.maicol07.gamerlogue.services

/** The user did not finish signing in to the store within the allowed time. */
class LoginTimeoutException(message: String) : IllegalStateException(message)

/** Coarse phases surfaced to the on-screen progress log. */
enum class SyncPhase { LOGGED_IN, READING, READING_PROFILE, WRITING }

/**
 * Drives one store automation flow inside a WebView.
 *
 * The WebView is a single instance kept alive across the whole flow so its session/cookies and the
 * injected scripts survive login → work. It's created and hosted by [it.maicol07.gamerlogue.ui.components.rememberServiceWebViewHost];
 * the caller (ServiceSyncView) reads the session's observable flags to decide when the WebView
 * needs to be interactive (login) versus visible-but-passive (working), and renders the WebView slot
 * wherever it wants (e.g. inside a bottom sheet). When the flow returns the host calls `onClose`.
 */
// All that a sync flow asks of its host; most have a default.
@Suppress("TooManyFunctions")
interface WebSession {
    val currentUrl: String?
    suspend fun awaitLogin(connector: ServiceConnector)

    /** Whether the page open now is an anti-bot challenge ([SyncScripts.CHALLENGE_CHECK]). */
    suspend fun isChallenge(): Boolean = false

    /** Report [done] of [total] games handled so far (0 = total not known) for the progress bar, from a
     *  Kotlin-side loop of steps; scripts report through the bridge instead. */
    fun reportProgress(done: Int, total: Int)

    /** Has [listener] hear the progress the running script reports by itself, within its batch if in one. */
    fun onScriptProgress(listener: (done: Int, total: Int) -> Unit) = Unit

    fun beginBatch(index: Int, count: Int, completed: Int, total: Int, size: Int) = reportProgress(completed, total)

    fun finishBatch(done: Int, total: Int) = reportProgress(done, total)

    /** Leave batch mode once a batched write ends, so later progress isn't shown as part of a stale batch. */
    fun endBatch() = Unit

    /** Games the writes of this flow reported as left out, in order. */
    val skips: List<SkippedWrite> get() = emptyList()

    fun reportSkip(skip: SkippedWrite) = Unit

    /** Run a write [step] in the WebView; the returned refs are the script's confirmation, if any. */
    suspend fun run(step: WebStep): List<ExternalGameRef>

    /**
     * Resolve a read [source]: a [DataSource.Web] runs its script same-origin and parses the bridge
     * result; a [DataSource.Api] grabs a credential in the WebView then fetches from Kotlin, falling
     * back to the source's default on a blank credential or a failed fetch. [phase] is what the progress log
     * shows meanwhile (the games or the profile).
     */
    suspend fun <T> read(source: DataSource<T>, phase: SyncPhase): T

    /**
     * Show a checklist of [games] about to be pushed to the store wishlist and suspend until the user
     * picks which to send (empty if they skip). No-op (returns empty) when [games] is empty. Used to
     * preview the outgoing direction before writing to the store.
     */
    suspend fun confirmPush(games: List<LibrarySync.OutgoingGame>): List<LibrarySync.OutgoingGame>

    /**
     * Show the review sync's [changes] and suspend until the user settles them: the ones to apply, each with the side
     * to keep as its winner. With nobody to ask (the default), only the settled ones go: a conflict waits for a
     * reviewed sync.
     */
    suspend fun confirmReviews(changes: List<ReviewSyncChange>): List<ReviewSyncChange> =
        changes.filter { it.winner != null }
}
