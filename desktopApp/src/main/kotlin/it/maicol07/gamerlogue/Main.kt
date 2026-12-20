package it.maicol07.gamerlogue

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.rememberWindowState
import com.github.panpf.sketch.util.setMainThreadChecker
import com.github.panpf.zoomimage.util.setMainThreadChecker as setZoomMainThreadChecker
import dev.nucleusframework.application.SingleInstanceRestoreEffect
import dev.nucleusframework.application.Window
import dev.nucleusframework.application.nucleusApplication
import gamerlogue.desktopapp.generated.resources.Res
import gamerlogue.desktopapp.generated.resources.app_icon
import it.maicol07.gamerlogue.services.BackgroundSyncWindow
import it.maicol07.gamerlogue.services.SyncTray
import it.maicol07.gamerlogue.services.isTraySupported
import org.jetbrains.compose.resources.painterResource

private val WindowMinSize = DpSize(350.dp, 200.dp)

fun main(args: Array<String>) {
    // Sketch and ZoomImage take the AWT event thread for the UI one; under Nucleus the UI runs on the
    // thread calling nucleusApplication, and both refuse to work off it.
    val uiThread = Thread.currentThread()
    val isUiThread = { Thread.currentThread() === uiThread }
    setMainThreadChecker(isUiThread)
    setZoomMainThreadChecker(isUiThread)

    nucleusApplication(args) {
        var visible by remember { mutableStateOf(true) }
        val icon = painterResource(Res.drawable.app_icon)
        // Launching the app again (packaged builds are single-instance) brings back the window hidden in the tray.
        SingleInstanceRestoreEffect { visible = true }
        Window(
            title = "Gamerlogue",
            icon = icon,
            state = rememberWindowState(width = 800.dp, height = 900.dp),
            visible = visible,
            // Closing hides it in the tray, where the background syncs go on; Quit there ends the app.
            // A system quit (logout, shutdown) must get through even when closing only hides the window.
            onCloseRequest = { if (isTraySupported && !isQuitting) visible = false else exitApplication() },
        ) {
            LaunchedEffect(nucleusWindow) { nucleusWindow.setMinimumSize(WindowMinSize) }
            App()
        }

        SyncTray(icon, onOpen = { visible = true }, onQuit = ::exitApplication)
        BackgroundSyncWindow()
    }
}
