package it.maicol07.gamerlogue.services

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import dev.nucleusframework.application.Window
import it.maicol07.gamerlogue.ui.components.WebSession
import it.maicol07.gamerlogue.ui.components.rememberServiceWebViewHost
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * Background syncs on the desktop. Each run gets its own hidden window from [BackgroundSyncWindow], which the app
 * composes next to its main window: the system WebView runs the page's scripts there without showing it.
 */
object DesktopBackgroundWebHost : BackgroundWebHost {
    /** The run waiting for the off-screen window; null when none is. */
    internal val request = MutableStateFlow<(suspend (WebSession) -> Unit)?>(null)

    override suspend fun <T> withSession(block: suspend (WebSession) -> T): T {
        val result = CompletableDeferred<T>()
        request.value = { session ->
            // The WebView loses a navigation asked for before its first page is in, and the run would then sit on the
            // blank page until its sign-in times out.
            withTimeoutOrNull(FIRST_PAGE_WAIT) { while (session.currentUrl == null) delay(FIRST_PAGE_POLL) }
            // Hand the outcome, a failure included, back to the caller waiting on another coroutine.
            try {
                result.complete(block(session))
            } catch (error: CancellationException) {
                result.cancel(error)
                throw error
            } catch (@Suppress("TooGenericExceptionCaught") error: Exception) {
                result.completeExceptionally(error)
            }
        }
        return try {
            result.await()
        } finally {
            request.value = null
        }
    }
}

/** The window of [DesktopBackgroundWebHost]: created while a run needs it, never shown. */
@Composable
fun BackgroundSyncWindow() {
    val run by DesktopBackgroundWebHost.request.collectAsState()
    run?.let { block ->
        key(block) {
            Window(onCloseRequest = {}, visible = false, focusable = false) {
                rememberServiceWebViewHost(ABOUT_BLANK, onClose = {}, flow = block).webView(Modifier.fillMaxSize())
            }
        }
    }
}

private const val ABOUT_BLANK = "about:blank"
private val FIRST_PAGE_WAIT = 10.seconds
private val FIRST_PAGE_POLL = 100.milliseconds
