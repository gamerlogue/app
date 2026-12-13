package it.maicol07.gamerlogue.services

import android.webkit.CookieManager
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.rememberNestedScrollInteropConnection
import com.parkwoocheol.composewebview.PlatformCookieManager
import com.parkwoocheol.composewebview.WebView

actual val isServiceSyncSupported: Boolean = true

actual suspend fun serviceCookies(url: String): Map<String, String> =
    PlatformCookieManager.getCookies(url).associate { it.name to it.value }

actual suspend fun clearServiceCookies(url: String) = PlatformCookieManager.removeCookies(url)

/**
 * Platform hook run right after the service-sync WebView is created.
 *
 * Android disables third-party cookies by default, which breaks store OAuth logins that post across
 * origins (e.g. PSN sign-in from my.account.sony.com to ca.account.sony.com — surfaces as a CORS error).
 */
fun configureServiceWebView(webView: WebView) {
    CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)
    // Let the WebView drive Compose nested scroll so it scrolls inside the draggable bottom sheet.
    webView.isNestedScrollingEnabled = true
}

/**
 * Lets the service-sync WebView cooperate with the surrounding draggable bottom sheet: it bridges the WebView's
 * nested scrolling into Compose, so the page scrolls its own content and only the leftover drag moves the sheet.
 */
@Composable
fun Modifier.webViewNestedScrollModifier(): Modifier = this.nestedScroll(rememberNestedScrollInteropConnection())
