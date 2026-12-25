package it.maicol07.gamerlogue.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import co.touchlab.kermit.Logger
import com.parkwoocheol.composewebview.ComposeWebView
import com.parkwoocheol.composewebview.WebViewController
import com.parkwoocheol.composewebview.WebViewState
import com.parkwoocheol.composewebview.client.onConsoleMessage
import com.parkwoocheol.composewebview.client.onProgressChanged
import com.parkwoocheol.composewebview.client.rememberWebChromeClient
import com.parkwoocheol.composewebview.rememberWebViewController
import com.parkwoocheol.composewebview.rememberWebViewJsBridge
import com.parkwoocheol.composewebview.rememberWebViewState
import it.maicol07.gamerlogue.services.SyncScripts
import it.maicol07.gamerlogue.services.WebSession
import it.maicol07.gamerlogue.services.configureServiceWebView
import it.maicol07.gamerlogue.services.webViewNestedScrollModifier
import kotlinx.serialization.json.JsonElement

/** WebView page-load progress value (0..100) meaning fully loaded. */
private const val PROGRESS_COMPLETE = 100

private class ComposeWebViewBrowser(
    private val controller: WebViewController,
    private val state: WebViewState,
) : ServiceBrowser {
    override val lastLoadedUrl get() = state.lastLoadedUrl
    override val isLoading get() = state.isLoading

    override fun loadUrl(url: String) = controller.loadUrl(url)

    override fun evaluate(script: String, onResult: (String?) -> Unit) =
        controller.evaluateJavascript(script) { onResult(it) }
}

@Composable
actual fun rememberServiceWebViewHost(
    initialUrl: String,
    onClose: () -> Unit,
    flow: suspend (WebSession) -> Unit,
): ServiceWebViewHost {
    val controller = rememberWebViewController()
    val state = rememberWebViewState(initialUrl)
    val bridge = rememberWebViewJsBridge(
        jsObjectName = SyncScripts.BRIDGE_OBJECT,
        nativeInterfaceName = SyncScripts.BRIDGE_NATIVE,
    )
    val browser = remember(controller, state) { ComposeWebViewBrowser(controller, state) }
    val session = rememberServiceWebViewSession(browser, bridge.jsScript, onClose, flow)
    var progress by remember { mutableIntStateOf(0) }
    val chromeClient = rememberWebChromeClient {
        onConsoleMessage { _, message ->
            Logger.i(tag = "ServiceWebView") { "JS: ${message.message}" }
            session.recordConsole(message.message)
            false
        }
        onProgressChanged { _, p -> progress = p }
    }

    LaunchedEffect(bridge, session) {
        // Accept a JsonElement (never a typed String): the connector scripts deliver an object, array or
        // scalar, and decoding to a String would throw on the object/array shapes.
        for (method in listOf(SyncScripts.RESULT_METHOD, SyncScripts.PROGRESS_METHOD, SyncScripts.SKIP_METHOD)) {
            bridge.register<JsonElement, Boolean>(method) { json ->
                session.onBridgeCall(method, json)
                true
            }
        }
    }

    val webView: @Composable (Modifier) -> Unit = { modifier ->
        ServiceWebViewFrame(progress / PROGRESS_COMPLETE.toFloat(), modifier) {
            ComposeWebView(
                state = state,
                controller = controller,
                jsBridge = bridge,
                chromeClient = chromeClient,
                onCreated = ::configureServiceWebView,
                // Bridge nested scroll so the page scrolls within the sheet, which stays draggable.
                modifier = Modifier.fillMaxSize().webViewNestedScrollModifier(),
            )
        }
    }

    return ServiceWebViewHost(session, webView)
}
