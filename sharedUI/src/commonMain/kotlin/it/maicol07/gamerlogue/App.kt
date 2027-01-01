package it.maicol07.gamerlogue

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import co.touchlab.kermit.Logger
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.wrapped__ready
import gamerlogue.sharedui.generated.resources.wrapped__view
import it.maicol07.gamerlogue.auth.AuthHandler
import it.maicol07.gamerlogue.auth.AuthTokenProvider
import it.maicol07.gamerlogue.core.AppPreferences
import it.maicol07.gamerlogue.core.AppShortcutsEffect
import it.maicol07.gamerlogue.core.AppUpdate
import it.maicol07.gamerlogue.core.ExceptionReporter
import it.maicol07.gamerlogue.core.GitHubReleases
import it.maicol07.gamerlogue.core.LibraryChange
import it.maicol07.gamerlogue.core.LibraryChanges
import it.maicol07.gamerlogue.core.PushNotifications
import it.maicol07.gamerlogue.core.isDevVersion
import it.maicol07.gamerlogue.core.isNewerVersion
import it.maicol07.gamerlogue.core.rememberAppUpdater
import it.maicol07.gamerlogue.core.rememberInAppReview
import it.maicol07.gamerlogue.data.GameLibraryStatus
import it.maicol07.gamerlogue.di.KoinApp
import it.maicol07.gamerlogue.services.AccountSettingsSync
import it.maicol07.gamerlogue.services.ReminderScheduler
import it.maicol07.gamerlogue.services.Reminders
import it.maicol07.gamerlogue.services.SyncCoordinator
import it.maicol07.gamerlogue.services.SyncScheduler
import it.maicol07.gamerlogue.services.backup.BackupSchedule
import it.maicol07.gamerlogue.services.backup.BackupScheduler
import it.maicol07.gamerlogue.ui.components.AppUpdateDialog
import it.maicol07.gamerlogue.ui.components.InstallAppDialog
import it.maicol07.gamerlogue.ui.components.imageviewer.FullscreenOverlayHost
import it.maicol07.gamerlogue.ui.components.imageviewer.FullscreenOverlayState
import it.maicol07.gamerlogue.ui.components.imageviewer.LocalFullscreenOverlay
import it.maicol07.gamerlogue.ui.components.layout.AppScaffold
import it.maicol07.gamerlogue.ui.components.layout.GlobalExceptionBottomSheet
import it.maicol07.gamerlogue.ui.components.layout.LocalAppSnackbar
import it.maicol07.gamerlogue.ui.components.layout.LocalContentWidth
import it.maicol07.gamerlogue.ui.components.layout.LocalWindowTitleBar
import it.maicol07.gamerlogue.ui.components.layout.SnackbarAction
import it.maicol07.gamerlogue.ui.components.layout.WindowTitleBarState
import it.maicol07.gamerlogue.ui.navigation.AppNavDisplay
import it.maicol07.gamerlogue.ui.navigation.AppNavigationState
import it.maicol07.gamerlogue.ui.navigation.BrowserHistoryEffect
import it.maicol07.gamerlogue.ui.navigation.LocalNavigationState
import it.maicol07.gamerlogue.ui.navigation.TopLevelNavKeys
import it.maicol07.gamerlogue.ui.navigation.rememberAppNavigationState
import it.maicol07.gamerlogue.ui.navigation.rootTree.RootNavTree
import it.maicol07.gamerlogue.ui.theme.AppTheme
import it.maicol07.gamerlogue.ui.views.onboarding.OnboardingHost
import kotlinx.coroutines.flow.filter
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.todayIn
import org.koin.compose.KoinApplication
import org.koin.compose.koinInject
import org.koin.plugin.module.dsl.koinConfiguration
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Clock

/**
 * This function deliberately reads nothing from the back stack. Doing so would recompose it on every
 * push and pop, and with it [KoinApplication] — whose configuration is rebuilt on each recomposition,
 * re-providing the Koin composition locals and invalidating every `koinInject` / `koinViewModel` in
 * the tree. The current destination is read where it is used, inside the app shell and nav host.
 */
@Composable
fun App(
    authCallbackUri: String? = null,
    onAuthCallbackConsume: () -> Unit = {},
    openDestination: NavKey? = null,
    onDestinationConsume: () -> Unit = {},
) {
    val navigationState = rememberAppNavigationState()
    // Above the language key, which a language picked in the onboarding changes; read only by the onboarding.
    var onboardingPage by rememberSaveable { mutableIntStateOf(0) }

    AppRoot {
        AppUi(
            navigationState = navigationState,
            onboardingPage = { onboardingPage },
            onOnboardingPageChange = { onboardingPage = it },
            authCallbackUri = authCallbackUri,
            onAuthCallbackConsume = onAuthCallbackConsume,
            openDestination = openDestination,
            onDestinationConsume = onDestinationConsume,
        )
    }
}

/**
 * Starts the Koin graph and runs the non-UI background loops (push, sync, reminders, automatic backup).
 *
 * On desktop this wraps `nucleusApplication` above the main window, so closing the window to the tray
 * unmounts the entire UI tree and GPU surface while background jobs and the tray keep running.
 */
@Composable
fun AppRoot(content: @Composable () -> Unit) {
    KoinApplication(koinConfiguration<KoinApp>()) {
        PushNotificationsHost()
        BackgroundSyncHost()
        ReminderHost()
        AutomaticBackupHost()
        content()
    }
}

/**
 * The visible application UI, expected to run inside [AppRoot].
 */
@Composable
fun AppUi(
    navigationState: AppNavigationState,
    onboardingPage: () -> Int,
    onOnboardingPageChange: (Int) -> Unit,
    authCallbackUri: String? = null,
    onAuthCallbackConsume: () -> Unit = {},
    openDestination: NavKey? = null,
    onDestinationConsume: () -> Unit = {},
    windowTitleBar: WindowTitleBarState? = null,
) {
    CompositionLocalProvider(
        LocalNavigationState provides navigationState,
        LocalWindowTitleBar provides windowTitleBar,
    ) {
        AuthHandler(authCallbackUri, onAuthCallbackConsume)
        LocalNetworkAccess(koinInject<AppPreferences>().serverUrl.collectAsStateWithLifecycle().value)
        // A tapped notification, shortcut or widget, or a link. A tab is selected rather than stacked; the
        // notifications list lives under the profile, where its bell is.
        val currentOnDestinationConsume by rememberUpdatedState(onDestinationConsume)
        LaunchedEffect(openDestination) {
            val destination = openDestination ?: return@LaunchedEffect
            if (destination in TopLevelNavKeys) {
                navigationState.selectRoot(destination)
            } else {
                if (destination == RootNavTree.Notifications) navigationState.selectRoot(RootNavTree.Profile)
                navigationState.backStack.add(destination)
            }
            currentOnDestinationConsume()
        }
        BrowserHistoryEffect(navigationState)

        // Compose resources read the platform locale during composition, so an in-app language
        // change is only picked up by composing the tree again. Keyed here rather than higher up
        // so the Koin root survives; the cost is that navigation restarts at the root, which is
        // also what Android does on its own when AppCompat recreates the activity.
        val language by koinInject<AppPreferences>().language.collectAsStateWithLifecycle()
        val contentWidth by koinInject<AppPreferences>().contentWidth.collectAsStateWithLifecycle()
        key(language) {
            val fullscreenOverlay = remember { FullscreenOverlayState() }
            AppTheme {
                CompositionLocalProvider(
                    LocalContentWidth provides contentWidth,
                    LocalFullscreenOverlay provides fullscreenOverlay,
                ) {
                    Box {
                        AppScaffold {
                            Box(Modifier.padding(it)) {
                                AppNavDisplay(navigationState)

                                GlobalErrorHost()
                                WhatsNewHost(navigationState.backStack::add)
                                UpdateCheckHost()
                                InstallPromptHost()
                                ReviewPromptHost()
                                WrappedPromptHost(navigationState.backStack::add)
                                AppShortcutsEffect()
                            }
                        }
                        OnboardingHost(page = onboardingPage, onPageChange = onOnboardingPageChange)
                        FullscreenOverlayHost(fullscreenOverlay)
                    }
                }
            }
        }
    }
}

// Its own scope, so a sign-in or sign-out recomposes only this.
// Uses collectAsState (not collectAsStateWithLifecycle) because AppRoot runs outside any window on desktop.
@Composable
private fun PushNotificationsHost() {
    val session by koinInject<AuthTokenProvider>().session.collectAsState()
    // Asked once something would notify: a signed-in user's pushes and syncs, or an event followed signed out.
    val followsEvents by koinInject<Reminders>().followedEvents.collectAsState()
    // Not during the onboarding, which has its own page to ask.
    val onboardingDone by koinInject<AppPreferences>().onboardingDone.collectAsState()
    NotificationPermission(onboardingDone && (session.isAuthenticated || followsEvents.isNotEmpty()))
    val pushNotifications = koinInject<PushNotifications>()
    LaunchedEffect(pushNotifications) { pushNotifications.run() }
}

// Signed in: the background sync needs the library. It lasts as long as the app's composition, so on the desktop it
// goes on with the window hidden in the tray; on Android WorkManager runs the syncs once the activity is gone.
@Composable
private fun BackgroundSyncHost() {
    val session by koinInject<AuthTokenProvider>().session.collectAsState()
    if (!session.isAuthenticated) return
    val coordinator = koinInject<SyncCoordinator>()
    val scheduler = koinInject<SyncScheduler>()
    LaunchedEffect(coordinator, scheduler) { coordinator.watch(scheduler) }
    val accountSettings = koinInject<AccountSettingsSync>()
    LaunchedEffect(accountSettings, session.userId) { accountSettings.watch() }
}

// Takes the automatic backup when one is due, catching up a period the app was closed for; on Android WorkManager
// also runs it with the app gone. Off unless the user picked a folder and an interval.
@Composable
private fun AutomaticBackupHost() {
    val schedule = koinInject<BackupSchedule>()
    val scheduler = koinInject<BackupScheduler>()
    LaunchedEffect(schedule, scheduler) { schedule.watch(scheduler) }
}

// For as long as the app's composition lives, like the background sync; on Android WorkManager keeps the plan after.
@Composable
private fun ReminderHost() {
    val reminders = koinInject<Reminders>()
    val scheduler = koinInject<ReminderScheduler>()
    LaunchedEffect(reminders, scheduler) { reminders.watch(scheduler) }
}

// Opens the changelog once, on the first launch after an update, on the releases installed since the last launch.
// Skipped on local and development builds so they neither prompt nor overwrite the last seen release. A first install has no
// version to compare with, so it only stores its own; a failed fetch (offline) is only logged, and the next launch
// tries again.
@Composable
private fun WhatsNewHost(onOpen: (NavKey) -> Unit) {
    if (BuildConfig.APP_ENV == AppEnvironment.LOCAL || isDevVersion(BuildConfig.APP_VERSION)) return
    val preferences = koinInject<AppPreferences>()
    val releases = koinInject<GitHubReleases>()
    val currentOnOpen by rememberUpdatedState(onOpen)
    LaunchedEffect(preferences, releases) {
        val seen = preferences.lastSeenVersion
        if (seen != null && isNewerVersion(BuildConfig.APP_VERSION, seen)) {
            val hasNews = try {
                releases.since(seen).any { it.releaseNotes != null }
            } catch (e: CancellationException) {
                throw e
            } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
                Logger.w(e) { "Release notes fetch failed" }
                return@LaunchedEffect
            }
            if (hasNews) currentOnOpen(RootNavTree.Changelog(since = seen))
        }
        preferences.lastSeenVersion = BuildConfig.APP_VERSION
    }
}

// Asks at startup whether to install a newer release. Nobody asked for this check, so a failure (offline, rate
// limited) is only logged; the one in the settings reports it.
@Composable
private fun UpdateCheckHost() {
    val updater = rememberAppUpdater() ?: return
    val preferences = koinInject<AppPreferences>()
    var opened by remember { mutableStateOf<AppUpdate?>(null) }
    LaunchedEffect(updater) {
        if (!preferences.checkUpdatesOnStart.value) return@LaunchedEffect
        val update = try {
            updater.check()
        } catch (e: CancellationException) {
            throw e
        } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
            Logger.w(e) { "Update check failed" }
            null
        }
        opened = update
    }
    opened?.let { AppUpdateDialog(it, onDismiss = { opened = null }) }
}

// Web only: invites to install the app at startup until closed once; Settings → Updates keeps the invite.
@Composable
private fun InstallPromptHost() {
    val app = installableApp ?: return
    val preferences = koinInject<AppPreferences>()
    var open by remember { mutableStateOf(!preferences.installPromptDismissed) }
    if (open) {
        InstallAppDialog(app) {
            preferences.installPromptDismissed = true
            open = false
        }
    }
}

// A game just completed is when a rating is most likely positive. No throttling of our own: the store's quota
// already shows the prompt rarely, and ignores the call otherwise.
@Composable
private fun ReviewPromptHost() {
    val requestReview = rememberInAppReview() ?: return
    val libraryChanges = koinInject<LibraryChanges>()
    LaunchedEffect(requestReview, libraryChanges) {
        libraryChanges.changes
            .filter { it is LibraryChange.Saved && it.status == GameLibraryStatus.COMPLETED }
            .collect { requestReview() }
    }
}

// Offers the year's Wrapped once a year to a signed-in user: in December for the year ending, in January for the one
// just ended.
@Composable
private fun WrappedPromptHost(onOpen: (NavKey) -> Unit) {
    val session by koinInject<AuthTokenProvider>().session.collectAsStateWithLifecycle()
    val userId = session.userId?.takeIf { session.isAuthenticated } ?: return
    val preferences = koinInject<AppPreferences>()
    val snackbar = LocalAppSnackbar.current
    val currentOnOpen by rememberUpdatedState(onOpen)
    LaunchedEffect(userId) {
        val today = Clock.System.todayIn(TimeZoneContext.System.currentTimeZone())
        val year = when (today.month) {
            Month.DECEMBER -> today.year
            Month.JANUARY -> today.year - 1
            else -> return@LaunchedEffect
        }
        if (preferences.lastWrappedYear == year) return@LaunchedEffect
        preferences.lastWrappedYear = year
        snackbar.show(
            Res.string.wrapped__ready,
            year,
            action = SnackbarAction(Res.string.wrapped__view) { currentOnOpen(RootNavTree.Wrapped(userId, year)) },
        )
    }
}

@Composable
private fun GlobalErrorHost() {
    val reporter = koinInject<ExceptionReporter>()
    val errorState by reporter.state.collectAsStateWithLifecycle()
    errorState?.takeIf { it.sheetOpen }?.let { GlobalExceptionBottomSheet(it, reporter) }
}
