package it.maicol07.gamerlogue.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
import co.touchlab.kermit.Logger
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.settings__service_phase_logged_in
import gamerlogue.sharedui.generated.resources.settings__service_phase_profile
import gamerlogue.sharedui.generated.resources.settings__service_phase_reading
import gamerlogue.sharedui.generated.resources.settings__service_phase_writing
import it.maicol07.gamerlogue.extensions.loggableUrl
import it.maicol07.gamerlogue.extensions.runCatchingCancellable
import it.maicol07.gamerlogue.services.DataSource
import it.maicol07.gamerlogue.services.ExternalGameRef
import it.maicol07.gamerlogue.services.LibrarySync
import it.maicol07.gamerlogue.services.ReviewSyncChange
import it.maicol07.gamerlogue.services.ServiceConnector
import it.maicol07.gamerlogue.services.SkipReason
import it.maicol07.gamerlogue.services.SkippedWrite
import it.maicol07.gamerlogue.services.SyncScripts
import it.maicol07.gamerlogue.services.WebStep
import it.maicol07.gamerlogue.services.parseCredentialJson
import it.maicol07.gamerlogue.services.parseWriteResult
import it.maicol07.gamerlogue.services.unwrapBridgeReply
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.jetbrains.compose.resources.stringResource
import kotlin.coroutines.resume
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

/**
 * Drives one store automation flow inside a WebView.
 *
 * The WebView is a single instance kept alive across the whole flow so its session/cookies and the
 * injected scripts survive login → work. It's created and hosted by [rememberServiceWebViewHost];
 * the caller (ServiceSyncView) reads the session's observable flags to decide when the WebView
 * needs to be interactive (login) versus visible-but-passive (working), and renders the WebView slot
 * wherever it wants (e.g. inside a bottom sheet). When the flow returns the host calls `onClose`.
 */
interface WebSession {
    val currentUrl: String?
    suspend fun awaitLogin(connector: ServiceConnector)

    /** Report [done] of [total] games handled so far (0 = total not known) for the progress bar, from a
     *  Kotlin-side loop of steps; scripts report through the bridge instead. */
    fun reportProgress(done: Int, total: Int)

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

/** Track foreground/background so a paused WebView doesn't look like a stuck script (see [ServiceWebViewSession.hostActive]). */
@Composable
private fun TrackHostActive(session: ServiceWebViewSession) = LifecycleResumeEffect(session) {
    session.hostActive = true
    onPauseOrDispose { session.hostActive = false }
}

/** [done] of [total] games handled in the current phase; [total] 0 = not known yet. */
data class StepProgress(val done: Int, val total: Int)

data class BatchProgress(val index: Int, val count: Int, val completed: Int, val total: Int, val step: StepProgress) {
    val overall: StepProgress get() = StepProgress(completed + step.done, total)

    fun withDone(done: Int): BatchProgress = copy(step = step.copy(done = done.coerceIn(0, step.total)))
}

/** What the progress bars show: the games handled in the phase and, while writing in batches, the current batch. */
data class ProgressState(val progress: StepProgress? = null, val batch: BatchProgress? = null) {
    fun begin(index: Int, count: Int, completed: Int, total: Int, size: Int) =
        ProgressState(
            StepProgress(completed, total),
            BatchProgress(index, count, completed, total, StepProgress(0, size))
        )

    fun report(done: Int, total: Int): ProgressState =
        batch?.withDone(done)?.let { ProgressState(it.overall, it) } ?: copy(progress = StepProgress(done, total))

    fun finish(done: Int, total: Int) =
        ProgressState(StepProgress(done, total), batch?.let { it.withDone(done - it.completed) })

    fun end() = copy(batch = null)

    /** A new phase starts counting from scratch; repeated steps of one phase (per-game writes) keep it. */
    fun nextStep(phaseChanged: Boolean, writing: Boolean) =
        if (phaseChanged && (!writing || batch == null)) ProgressState() else this
}

/** The user did not finish signing in to the store within the allowed time. */
class LoginTimeoutException(message: String) : IllegalStateException(message)

/** Coarse phases surfaced to the on-screen progress log. */
enum class SyncPhase { LOGGED_IN, READING, READING_PROFILE, WRITING }

@Composable
fun SyncPhase.label() = stringResource(
    when (this) {
        SyncPhase.LOGGED_IN -> Res.string.settings__service_phase_logged_in
        SyncPhase.READING -> Res.string.settings__service_phase_reading
        SyncPhase.READING_PROFILE -> Res.string.settings__service_phase_profile
        SyncPhase.WRITING -> Res.string.settings__service_phase_writing
    }
)

/** The WebView operations a [ServiceWebViewSession] drives, implemented on each platform's engine. */
interface ServiceBrowser {
    val lastLoadedUrl: String?
    val isLoading: Boolean

    fun loadUrl(url: String)

    /** Runs [script] in the page; [onResult] receives the evaluation result when the caller needs it. */
    fun evaluate(script: String, onResult: (String?) -> Unit = {})
}

/** The single WebView instance plus the composable slot that renders it. */
class ServiceWebViewHost internal constructor(
    val session: ServiceWebViewSession,
    val webView: @Composable (Modifier) -> Unit,
)

/**
 * Sets up the WebView (state, JS bridge) once, wires the result bridge and runs [flow],
 * calling [onClose] when it returns. Returns a [ServiceWebViewHost] whose [ServiceWebViewHost.session]
 * exposes the flow's observable state and whose [ServiceWebViewHost.webView] renders the live WebView
 * into a caller-provided slot.
 */
@Composable
expect fun rememberServiceWebViewHost(
    initialUrl: String,
    onClose: () -> Unit,
    flow: suspend (WebSession) -> Unit,
): ServiceWebViewHost

/**
 * The platform-independent half of [rememberServiceWebViewHost]: the session over [browser], kept in step with the
 * host's lifecycle, running [flow] and then [onClose].
 *
 * @param bridgeBootstrap script that (re)defines the `GlBridge` object the connector scripts call; see
 *   [ServiceWebViewSession].
 */
@Composable
internal fun rememberServiceWebViewSession(
    browser: ServiceBrowser,
    bridgeBootstrap: String,
    onClose: () -> Unit,
    flow: suspend (WebSession) -> Unit,
): ServiceWebViewSession {
    val session = remember(browser) { ServiceWebViewSession(browser, bridgeBootstrap) }
    TrackHostActive(session)

    val currentFlow by rememberUpdatedState(flow)
    val currentOnClose by rememberUpdatedState(onClose)
    LaunchedEffect(session) {
        try {
            currentFlow(session)
        } finally {
            currentOnClose()
        }
    }
    return session
}

/**
 * Wraps the platform WebView: it paints black until the page's first frame, so a progress indicator covers it
 * while it loads ([progress] in 0..1) and the user sees progress instead of a black screen.
 */
@Composable
internal fun ServiceWebViewFrame(progress: Float, modifier: Modifier, webView: @Composable () -> Unit) {
    Box(modifier) {
        webView()
        if (progress < 1f) {
            Surface(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(progress = { progress })
                }
            }
        }
    }
}

/** Routes a scripts' bridge call (result, progress, skipped game) carrying [json] to the session. */
internal fun ServiceWebViewSession.onBridgeCall(method: String, json: JsonElement) {
    when (method) {
        // The connector scripts deliver an object, array or scalar: re-stringify it for parsing.
        SyncScripts.RESULT_METHOD -> deliver(json.toString())
        SyncScripts.PROGRESS_METHOD -> {
            val count = json.jsonObject
            reportProgress(
                count["done"]?.jsonPrimitive?.intOrNull ?: 0,
                count["total"]?.jsonPrimitive?.intOrNull ?: 0,
            )
        }
        SyncScripts.SKIP_METHOD -> {
            val skip = json.jsonObject
            val reason = skip["reason"]?.jsonPrimitive?.content
            reportSkip(
                SkippedWrite(
                    skip["name"]?.jsonPrimitive?.content.orEmpty(),
                    SkipReason.entries.firstOrNull { it.name == reason } ?: SkipReason.REJECTED,
                ),
            )
        }
    }
}

/**
 * Backs [rememberServiceWebViewHost]: the [WebSession] implementation whose observable flags
 * ([loginRequired], [pendingConfirm], [log]) drive the hosting screen.
 */
@Suppress("TooManyFunctions")
class ServiceWebViewSession internal constructor(
    private val browser: ServiceBrowser,
    /**
     * The JS bridge's own bootstrap, which defines `window.GlBridge` once per document. The library injects it when
     * it sees the page finish, but a load too quick for composition to see it start (a JSON endpoint like Epic's
     * `id/api/redirect`) leaves the loading state at Finished, so it isn't injected again and the step's script
     * waits for a bridge that never comes. Injected with every step too; it's a no-op where the bridge exists.
     */
    private val bridgeBootstrap: String,
) : WebSession {
    private var pending: CompletableDeferred<String?>? = null
    private var confirm: CompletableDeferred<List<LibrarySync.OutgoingGame>>? = null
    private var reviewsConfirm: CompletableDeferred<List<ReviewSyncChange>>? = null

    var loginDone by mutableStateOf(false)
        private set
    var pendingConfirm by mutableStateOf<List<LibrarySync.OutgoingGame>?>(null)
        private set

    /** The review sync plan waiting for the user ([confirmReviews]), null when none is. */
    var pendingReviews by mutableStateOf<List<ReviewSyncChange>?>(null)
        private set
    var awaitingLogin by mutableStateOf(false)
        private set
    private var awaitingChallenge by mutableStateOf(false)
    val log = mutableStateListOf<SyncPhase>()

    override val skips = mutableListOf<SkippedWrite>()

    override fun reportSkip(skip: SkippedWrite) {
        Logger.i(tag = TAG) { "skip ${skip.reason}: ${skip.name}" }
        skips += skip
    }

    /** The flow's own `[GL]` script logs, newest last, for the screen's technical details. */
    val console = mutableStateListOf<String>()

    internal fun recordConsole(message: String) {
        if (!message.startsWith(CONSOLE_PREFIX)) return
        console += message.removePrefix(CONSOLE_PREFIX)
        // ponytail: fixed cap; a long sync logs per game, only the tail matters for a failure.
        if (console.size > CONSOLE_LIMIT) console.removeRange(0, console.size - CONSOLE_LIMIT)
    }

    private var progressState by mutableStateOf(ProgressState())

    /** Games handled so far in the current phase, or null before any report. */
    val progress: StepProgress? get() = progressState.progress

    val batchProgress: BatchProgress? get() = progressState.batch

    override fun beginBatch(index: Int, count: Int, completed: Int, total: Int, size: Int) {
        progressState = progressState.begin(index, count, completed, total, size)
    }

    override fun finishBatch(done: Int, total: Int) {
        progressState = progressState.finish(done, total)
    }

    override fun endBatch() {
        progressState = progressState.end()
    }

    /** When the running script last showed signs of life (start or a progress report). */
    private var lastActivity = TimeSource.Monotonic.markNow()

    override fun reportProgress(done: Int, total: Int) {
        progressState = progressState.report(done, total)
        lastActivity = TimeSource.Monotonic.markNow()
    }

    /**
     * Whether the screen hosting the WebView is in the foreground. Paused (device locked, app in the
     * background), the WebView suspends the page's JavaScript, so a waiting script isn't stuck — it just
     * can't run: the idle timeout doesn't count meanwhile and starts afresh on resume.
     */
    var hostActive: Boolean = true
        set(value) {
            field = value
            if (value) lastActivity = TimeSource.Monotonic.markNow()
        }

    override val currentUrl: String? get() = browser.lastLoadedUrl

    /**
     * The WebView must be interactive while we're waiting for the user to sign in — the whole [awaitLogin]
     * window (incl. 2FA / passkey "choose another method" pages) — or while an anti-bot challenge (e.g.
     * Cloudflare) is on screen. It is NOT keyed off the URL: multistep logins (e.g. Nintendo's 2FA) leave
     * the "login"/"signin" path, and Cloudflare serves its check at the target URL itself.
     */
    val loginRequired: Boolean
        get() = awaitingLogin || awaitingChallenge

    /** Id of the step currently running; replies echoing another id (a timed-out script's) are dropped. */
    private var stepId = 0

    internal fun deliver(json: String?) {
        unwrapBridgeReply(json, stepId)?.let { pending?.complete(it) }
    }

    override suspend fun confirmPush(games: List<LibrarySync.OutgoingGame>): List<LibrarySync.OutgoingGame> {
        if (games.isEmpty()) return emptyList()
        val deferred = CompletableDeferred<List<LibrarySync.OutgoingGame>>()
        confirm = deferred
        pendingConfirm = games
        val selected = deferred.await()
        pendingConfirm = null
        confirm = null
        return selected
    }

    /** Called by the checklist body with the user's selection. */
    fun resolveConfirm(selected: List<LibrarySync.OutgoingGame>) {
        confirm?.complete(selected)
    }

    override suspend fun confirmReviews(changes: List<ReviewSyncChange>): List<ReviewSyncChange> {
        if (changes.isEmpty()) return emptyList()
        val deferred = CompletableDeferred<List<ReviewSyncChange>>()
        reviewsConfirm = deferred
        pendingReviews = changes
        try {
            return deferred.await()
        } finally {
            pendingReviews = null
            reviewsConfirm = null
        }
    }

    /** Called by the review plan with the changes to apply, each with the side kept. */
    fun resolveReviews(chosen: List<ReviewSyncChange>) {
        reviewsConfirm?.complete(chosen)
    }

    override suspend fun awaitLogin(connector: ServiceConnector) {
        awaitingLogin = true
        try {
            awaitLoginLoop(connector)
        } finally {
            awaitingLogin = false
        }
    }

    private suspend fun awaitLoginLoop(connector: ServiceConnector) {
        Logger.i(tag = TAG) { "awaitLogin(${connector.service}) — current=${browser.lastLoadedUrl?.loggableUrl()}" }
        val reached = withTimeoutOrNull(LOGIN_TIMEOUT.milliseconds) {
            val trigger = connector.loginTriggerScript
            // The page the trigger last ran on: each page of the sign-in gets it once.
            var injectedOn: String? = null
            while (true) {
                val url = browser.lastLoadedUrl
                val settled = url != null && !browser.isLoading && !isChallenge()
                if (settled && connector.isLoggedIn(url)) {
                    return@withTimeoutOrNull true
                }
                // Once a page has loaded, kick off or finish the store's sign-in flow there (e.g. PSN: click the
                // header sign-in button; OpenCritic: keep the session its popup-only callback page hands over).
                // Fire-and-forget and a no-op where it has nothing to do.
                val newPage = url != null && url != injectedOn
                if (trigger != null && newPage && settled) {
                    browser.evaluate(trigger)
                    injectedOn = url
                }
                delay(POLL_INTERVAL.milliseconds)
            }
            @Suppress("UNREACHABLE_CODE")
            false
        }
        Logger.i(tag = TAG) { "awaitLogin done reached=$reached url=${browser.lastLoadedUrl?.loggableUrl()}" }
        if (reached != true) throw LoginTimeoutException("Login to ${connector.service} timed out")
        loginDone = true
        log.add(SyncPhase.LOGGED_IN)
    }

    override suspend fun run(step: WebStep): List<ExternalGameRef> = parseWriteResult(runStep(step, SyncPhase.WRITING))

    override suspend fun <T> read(source: DataSource<T>, phase: SyncPhase): T = when (source) {
        is DataSource.Web -> source.parse(runStep(source.step, phase))
        is DataSource.Api -> {
            // The credential step delivers the credential as a plain string (e.g. the PSN npsso cookie).
            val credential = parseCredentialJson(runStep(source.credentialStep, phase))
            if (credential.isBlank()) {
                source.default
            } else {
                runCatchingCancellable { source.fetch(credential, ::reportSkip) }
                    .onFailure { Logger.w(throwable = it) { "API read failed for ${browser.lastLoadedUrl?.loggableUrl()}" } }
                    .getOrDefault(source.default)
            }
        }
    }

    /** Navigate + inject [step], then await its raw bridge JSON (null on timeout). */
    private suspend fun runStep(step: WebStep, phase: SyncPhase): String? {
        progressState = progressState.nextStep(log.lastOrNull() != phase, phase == SyncPhase.WRITING)
        log.add(phase)
        val deferred = CompletableDeferred<String?>()
        Logger.i(tag = TAG) { "run: loadUrl ${step.url.loggableUrl()}" }
        if (step.reload || browser.lastLoadedUrl != step.url) {
            val from = browser.lastLoadedUrl
            browser.loadUrl(step.url)
            awaitLoaded(from)
        }
        step.bounceUrl?.let { awaitBounce(it) }
        awaitChallenge()
        // Only replies arriving while this step's script runs complete it: not ones from the page load.
        stepId++
        pending = deferred
        // Fire-and-forget; result via the bridge.
        browser.evaluate("$bridgeBootstrap; $RESET_CANCEL window.__glToken = $stepId; ${step.script}")
        Logger.i(tag = TAG) { "run: injected script, awaiting bridge result…" }
        // An idle timeout, not a total one: a long paginated read that keeps reporting progress isn't cut off.
        lastActivity = TimeSource.Monotonic.markNow()
        try {
            while (!deferred.isCompleted && (!hostActive || lastActivity.elapsedNow() <= SCRIPT_TIMEOUT.milliseconds)) {
                delay(POLL_INTERVAL.milliseconds)
            }
        } finally {
            pending = null
            // Ask a timed-out or cancelled script to stop, so it doesn't keep acting on the page in the next step.
            if (!deferred.isCompleted) browser.evaluate(SET_CANCEL)
        }
        val json = if (deferred.isCompleted) deferred.await() else null
        Logger.i(tag = TAG) { "run: got bridge result=${json != null}" }
        return json
    }

    /**
     * Waits for the page that was loaded over [from]. `loadUrl` only starts the navigation, so `isLoading` can still
     * be reporting the page being left — and go false when *that* one finishes, leaving the step's script to run on
     * it (PSN read the store page where it wanted a JSON endpoint, and so read no session at all).
     */
    private suspend fun awaitLoaded(from: String?) {
        // Wait for the navigation to commit (the URL changes at that point), then for the page to finish.
        withTimeoutOrNull(LOAD_START_TIMEOUT.milliseconds) {
            while (browser.lastLoadedUrl == from) delay(POLL_INTERVAL.milliseconds)
        }
        withTimeoutOrNull(LOAD_TIMEOUT.milliseconds) {
            while (browser.isLoading) delay(POLL_INTERVAL.milliseconds)
        }
        delay(SETTLE_DELAY.milliseconds)
    }

    /**
     * Waits for the store's own redirect away from [bounceUrl]. Bounded: a signed-out account stays there, and the
     * step's script then fails on it.
     */
    private suspend fun awaitBounce(bounceUrl: String) {
        fun bouncing() = browser.lastLoadedUrl?.startsWith(bounceUrl) == true
        if (!bouncing()) return
        Logger.i(tag = TAG) { "bounced through $bounceUrl, awaiting the page…" }
        withTimeoutOrNull(BOUNCE_TIMEOUT.milliseconds) {
            while (bouncing() || browser.isLoading) {
                while (bouncing() || browser.isLoading) delay(POLL_INTERVAL.milliseconds)
                delay(SETTLE_DELAY.milliseconds)
            }
        }
    }

    /**
     * If the loaded page is an anti-bot challenge (e.g. Cloudflare serving its check at the requested URL),
     * reveal the WebView so the user can pass it and wait until the real page has replaced it.
     */
    private suspend fun awaitChallenge() {
        if (!browser.isLoading && !isChallenge()) return
        Logger.i(tag = TAG) { "challenge detected on ${browser.lastLoadedUrl?.loggableUrl()}, awaiting clearance…" }
        awaitingChallenge = true
        try {
            withTimeoutOrNull(LOGIN_TIMEOUT.milliseconds) {
                while (true) {
                    while (browser.isLoading || isChallenge()) delay(POLL_INTERVAL.milliseconds)
                    delay(SETTLE_DELAY.milliseconds)
                    if (!browser.isLoading && !isChallenge()) break
                }
            }
        } finally {
            awaitingChallenge = false
        }
        Logger.i(tag = TAG) { "challenge cleared on ${browser.lastLoadedUrl?.loggableUrl()}" }
    }

    private suspend fun isChallenge(): Boolean =
        withTimeoutOrNull(CHALLENGE_CHECK_TIMEOUT.milliseconds) {
            suspendCancellableCoroutine { cont ->
                browser.evaluate(SyncScripts.CHALLENGE_CHECK) { result ->
                    val normalized = result?.trim('"')
                    if (cont.isActive) cont.resume(normalized == "true" || normalized == "1")
                }
            }
        } ?: false

    private companion object {
        const val TAG = "ServiceWebView"
        const val POLL_INTERVAL = 300L
        const val SETTLE_DELAY = 600L
        const val LOAD_TIMEOUT = 30_000L
        const val LOAD_START_TIMEOUT = 5_000L
        const val BOUNCE_TIMEOUT = 20_000L
        const val CHALLENGE_CHECK_TIMEOUT = 2_000L
        const val SCRIPT_TIMEOUT = 25_000L
        const val LOGIN_TIMEOUT = 300_000L
        const val RESET_CANCEL = "window.__glCancel = false;"
        const val SET_CANCEL = "window.__glCancel = true;"
        const val CONSOLE_PREFIX = "[GL] "
        const val CONSOLE_LIMIT = 500
    }
}
