package it.maicol07.gamerlogue

import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ClipEntry
import dev.nucleusframework.systemcolor.systemAccentColor
import java.awt.datatransfer.StringSelection
import java.util.Locale

@Suppress("EmptyMethod")
@Composable
actual fun SystemBarsVisible(visible: Boolean) {
    // No-op on JVM
}

@Suppress("EmptyMethod")
@Composable
actual fun NavigationBarContrastEnforced(enforced: Boolean) {
    // No-op on JVM
}

@Composable
actual fun appLanguageSettingsOpener(): () -> Unit = {}

@OptIn(ExperimentalComposeUiApi::class)
actual fun clipEntryFor(string: String) = ClipEntry(StringSelection(string))

@Composable
actual fun deviceSeedColor(): Color? = systemAccentColor()

/** Captured before any override, so passing null can restore what the OS reported. */
private val systemLocale: Locale = Locale.getDefault()

actual fun applyAppLanguage(tag: String?) {
    Locale.setDefault(if (tag == null) systemLocale else Locale.forLanguageTag(tag))
}

actual val isAndroidEmulator = false

actual val installableApp: InstallableApp? = null

@Composable
actual fun LocalNetworkAccess(serverUrl: String) = Unit

@Composable
actual fun NotificationPermission(signedIn: Boolean) = Unit

@Composable
actual fun rememberNotificationPermissionRequest(): (() -> Unit)? = null
