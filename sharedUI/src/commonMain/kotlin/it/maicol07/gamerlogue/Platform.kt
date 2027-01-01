package it.maicol07.gamerlogue

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ClipEntry
import it.maicol07.gamerlogue.ui.components.layout.WindowBackdrop

@Composable
expect fun SystemBarsVisible(visible: Boolean)

/** Applies the system scrim drawn behind a transparent navigation bar. No-op where the platform has no such bar. */
@Composable
expect fun NavigationBarContrastEnforced(enforced: Boolean)

@Composable
expect fun appLanguageSettingsOpener(): () -> Unit

expect fun clipEntryFor(string: String): ClipEntry

/**
 * The seed color derived from the system palette (Android 12+ wallpaper colors, the desktop accent color), or null where the
 * platform has none — the app then falls back to its own brand seed.
 */
@Composable
expect fun deviceSeedColor(): Color?

/** The materials the system can draw behind the app's window; only [WindowBackdrop.NONE] where it has none. */
expect val supportedWindowBackdrops: List<WindowBackdrop>

/**
 * Applies the in-app language override; null restores the language the system picked.
 *
 * Compose resources resolve strings against `Locale.current`, which is platform state rather than a
 * composition local, so the override has to be pushed down to the platform. No-op on web, where the
 * browser owns the language.
 *
 * @param tag an IETF BCP 47 language tag, e.g. `it`.
 */
expect fun applyAppLanguage(tag: String?)

/** Whether the app runs on an Android emulator, which reaches the host machine through `10.0.2.2`. */
expect val isAndroidEmulator: Boolean

/** What a web visitor's device can install in place of the browser tab: [PWA] where no native build runs. */
enum class InstallableApp { ANDROID, WINDOWS, MACOS, LINUX, IOS_PWA, PWA }

/**
 * The app the device running the web app can install; null outside the web, and where the web app, installed,
 * already runs on its own (iOS and the [InstallableApp.PWA] systems, which have no native build).
 */
expect val installableApp: InstallableApp?

/**
 * Asks for the platform's local network permission while [serverUrl] points at a LAN host, which the OS would
 * otherwise block. No-op where the platform has no such permission.
 */
@Composable
expect fun LocalNetworkAccess(serverUrl: String)

/**
 * Asks for the permission to post notifications once a user is signed in, since only they get push notifications.
 * No-op where the platform needs no such permission.
 */
@Composable
expect fun NotificationPermission(signedIn: Boolean)

/** Asks for the permission to post notifications; null where the platform needs none or it is already granted. */
@Composable
expect fun rememberNotificationPermissionRequest(): (() -> Unit)?
