package it.maicol07.gamerlogue.services

import dev.nucleusframework.webview.cookie.CookieManager

actual val isServiceSyncSupported: Boolean = true

/**
 * The cookie store of the service WebView on screen: Nucleus reaches the engine's cookies (WebView2, WKWebView,
 * WebKitGTK) only through a live WebView, so the host sets this while it is shown.
 */
internal var liveServiceCookies: CookieManager? = null

actual suspend fun serviceCookies(url: String): Map<String, String> =
    liveServiceCookies?.getCookies(url)?.associate { it.name to it.value }.orEmpty()

// ponytail: a no-op with no service WebView open (disconnect from settings), as with JCEF before; the store's
// session then lasts until its cookies expire. Upgrade: clear them on the next WebView's creation.
actual suspend fun clearServiceCookies(url: String) {
    liveServiceCookies?.removeCookies(url)
}
