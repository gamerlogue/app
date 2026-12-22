package it.maicol07.gamerlogue.desktop

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.rememberWindowState
import androidx.navigation3.runtime.NavKey
import com.github.panpf.sketch.PlatformContext
import com.github.panpf.sketch.SingletonSketch
import dev.nucleusframework.application.NucleusApplicationScope
import dev.nucleusframework.application.SingleInstanceRestoreEffect
import dev.nucleusframework.autolaunch.AutoLaunch
import dev.nucleusframework.hidpi.applyLinuxHiDpiScale
import dev.nucleusframework.launcher.windows.WindowsJumpListManager
import dev.nucleusframework.widget.ExperimentalNucleusWidgetApi
import dev.nucleusframework.widget.isWidgetHostOnly
import dev.nucleusframework.window.material.MaterialDecoratedWindow
import dev.nucleusframework.window.material.MaterialTitleBar
import dev.nucleusframework.window.noWindowDrag
import dev.nucleusframework.window.styling.TitleBarStyle
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.common__back
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.ArrowBackW500Rounded
import it.maicol07.gamerlogue.AppRoot
import it.maicol07.gamerlogue.AppUi
import it.maicol07.gamerlogue.auth.AuthTokenProvider
import it.maicol07.gamerlogue.core.AppPreferences
import it.maicol07.gamerlogue.services.BackgroundSyncWindow
import it.maicol07.gamerlogue.services.SyncCoordinator
import it.maicol07.gamerlogue.services.SyncTray
import it.maicol07.gamerlogue.services.SyncTrigger
import it.maicol07.gamerlogue.ui.components.layout.GlobalErrorAction
import it.maicol07.gamerlogue.ui.components.layout.LocalWindowBackdropArea
import it.maicol07.gamerlogue.ui.components.layout.NotificationsAction
import it.maicol07.gamerlogue.ui.components.layout.SyncStatusAction
import it.maicol07.gamerlogue.ui.components.layout.WindowBackdrop
import it.maicol07.gamerlogue.ui.components.layout.WindowBackdropArea
import it.maicol07.gamerlogue.ui.components.layout.WindowTitleBarSearchField
import it.maicol07.gamerlogue.ui.components.layout.WindowTitleBarState
import it.maicol07.gamerlogue.ui.navigation.rememberAppNavigationState
import it.maicol07.gamerlogue.ui.navigation.rootTree.RootNavTree
import it.maicol07.gamerlogue.ui.theme.AppTheme
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

private val WINDOW_MIN_SIZE = DpSize(350.dp, 200.dp)
private val WINDOW_DEFAULT_WIDTH = 1000.dp
private val WINDOW_DEFAULT_HEIGHT = 860.dp
private val TITLE_BAR_HEIGHT = 48.dp

/** Leaves a margin around the search field and the icon buttons. */
private fun TitleBarStyle.tall() = copy(metrics = metrics.copy(height = TITLE_BAR_HEIGHT))

/** Must run before `nucleusApplication`: opens the log file, applies Linux HiDPI scaling and the AUMID for Jump Lists. */
fun initDesktopProcess() {
    installFileLog()
    applyLinuxHiDpiScale()
    WindowsJumpListManager.setProcessAppId()
}

/**
 * Desktop entry composition: keeps Koin and background hosts alive outside the main window so
 * closing to the tray completely unmounts the window, GPU surface, Compose tree and image cache.
 */
@OptIn(ExperimentalNucleusWidgetApi::class)
@Composable
fun NucleusApplicationScope.DesktopApp(args: Array<String>, icon: Painter) {
    registerDesktopWidgets()
    AppRoot {
        DesktopWidgetsRefreshEffect()
        if (!isWidgetHostOnly()) {
            DesktopAppShell(args, icon)
        }
    }
}

@Composable
private fun NucleusApplicationScope.DesktopAppShell(args: Array<String>, icon: Painter) {
    val startedAtLogin = remember(args) { AutoLaunch.wasStartedAtLogin(args) }
    var windowOpen by remember { mutableStateOf(!startedAtLogin) }
    var pendingDestination by remember { mutableStateOf<NavKey?>(null) }
    val navigationState = rememberAppNavigationState()
    var onboardingPage by rememberSaveable { mutableIntStateOf(0) }
    val windowState = rememberWindowState(width = WINDOW_DEFAULT_WIDTH, height = WINDOW_DEFAULT_HEIGHT)
    val titleBarState = remember { WindowTitleBarState() }

    val auth = koinInject<AuthTokenProvider>()
    val coordinator = koinInject<SyncCoordinator>()
    val session by auth.session.collectAsState()
    val preferences = koinInject<AppPreferences>()
    val windowBackdrop by preferences.windowBackdrop.collectAsState()
    val backdropBehindPages by preferences.windowBackdropBehindPages.collectAsState()
    val backdropArea = when {
        windowBackdrop == WindowBackdrop.NONE -> WindowBackdropArea.NONE
        backdropBehindPages -> WindowBackdropArea.APP
        else -> WindowBackdropArea.NAVIGATION
    }
    val theme by preferences.theme.collectAsState()
    val scope = rememberCoroutineScope()

    val openDestination: (NavKey) -> Unit = { target ->
        pendingDestination = target
        windowOpen = true
    }

    SingleInstanceRestoreEffect { windowOpen = true }
    LaunchedEffect(Unit) {
        onDeepLink { uri ->
            parseDesktopDeepLink(uri.toString())?.let { pendingDestination = it }
            windowOpen = true
        }
    }

    // Free decoded image bitmaps when hiding to the tray; the window itself is unmounted below.
    LaunchedEffect(windowOpen) {
        if (!windowOpen) {
            SingletonSketch.get(PlatformContext.INSTANCE).memoryCache.clear()
        }
    }

    if (windowOpen) {
        AppTheme {
            val onClose = { if (!isQuitting) windowOpen = false else exitApplication() }
            MaterialDecoratedWindow(
                title = "Gamerlogue",
                icon = icon,
                state = windowState,
                minimumSize = WINDOW_MIN_SIZE,
                nativeContextMenu = true,
                onCloseRequest = onClose,
            ) {
                DesktopTaskbarProgressEffect(nucleusWindow)
                Column(Modifier.fillMaxSize().windowGlass(windowBackdrop)) {
                    MaterialTitleBar(style = titleBarStyle(windowBackdrop).tall()) {
                        Row(
                            modifier = Modifier.align(Alignment.Start).padding(start = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (navigationState.backStack.size > 1) {
                                IconButton(
                                    onClick = navigationState::navigateBack,
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(
                                        Icons.ArrowBackW500Rounded,
                                        contentDescription = stringResource(Res.string.common__back),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Image(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("Gamerlogue", style = MaterialTheme.typography.titleSmall)
                        }

                        WindowTitleBarSearchField(
                            state = titleBarState,
                            onOpenGlobalSearch = {
                                val target = RootNavTree.GameList(null, null, null, null, null, null, null)
                                if (navigationState.backStack.lastOrNull() != target) {
                                    navigationState.backStack.add(target)
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .padding(horizontal = 8.dp)
                                .noWindowDrag(),
                        )

                        Row(
                            modifier = Modifier.align(Alignment.End).padding(end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SyncStatusAction(navigationState)
                            GlobalErrorAction()
                            if (session.isAuthenticated) {
                                NotificationsAction(navigationState)
                            }
                        }
                    }

                    DesktopWindowBackdrop(windowBackdrop, theme)

                    val density = LocalDensity.current
                    Box(
                        Modifier.weight(1f).onGloballyPositioned {
                            titleBarState.contentTop = with(density) { it.positionInWindow().y.toDp() }
                        },
                    ) {
                        CompositionLocalProvider(
                            LocalWindowBackdropArea provides backdropArea,
                        ) {
                            AppUi(
                                navigationState = navigationState,
                                onboardingPage = { onboardingPage },
                                onOnboardingPageChange = { onboardingPage = it },
                                openDestination = pendingDestination,
                                onDestinationConsume = { pendingDestination = null },
                                windowTitleBar = titleBarState,
                            )
                        }
                        ModalWindowChrome(titleBarState, onClose)
                    }
                }
            }
        }
    }

    SyncTray(
        icon = icon,
        onOpen = { windowOpen = true },
        onQuit = ::exitApplication,
    )
    BackgroundSyncWindow()
    DesktopLauncherEffect(onOpenDestination = openDestination)
    DesktopMacMenuBarEffect(
        onOpenDestination = openDestination,
        onSyncNow = {
            if (session.isAuthenticated) {
                scope.launch { coordinator.runDue(SyncTrigger.MANUAL, wishlist = true) }
            }
        },
        onQuit = ::exitApplication,
    )
}
