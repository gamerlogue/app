package it.maicol07.gamerlogue.services

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.painter.Painter
import dev.nucleusframework.tray.Tray
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.sync__tray_open
import gamerlogue.sharedui.generated.resources.sync__tray_quit
import gamerlogue.sharedui.generated.resources.sync__tray_sync_now
import gamerlogue.sharedui.generated.resources.sync__tray_syncing
import gamerlogue.sharedui.generated.resources.sync__tray_tooltip
import it.maicol07.gamerlogue.auth.AuthTokenProvider
import it.maicol07.gamerlogue.ui.components.layout.syncingLabel
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/**
 * The tray icon that keeps Gamerlogue and its background syncs running even when the main window
 * is closed and unmounted.
 *
 * Uses menu-only [Tray] instead of `TrayApp` until Nucleus fixes re-entrant standalone popup
 * rendering during main-window frames (https://github.com/NucleusFramework/Nucleus/issues/1097).
 */
@Composable
fun SyncTray(
    icon: Painter,
    onOpen: () -> Unit,
    onQuit: () -> Unit,
) {
    val auth = koinInject<AuthTokenProvider>()
    val coordinator = koinInject<SyncCoordinator>()
    val scope = rememberCoroutineScope()

    val session by auth.session.collectAsState()
    val signedIn = session.isAuthenticated
    val running by coordinator.running.collectAsState()
    val queue by coordinator.queue.collectAsState()
    val bgRun by DesktopBackgroundWebHost.request.collectAsState()
    val syncing = running.isNotEmpty() || !queue.isEmpty || bgRun != null

    val openLabel = stringResource(Res.string.sync__tray_open)
    val syncNowLabel = stringResource(Res.string.sync__tray_sync_now)
    val quitLabel = stringResource(Res.string.sync__tray_quit)
    val tooltip = when {
        queue.current != null -> stringResource(Res.string.sync__tray_tooltip, syncingLabel(emptySet(), queue))
        syncing -> stringResource(Res.string.sync__tray_syncing)
        else -> "Gamerlogue"
    }

    val triggerSync = {
        if (signedIn && !syncing) {
            scope.launch { coordinator.runDue(SyncTrigger.MANUAL, wishlist = true) }
        }
    }

    Tray(
        icon = icon,
        tooltip = tooltip,
        primaryAction = onOpen,
    ) {
        Item(openLabel) { onOpen() }
        if (signedIn) {
            Item(syncNowLabel, isEnabled = !syncing) { triggerSync() }
        }
        Divider()
        Item(quitLabel) { onQuit() }
    }
}
