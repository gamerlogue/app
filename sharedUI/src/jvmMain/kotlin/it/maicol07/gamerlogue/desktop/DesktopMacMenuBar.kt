package it.maicol07.gamerlogue.desktop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.NavKey
import dev.nucleusframework.menu.macos.NativeKeyShortcut
import dev.nucleusframework.menu.macos.NativeMenuBar
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.desktop__menu_check_updates
import gamerlogue.sharedui.generated.resources.desktop__menu_preferences
import gamerlogue.sharedui.generated.resources.desktop__menu_sync_now
import gamerlogue.sharedui.generated.resources.desktop__menu_view
import gamerlogue.sharedui.generated.resources.desktop__menu_window
import gamerlogue.sharedui.generated.resources.nav__calendar
import gamerlogue.sharedui.generated.resources.nav__discover
import gamerlogue.sharedui.generated.resources.nav__library
import gamerlogue.sharedui.generated.resources.nav__profile
import gamerlogue.sharedui.generated.resources.sync__tray_quit
import it.maicol07.gamerlogue.auth.AuthTokenProvider
import it.maicol07.gamerlogue.ui.navigation.rootTree.RootNavTree
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/**
 * Installs the native macOS menu bar (no-op on Windows and Linux).
 */
@Composable
fun DesktopMacMenuBarEffect(
    onOpenDestination: (NavKey) -> Unit,
    onSyncNow: () -> Unit,
    onQuit: () -> Unit,
) {
    val signedIn by koinInject<AuthTokenProvider>().session.collectAsState()
    val preferencesLabel = stringResource(Res.string.desktop__menu_preferences)
    val checkUpdatesLabel = stringResource(Res.string.desktop__menu_check_updates)
    val syncNowLabel = stringResource(Res.string.desktop__menu_sync_now)
    val quitLabel = stringResource(Res.string.sync__tray_quit)
    val viewLabel = stringResource(Res.string.desktop__menu_view)
    val windowLabel = stringResource(Res.string.desktop__menu_window)
    val discoverLabel = stringResource(Res.string.nav__discover)
    val libraryLabel = stringResource(Res.string.nav__library)
    val calendarLabel = stringResource(Res.string.nav__calendar)
    val profileLabel = stringResource(Res.string.nav__profile)

    NativeMenuBar {
        Menu("Gamerlogue") {
            Item(preferencesLabel, shortcut = NativeKeyShortcut(",")) {
                onOpenDestination(RootNavTree.Settings)
            }
            Item(checkUpdatesLabel) {
                onOpenDestination(RootNavTree.UpdateSettings)
            }
            if (signedIn.isAuthenticated) {
                Separator()
                Item(syncNowLabel, shortcut = NativeKeyShortcut("r")) { onSyncNow() }
            }
            Separator()
            Item(quitLabel, shortcut = NativeKeyShortcut("q")) { onQuit() }
        }
        Menu(viewLabel) {
            Item(discoverLabel, shortcut = NativeKeyShortcut("1")) { onOpenDestination(RootNavTree.Discover) }
            Item(libraryLabel, shortcut = NativeKeyShortcut("2")) { onOpenDestination(RootNavTree.Library) }
            Item(calendarLabel, shortcut = NativeKeyShortcut("3")) { onOpenDestination(RootNavTree.Calendar) }
            Item(profileLabel, shortcut = NativeKeyShortcut("4")) { onOpenDestination(RootNavTree.Profile) }
        }
        Menu(windowLabel) {}
    }
}
