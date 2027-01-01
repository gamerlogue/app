package it.maicol07.gamerlogue.ui.components.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationRailDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuite
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldLayout
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldValue
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.material3.adaptive.navigationsuite.rememberNavigationSuiteScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.common_undo
import gamerlogue.sharedui.generated.resources.library__removed
import gamerlogue.sharedui.generated.resources.library__review_saved
import gamerlogue.sharedui.generated.resources.library__saved_as
import it.maicol07.gamerlogue.NavigationBarContrastEnforced
import it.maicol07.gamerlogue.auth.AuthTokenProvider
import it.maicol07.gamerlogue.core.ExceptionReporter
import it.maicol07.gamerlogue.core.LibraryChange
import it.maicol07.gamerlogue.core.LibraryChanges
import it.maicol07.gamerlogue.core.UnreadNotifications
import it.maicol07.gamerlogue.core.safeRequest
import it.maicol07.gamerlogue.extensions.recreated
import it.maicol07.gamerlogue.installableApp
import it.maicol07.gamerlogue.ui.components.InstallAppDialog
import it.maicol07.gamerlogue.ui.navigation.LocalNavigationState
import it.maicol07.gamerlogue.ui.navigation.showsNavigationSuite
import org.jetbrains.compose.resources.StringResource
import org.koin.compose.koinInject

/**
 * App shell: owns only the genuinely global chrome — adaptive navigation and the snackbar host.
 * Each screen renders its own top bar (see [ScreenScaffold]).
 *
 * Navigation state is read here so changes invalidate only the shell below the Koin root.
 */
@Composable
fun AppScaffold(
    content: @Composable (PaddingValues) -> Unit
) {
    val navigationState = LocalNavigationState.current
    val layoutType = appNavigationSuiteType()
    // Immersive destinations hide the bar to give the flow the whole screen; a rail costs a strip of width
    // a wide window can spare, and those destinations show up beside a list there, where losing the rail
    // would leave the window without navigation at all.
    val showNavigation = navigationState.backStack.last().showsNavigationSuite ||
        layoutType == NavigationSuiteType.NavigationRail
    // Seeded from the current destination, otherwise the suite would animate out on a cold start
    // landing on a destination that hides it.
    val navigationSuiteState = rememberNavigationSuiteScaffoldState(
        if (showNavigation) NavigationSuiteScaffoldValue.Visible else NavigationSuiteScaffoldValue.Hidden
    )
    val snackbarScope = rememberCoroutineScope()
    val snackbar = remember { AppSnackbar(SnackbarHostState(), snackbarScope) }
    val signedIn = koinInject<AuthTokenProvider>().session.collectAsStateWithLifecycle().value.userId != null
    val unreadNotifications = koinInject<UnreadNotifications>()
    val unreadCount by unreadNotifications.count.collectAsStateWithLifecycle()
    val libraryChanges = koinInject<LibraryChanges>()
    val reporter = koinInject<ExceptionReporter>()
    var installOpen by remember { mutableStateOf(false) }
    NavigationBarContrastEnforced(!showNavigation)
    // The user's own library edits, wherever they come from, get a confirmation; a sync's writes don't.
    LaunchedEffect(libraryChanges) {
        libraryChanges.changes.collect { change ->
            when (change) {
                is LibraryChange.Saved -> snackbar.show(Res.string.library__saved_as, change.status.displayName)
                is LibraryChange.Removed -> snackbar.show(
                    Res.string.library__removed,
                    // An entry with a review was confirmed: its comments and likes wouldn't come back.
                    action = change.restorable?.takeUnless { it.hasReview }?.let { entry ->
                        SnackbarAction(Res.string.common_undo) {
                            val restored = entry.recreated()
                            if (reporter.safeRequest { restored.save() }.isOk) {
                                libraryChanges.notifyChanged(LibraryChange.Saved(entry.gameId, restored.status))
                            }
                        }
                    },
                )
                LibraryChange.Reviewed -> snackbar.show(Res.string.library__review_saved)
                is LibraryChange.BulkEdited, is LibraryChange.Unpushed, LibraryChange.Other -> Unit
            }
        }
    }
    LaunchedEffect(showNavigation) {
        if (showNavigation) navigationSuiteState.show() else navigationSuiteState.hide()
    }
    // On every navigation, throttled by the stale window, so the badge catches new notifications.
    LaunchedEffect(signedIn, navigationState.backStack.last()) {
        if (signedIn) unreadNotifications.refreshIfStale()
    }
    val badge = if (signedIn) unreadCount else 0
    // The layout rather than NavigationSuiteScaffold: its rail has no slot for the items kept at the bottom.
    Surface(
        color = if (LocalWindowBackdropArea.current == WindowBackdropArea.NONE) {
            NavigationSuiteScaffoldDefaults.containerColor
        } else {
            Color.Transparent
        },
        contentColor = NavigationSuiteScaffoldDefaults.contentColor,
    ) {
        NavigationSuiteScaffoldLayout(
            navigationSuite = {
                if (layoutType == NavigationSuiteType.NavigationRail) {
                    AppNavigationRail(navigationState, badge, installableApp?.let { { installOpen = true } })
                } else {
                    NavigationSuite(layoutType = layoutType) { appNavigationItems(navigationState, badge) }
                }
            },
            layoutType = layoutType,
            state = navigationSuiteState,
        ) {
            val navigationInsets = when {
                navigationSuiteState.currentValue == NavigationSuiteScaffoldValue.Hidden &&
                    !navigationSuiteState.isAnimating -> WindowInsets(0, 0, 0, 0)
                layoutType == NavigationSuiteType.NavigationRail ->
                    NavigationRailDefaults.windowInsets.only(WindowInsetsSides.Start)
                else -> NavigationBarDefaults.windowInsets.only(WindowInsetsSides.Bottom)
            }
            Box(Modifier.consumeWindowInsets(navigationInsets)) {
                CompositionLocalProvider(LocalAppSnackbar provides snackbar) {
                    Scaffold(
                        snackbarHost = { snackbar.Host() },
                        containerColor = pageContainerColor(MaterialTheme.colorScheme.background),
                        contentColor = MaterialTheme.colorScheme.onBackground,
                        content = content,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    )
                }
            }
        }
    }
    if (installOpen) installableApp?.let { InstallAppDialog(it, onDismiss = { installOpen = false }) }
}

/** Bar or rail, from the window size; shared so screens can drop what the rail already offers. */
@Composable
fun appNavigationSuiteType(): NavigationSuiteType =
    NavigationSuiteScaffoldDefaults.calculateFromAdaptiveInfo(currentWindowAdaptiveInfoV2())

/**
 * Per-screen chrome: an [AppTopBar] (with title, back button and the shared global-error action)
 * above the screen content. Wrap a destination's content in the nav layer so screens stay
 * navigation-free and each adaptive pane gets its own top bar.
 *
 * Pass [topBar] to replace the default bar entirely (e.g. with a search bar); it takes over from
 * [title] and [actions], so leave those out when you pass one.
 */
@Composable
fun ScreenScaffold(
    modifier: Modifier = Modifier,
    title: StringResource? = null,
    actions: @Composable RowScope.() -> Unit = {},
    topBar: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Scaffold(
        modifier = modifier,
        topBar = topBar ?: { AppTopBar(title, actions = actions) },
        containerColor = pageContainerColor(MaterialTheme.colorScheme.background),
        contentColor = MaterialTheme.colorScheme.onBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) { content() }
    }
}
