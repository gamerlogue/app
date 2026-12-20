package it.maicol07.gamerlogue.desktop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import dev.nucleusframework.application.NucleusWindow
import dev.nucleusframework.taskbarprogress.tao.NucleusTaskbarProgress
import it.maicol07.gamerlogue.services.SyncCoordinator
import org.koin.compose.koinInject

/**
 * Mirrors background/manual sync progress onto the OS taskbar/Dock icon while the main window is open.
 */
@Composable
fun DesktopTaskbarProgressEffect(window: NucleusWindow) {
    if (!NucleusTaskbarProgress.isAvailable()) return
    val coordinator = koinInject<SyncCoordinator>()
    val running by coordinator.running.collectAsState()
    val queue by coordinator.queue.collectAsState()

    LaunchedEffect(window, running, queue) {
        val syncing = running.isNotEmpty() || !queue.isEmpty
        when {
            !syncing -> NucleusTaskbarProgress.hideProgress(window)
            queue.total > 1 -> NucleusTaskbarProgress.showProgress(
                window,
                (queue.done.toDouble() / queue.total.toDouble()).coerceIn(0.0, 1.0),
            )
            else -> NucleusTaskbarProgress.showIndeterminate(window)
        }
    }

    DisposableEffect(window) {
        onDispose { NucleusTaskbarProgress.hideProgress(window) }
    }
}
