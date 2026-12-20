package it.maicol07.gamerlogue.ui.components.imageviewer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import co.touchlab.kermit.Logger
import dev.nucleusframework.share.ShareSheet
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.readRawBytes
import it.maicol07.gamerlogue.extensions.runCatchingCancellable
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

/** Whether the platform has a native share sheet; elsewhere the viewer offers "copy link" alone. */
val isShareSupported: Boolean get() = ShareSheet.isSupported

/** Opens the platform share sheet with the given [url][String] via Nucleus's unified KMP ShareSheet. */
@Composable
fun rememberShareUrl(): (url: String) -> Unit {
    val scope = rememberCoroutineScope()
    return remember(scope) {
        { url ->
            // UNDISPATCHED preserves the browser user-gesture context required by navigator.share on the web.
            scope.launch(start = CoroutineStart.UNDISPATCHED) {
                runCatchingCancellable { ShareSheet.share { url(url) } }
                    .onFailure { Logger.w(it) { "Share failed for $url" } }
            }
        }
    }
}

/**
 * Saves image bytes as the given file name where the platform keeps user images: the gallery on
 * Android (asking for storage access first on Android 8-9), a save dialog on desktop, a download on
 * web. Returns false when the user cancelled or denied access; failures throw.
 */
@Composable
expect fun rememberSaveImage(): suspend (bytes: ByteArray, fileName: String) -> Boolean

/** Plain client for image bytes: none of the API clients' auth or JSON setup applies to the image CDN. */
private val imageHttpClient by lazy { HttpClient { expectSuccess = true } }

internal suspend fun downloadImageBytes(url: String): ByteArray = imageHttpClient.get(url).readRawBytes()

/** File name for a saved image: the last URL segment, e.g. `co1wyy.jpg`. */
internal fun imageFileName(url: String): String = url.substringAfterLast('/').substringBefore('?')
