package it.maicol07.gamerlogue.services

import kotlinx.coroutines.withTimeoutOrNull
import kotlin.concurrent.Volatile
import kotlin.time.Duration.Companion.seconds

/** The store session in the WebView cookies is gone: only the user can sign in again, in the app. */
class LoginRequiredException(service: ExternalService) : IllegalStateException("$service needs a new sign-in")

/** An anti-bot check (Cloudflare's) the WebView nobody sees didn't pass: opening the service in the app passes it. */
class CheckRequiredException(service: ExternalService) : IllegalStateException("$service needs a browser check")

/** Hosts the WebView of the syncs nobody watches (see [SyncCoordinator]). */
interface BackgroundWebHost {
    /** Runs [block] on a fresh session in a WebView nobody sees, released afterwards. */
    suspend fun <T> withSession(block: suspend (WebSession) -> T): T
}

/**
 * A session nobody watches: a missing sign-in fails fast with [LoginRequiredException], and an anti-bot check that
 * doesn't pass with [CheckRequiredException], instead of waiting for the user; a push that asks for confirmation sends
 * nothing. [onStep] hears where the sync is, for the app to show; on Android also from the WebView's JavaBridge thread,
 * where the scripts report their progress, hence the volatile fields.
 */
internal class UnattendedSession(
    private val session: WebSession,
    private val onStep: (SyncStep) -> Unit,
) : WebSession by session {
    @Volatile private var stage: SyncStage? = null

    /** The games written before the current batch and in all; null outside a batch. */
    @Volatile private var batch: Pair<Int, Int>? = null

    init {
        session.onScriptProgress(::scriptProgress)
    }

    /** A script counts the games of its own batch only. */
    private fun scriptProgress(done: Int, total: Int) {
        val (before, all) = batch?.takeIf { stage == SyncStage.WRITING } ?: (0 to total)
        step(stage ?: SyncStage.READING, if (all > 0) (before + done).coerceAtMost(all) else done, all)
    }

    private fun step(stage: SyncStage, done: Int = 0, total: Int = 0) {
        this.stage = stage
        onStep(SyncStep(stage, done, total))
    }

    override suspend fun <T> read(source: DataSource<T>, phase: SyncPhase): T {
        step(if (phase == SyncPhase.WRITING) SyncStage.WRITING else SyncStage.READING)
        return session.read(source, phase)
    }

    override suspend fun run(step: WebStep): List<ExternalGameRef> {
        // A batch already set the counts of this write.
        if (stage != SyncStage.WRITING) step(SyncStage.WRITING)
        return session.run(step)
    }

    override fun reportProgress(done: Int, total: Int) {
        session.reportProgress(done, total)
        step(stage ?: SyncStage.WRITING, done, total)
    }

    override fun beginBatch(index: Int, count: Int, completed: Int, total: Int, size: Int) {
        session.beginBatch(index, count, completed, total, size)
        batch = completed to total
        step(SyncStage.WRITING, completed, total)
    }

    override fun finishBatch(done: Int, total: Int) {
        session.finishBatch(done, total)
        step(SyncStage.WRITING, done, total)
    }

    override fun endBatch() {
        session.endBatch()
        batch = null
    }

    override suspend fun awaitLogin(connector: ServiceConnector) {
        step(SyncStage.SIGNING_IN)
        // One WebView serves every service of a run, so it may still be on the previous one's page: open this one's
        // sign-in page, which a stored session moves past by itself.
        // ponytail: a headless session loads it once more in its own awaitLogin; a second or so per service.
        withTimeoutOrNull(LOGIN_WAIT) {
            session.read(DataSource.Web(WebStep(connector.loginUrl, SyncScripts.wrap("")), parse = {}), SyncPhase.LOGGED_IN)
            session.awaitLogin(connector)
        } ?: throw when (withTimeoutOrNull(ANSWER_WAIT) { session.isChallenge() }) {
            // The session's own wait for the check to pass outlasts this one, so it never gets to tell the two apart.
            true -> CheckRequiredException(connector.service)
            false -> LoginRequiredException(connector.service)
            // A WebView that stopped running scripts never answers: it says nothing about the sign-in.
            null -> ServiceReadException("${connector.service} page stopped responding")
        }
    }

    override suspend fun confirmPush(games: List<LibrarySync.OutgoingGame>): List<LibrarySync.OutgoingGame> = emptyList()

    private companion object {
        /** A stored session moves past the login page within seconds (see HeadlessWebSession.awaitLogin). */
        val LOGIN_WAIT = 30.seconds

        /** A live page answers a script at once. */
        val ANSWER_WAIT = 5.seconds
    }
}
