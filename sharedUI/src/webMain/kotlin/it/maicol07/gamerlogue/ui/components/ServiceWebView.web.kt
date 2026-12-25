package it.maicol07.gamerlogue.ui.components

import androidx.compose.runtime.Composable
import it.maicol07.gamerlogue.services.WebSession

// Never reached: isServiceSyncSupported is false on web, so no screen opens a service WebView there.
@Composable
actual fun rememberServiceWebViewHost(
    initialUrl: String,
    onClose: () -> Unit,
    flow: suspend (WebSession) -> Unit,
): ServiceWebViewHost = throw UnsupportedOperationException("Service sync is not supported on web")
