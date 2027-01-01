@file:OptIn(ExperimentalWasmJsInterop::class)

package it.maicol07.gamerlogue

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ClipEntry
import com.raedghazal.kotlinx_datetime_ext.Locale
import com.raedghazal.kotlinx_datetime_ext.initPlatformLocales
import it.maicol07.gamerlogue.ui.components.layout.WindowBackdrop

@Composable
actual fun SystemBarsVisible(visible: Boolean) {
    // No-op on web
}

@Composable
actual fun NavigationBarContrastEnforced(enforced: Boolean) {
    // No-op on web
}

@JsModule("date-fns/locale/en-US")
external object DateFnsLocaleEn : JsAny

@JsModule("date-fns/locale/it")
external object DateFnsLocaleIt : JsAny

// ponytail: the library's `external class DateFnsLocale` has no @JsModule, so Wasm casts compile to
// `instanceof DateFnsLocale` against a global that doesn't exist. date-fns locales are plain objects,
// so aliasing the global to Object makes the check pass. Drop once the library binds the class properly.
private fun defineDateFnsLocaleGlobal(): Unit = js("globalThis.DateFnsLocale = Object")

fun webAppInit() {
    defineDateFnsLocaleGlobal()
    Locale.initPlatformLocales(DateFnsLocaleEn, DateFnsLocaleIt)
}

@Composable
actual fun appLanguageSettingsOpener(): () -> Unit = {
    // No-op on web, as the language is determined by the browser settings
}

actual fun clipEntryFor(string: String) = ClipEntry.withPlainText(string)

@Composable
actual fun deviceSeedColor(): Color? = null // No system palette on web

actual fun applyAppLanguage(tag: String?) {
    // No-op on web: the browser decides the language, as it does for the rest of the page.
}

actual val supportedWindowBackdrops = listOf(WindowBackdrop.NONE)

actual val isAndroidEmulator = false

// iPadOS reports itself as a Mac, told apart by its touch screen. Android's user agent also says Linux, so it goes
// first; ChromeOS runs the Android app. A web app already installed (standalone) needs no invite to install itself.
private fun devicePlatform(): String = js(
    """(/iPhone|iPad|iPod/.test(navigator.userAgent) || (navigator.platform === 'MacIntel' && navigator.maxTouchPoints > 1))
        ? (navigator.standalone || matchMedia('(display-mode: standalone)').matches ? '' : 'ios')
        : /Android|CrOS/.test(navigator.userAgent) ? 'android'
        : /Windows/.test(navigator.userAgent) ? 'windows'
        : /Macintosh/.test(navigator.userAgent) ? 'macos'
        : /Linux/.test(navigator.userAgent) ? 'linux'
        : matchMedia('(display-mode: standalone)').matches ? '' : 'pwa'"""
)

actual val installableApp: InstallableApp? = when (devicePlatform()) {
    "ios" -> InstallableApp.IOS_PWA
    "android" -> InstallableApp.ANDROID
    "windows" -> InstallableApp.WINDOWS
    "macos" -> InstallableApp.MACOS
    "linux" -> InstallableApp.LINUX
    "pwa" -> InstallableApp.PWA
    else -> null
}

@Composable
actual fun LocalNetworkAccess(serverUrl: String) = Unit

@Composable
actual fun NotificationPermission(signedIn: Boolean) = Unit

@Composable
actual fun rememberNotificationPermissionRequest(): (() -> Unit)? = null
