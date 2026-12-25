package it.maicol07.gamerlogue.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import dev.nucleusframework.webview.jsbridge.IJsMessageHandler
import dev.nucleusframework.webview.jsbridge.JsMessage
import dev.nucleusframework.webview.jsbridge.rememberWebViewJsBridge
import dev.nucleusframework.webview.web.LoadingState
import dev.nucleusframework.webview.web.WebView
import dev.nucleusframework.webview.web.WebViewNavigator
import dev.nucleusframework.webview.web.WebViewState
import dev.nucleusframework.webview.web.rememberWebViewNavigator
import dev.nucleusframework.webview.web.rememberWebViewState
import it.maicol07.gamerlogue.services.SyncScripts
import it.maicol07.gamerlogue.services.WebSession
import it.maicol07.gamerlogue.services.liveServiceCookies
import kotlinx.serialization.json.Json

/** Nucleus's own JS bridge object, which it injects in every page. */
private const val NUCLEUS_BRIDGE = "kmpJsBridge"

/**
 * The `GlBridge.call(method, data)` object the connector scripts expect, forwarding to Nucleus's bridge as a JSON
 * string, like Android's headless session does.
 */
private const val BRIDGE_SHIM = "window.${SyncScripts.BRIDGE_OBJECT} = window.${SyncScripts.BRIDGE_OBJECT} || " +
    "{ call: function(m, d) { window.$NUCLEUS_BRIDGE.callNative(m, JSON.stringify(d === undefined ? null : d)); } };"

private class NucleusWebViewBrowser(
    private val state: WebViewState,
    private val navigator: WebViewNavigator,
) : ServiceBrowser {
    override val lastLoadedUrl get() = state.lastLoadedUrl
    override val isLoading get() = state.isLoading

    override fun loadUrl(url: String) = navigator.loadUrl(url, emptyMap())

    override fun evaluate(script: String, onResult: (String?) -> Unit) =
        navigator.evaluateJavaScript(script) { onResult(it) }
}

// ponytail: no page console here (Nucleus exposes none), so the screen's technical details get no `[GL]` lines on
// desktop. Upgrade: forward console.log through the bridge if those logs are needed.
@Composable
actual fun rememberServiceWebViewHost(
    initialUrl: String,
    onClose: () -> Unit,
    flow: suspend (WebSession) -> Unit,
): ServiceWebViewHost {
    val state = rememberWebViewState(initialUrl)
    val navigator = rememberWebViewNavigator()
    val bridge = rememberWebViewJsBridge(navigator)
    val browser = remember(state, navigator) { NucleusWebViewBrowser(state, navigator) }
    val session = rememberServiceWebViewSession(browser, BRIDGE_SHIM, onClose, flow)

    LaunchedEffect(bridge, session) {
        for (method in listOf(SyncScripts.RESULT_METHOD, SyncScripts.PROGRESS_METHOD, SyncScripts.SKIP_METHOD)) {
            bridge.register(
                object : IJsMessageHandler {
                    override fun methodName() = method

                    override fun handle(message: JsMessage, navigator: WebViewNavigator?, callback: (String) -> Unit) {
                        session.onBridgeCall(method, Json.parseToJsonElement(message.params))
                    }
                },
            )
        }
    }
    DisposableEffect(state) {
        liveServiceCookies = state.cookieManager
        onDispose { if (liveServiceCookies === state.cookieManager) liveServiceCookies = null }
    }

    val webView: @Composable (Modifier) -> Unit = { modifier ->
        val progress = (state.loadingState as? LoadingState.Loading)?.progress ?: if (state.isLoading) 0f else 1f
        ServiceWebViewFrame(progress, modifier) {
            WebView(state, Modifier.fillMaxSize(), navigator, bridge)
        }
    }

    return ServiceWebViewHost(session, webView)
}
