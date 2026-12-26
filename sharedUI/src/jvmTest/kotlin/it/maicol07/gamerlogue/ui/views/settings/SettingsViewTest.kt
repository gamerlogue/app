package it.maicol07.gamerlogue.ui.views.settings

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.navigation3.runtime.NavKey
import at.released.igdbclient.IgdbClient
import at.released.igdbclient.IgdbEndpoint
import at.released.igdbclient.IgdbResult
import at.released.igdbclient.IgdbWebhookApi
import at.released.igdbclient.apicalypse.ApicalypseQuery
import at.released.igdbclient.error.IgdbHttpErrorResponse
import com.russhwolf.settings.MapSettings
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.profile__blocked_users
import gamerlogue.sharedui.generated.resources.settings__group_account
import gamerlogue.sharedui.generated.resources.settings__group_library
import gamerlogue.sharedui.generated.resources.settings__sync
import gamerlogue.sharedui.generated.resources.sync__share_settings
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.auth.AuthTokenProvider
import it.maicol07.gamerlogue.auth.AuthenticationHandler
import it.maicol07.gamerlogue.core.AppPreferences
import it.maicol07.gamerlogue.core.ExceptionReporter
import it.maicol07.gamerlogue.core.LocalNotifier
import it.maicol07.gamerlogue.core.NotificationChannel
import it.maicol07.gamerlogue.data.ProfileApi
import it.maicol07.gamerlogue.services.ReleaseReminders
import it.maicol07.gamerlogue.services.Reminders
import it.maicol07.gamerlogue.services.TestSession
import it.maicol07.gamerlogue.ui.components.layout.AppSnackbar
import it.maicol07.gamerlogue.ui.components.layout.LocalAppSnackbar
import it.maicol07.gamerlogue.ui.components.layout.LocalWindowTitleBar
import it.maicol07.gamerlogue.ui.components.layout.WindowTitleBarState
import it.maicol07.gamerlogue.ui.defaultPreferences
import it.maicol07.gamerlogue.ui.navigation.AppNavigationState
import it.maicol07.gamerlogue.ui.navigation.LocalNavigationState
import it.maicol07.gamerlogue.ui.navigation.rememberAppNavigationState
import it.maicol07.gamerlogue.ui.navigation.rootTree.RootNavTree
import it.maicol07.gamerlogue.ui.string
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import java.util.concurrent.atomic.AtomicReference

@OptIn(ExperimentalTestApi::class)
class SettingsViewTest : StringSpec({
    "the signed-in user shares the settings and reaches the blocked users from the account group" {
        runComposeUiTest {
            val preferences = defaultPreferences()
            val navigation = AtomicReference<AppNavigationState>()
            setContent { Host(preferences, userId = "1", navigation::set) }

            onNodeWithText(string(Res.string.sync__share_settings)).performClick()
            waitUntil { !preferences.shareSettings.value }
            onNodeWithText(string(Res.string.profile__blocked_users)).performClick()

            runOnIdle { navigation.get().backStack.last() shouldBe RootNavTree.BlockedUsers }
        }
    }

    "signed out there is no account group, and the sync settings are still there" {
        runComposeUiTest {
            val navigation = AtomicReference<AppNavigationState>()
            setContent { Host(defaultPreferences(), userId = null, navigation::set) }

            onNodeWithText(string(Res.string.settings__group_account)).assertDoesNotExist()
            onNodeWithText(string(Res.string.settings__group_library)).assertExists()
            onNodeWithText(string(Res.string.settings__sync)).performScrollTo().performClick()

            runOnIdle { navigation.get().backStack.last() shouldBe RootNavTree.SyncSettings }
        }
    }
})

/** The settings with what they read from Koin and from `App()`; the window's title bar takes the page bar's actions. */
@Composable
internal fun Host(preferences: AppPreferences, userId: String?, onNavigation: (AppNavigationState) -> Unit) {
    val koin = remember {
        val session = TestSession(userId)
        val settings = MapSettings()
        val releases = ReleaseReminders(settings, NoIgdb, session, NoNotifier)
        koinApplication {
            modules(
                module {
                    single { preferences }
                    single { ExceptionReporter() }
                    single<AuthTokenProvider> { session }
                    single { Reminders(settings, releases, NoNotifier, NoIgdb) }
                    single { SettingsViewModel(NoSignIn(session), session, ProfileApi(), get()) }
                }
            )
        }
    }
    KoinIsolatedContext(koin) {
        val navigation = rememberAppNavigationState()
        onNavigation(navigation)
        val scope = rememberCoroutineScope()
        CompositionLocalProvider(
            LocalNavigationState provides navigation,
            LocalAppSnackbar provides remember { AppSnackbar(SnackbarHostState(), scope) },
            LocalWindowTitleBar provides remember { WindowTitleBarState() },
        ) { SettingsView() }
    }
}

private class NoSignIn(session: AuthTokenProvider) : AuthenticationHandler(session) {
    override fun login() = error("No sign-in expected")
    override suspend fun logout() = error("No sign-out expected")
}

private object NoNotifier : LocalNotifier {
    override val isSupported = true
    override val openSystemSettings: (() -> Unit)? = null

    override suspend fun notify(channel: NotificationChannel, tag: String, title: String, text: String, target: NavKey?) =
        error("No notifications expected")
}

private object NoIgdb : IgdbClient {
    override val webhookApi: IgdbWebhookApi get() = error("No webhook requests expected")

    override suspend fun <T : Any> execute(
        endpoint: IgdbEndpoint<T>,
        query: ApicalypseQuery,
    ): IgdbResult<T, IgdbHttpErrorResponse> = error("No IGDB requests expected")
}
