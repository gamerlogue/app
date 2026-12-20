package it.maicol07.gamerlogue.desktop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.NavKey
import dev.nucleusframework.core.runtime.NucleusApp
import dev.nucleusframework.launcher.linux.LauncherProperties
import dev.nucleusframework.launcher.linux.LinuxLauncherEntry
import dev.nucleusframework.launcher.macos.DockMenuItem
import dev.nucleusframework.launcher.macos.DockMenuListener
import dev.nucleusframework.launcher.macos.MacOsDockMenu
import dev.nucleusframework.launcher.windows.JumpListItem
import dev.nucleusframework.launcher.windows.WindowsBadgeManager
import dev.nucleusframework.launcher.windows.WindowsJumpListManager
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.nav__calendar
import gamerlogue.sharedui.generated.resources.nav__discover
import gamerlogue.sharedui.generated.resources.nav__library
import gamerlogue.sharedui.generated.resources.nav__settings
import it.maicol07.gamerlogue.auth.AuthTokenProvider
import it.maicol07.gamerlogue.core.UnreadNotifications
import it.maicol07.gamerlogue.ui.navigation.rootTree.RootNavTree
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

private const val DOCK_ID_DISCOVER = 1
private const val DOCK_ID_LIBRARY = 2
private const val DOCK_ID_CALENDAR = 3
private const val DOCK_ID_SETTINGS = 4

/**
 * Integrates Gamerlogue with platform launchers:
 * - Windows: taskbar Jump List tasks + unread notifications badge (in AppX/MSIX)
 * - macOS: Dock context menu
 * - Linux: Unity Launcher badge count
 */
@Composable
fun DesktopLauncherEffect(onOpenDestination: (NavKey) -> Unit) {
    val auth = koinInject<AuthTokenProvider>()
    val unread = koinInject<UnreadNotifications>()
    val session by auth.session.collectAsState()
    val unreadCount by unread.count.collectAsState()
    val badge = if (session.isAuthenticated) unreadCount else 0

    val discoverLabel = stringResource(Res.string.nav__discover)
    val libraryLabel = stringResource(Res.string.nav__library)
    val calendarLabel = stringResource(Res.string.nav__calendar)
    val settingsLabel = stringResource(Res.string.nav__settings)

    // Unread notification badge on Windows (AppX) and Linux (Unity Launcher).
    LaunchedEffect(badge) {
        if (WindowsBadgeManager.isAvailable) {
            WindowsBadgeManager.initialize()
            WindowsBadgeManager.setCount(badge)
        }
        if (LinuxLauncherEntry.isAvailable) {
            val appUri = LinuxLauncherEntry.appUri("${NucleusApp.appId}.desktop")
            LinuxLauncherEntry.update(
                appUri,
                LauncherProperties(
                    count = badge.toLong(),
                    countVisible = badge > 0,
                ),
            )
        }
    }

    // Windows Jump List tasks (clicking relaunches with the gamerlogue:// argument handled by onDeepLink).
    LaunchedEffect(discoverLabel, libraryLabel, calendarLabel, settingsLabel) {
        if (WindowsJumpListManager.isAvailable) {
            WindowsJumpListManager.setJumpList(
                tasks = listOf(
                    JumpListItem(title = discoverLabel, arguments = "gamerlogue://"),
                    JumpListItem(title = libraryLabel, arguments = "gamerlogue://library"),
                    JumpListItem(title = calendarLabel, arguments = "gamerlogue://calendar"),
                    JumpListItem(title = settingsLabel, arguments = "gamerlogue://settings"),
                ),
            )
        }
    }

    // macOS Dock menu.
    DisposableEffect(discoverLabel, libraryLabel, calendarLabel, settingsLabel, onOpenDestination) {
        if (MacOsDockMenu.isAvailable) {
            MacOsDockMenu.listener = DockMenuListener { id ->
                val destination: NavKey? = when (id) {
                    DOCK_ID_DISCOVER -> RootNavTree.Discover
                    DOCK_ID_LIBRARY -> RootNavTree.Library
                    DOCK_ID_CALENDAR -> RootNavTree.Calendar
                    DOCK_ID_SETTINGS -> RootNavTree.Settings
                    else -> null
                }
                if (destination != null) onOpenDestination(destination)
            }
            MacOsDockMenu.setDockMenu(
                listOf(
                    DockMenuItem(id = DOCK_ID_DISCOVER, title = discoverLabel),
                    DockMenuItem(id = DOCK_ID_LIBRARY, title = libraryLabel),
                    DockMenuItem(id = DOCK_ID_CALENDAR, title = calendarLabel),
                    DockMenuItem.separator(id = 100),
                    DockMenuItem(id = DOCK_ID_SETTINGS, title = settingsLabel),
                ),
            )
        }
        onDispose {
            if (MacOsDockMenu.isAvailable) {
                MacOsDockMenu.listener = null
                MacOsDockMenu.clearDockMenu()
            }
        }
    }
}
