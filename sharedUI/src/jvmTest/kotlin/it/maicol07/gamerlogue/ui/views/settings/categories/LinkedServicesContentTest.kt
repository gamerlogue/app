package it.maicol07.gamerlogue.ui.views.settings.categories

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import at.released.igdbclient.IgdbClient
import at.released.igdbclient.IgdbEndpoint
import at.released.igdbclient.IgdbResult
import at.released.igdbclient.IgdbWebhookApi
import at.released.igdbclient.apicalypse.ApicalypseQuery
import at.released.igdbclient.error.IgdbHttpErrorResponse
import com.russhwolf.settings.PreferencesSettings
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.settings__service_connect
import gamerlogue.sharedui.generated.resources.settings__service_disconnect
import gamerlogue.sharedui.generated.resources.settings__service_handle_label
import gamerlogue.sharedui.generated.resources.settings__service_sync_wishlist
import gamerlogue.sharedui.generated.resources.settings__sync
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import it.maicol07.gamerlogue.core.AppPreferences
import it.maicol07.gamerlogue.core.ExceptionReporter
import it.maicol07.gamerlogue.core.LibraryChanges
import it.maicol07.gamerlogue.data.ProfileApi
import it.maicol07.gamerlogue.di.AppModule
import it.maicol07.gamerlogue.services.BackgroundWebHost
import it.maicol07.gamerlogue.services.EpicApi
import it.maicol07.gamerlogue.services.ExternalService
import it.maicol07.gamerlogue.services.GameMatcher
import it.maicol07.gamerlogue.services.LibrarySync
import it.maicol07.gamerlogue.services.MatchMemory
import it.maicol07.gamerlogue.services.NintendoApi
import it.maicol07.gamerlogue.services.PsnApi
import it.maicol07.gamerlogue.services.ReviewSyncState
import it.maicol07.gamerlogue.services.ReviewTranslations
import it.maicol07.gamerlogue.services.ServiceConnector
import it.maicol07.gamerlogue.services.SyncCoordinator
import it.maicol07.gamerlogue.services.SyncHistory
import it.maicol07.gamerlogue.services.SyncRunner
import it.maicol07.gamerlogue.services.TrackerSync
import it.maicol07.gamerlogue.services.UbisoftApi
import it.maicol07.gamerlogue.services.WebSession
import it.maicol07.gamerlogue.services.WishlistSyncState
import it.maicol07.gamerlogue.services.XboxApi
import it.maicol07.gamerlogue.services.settingsKey
import it.maicol07.gamerlogue.services.signedOutAccountSettings
import it.maicol07.gamerlogue.services.testSyncStorage
import it.maicol07.gamerlogue.ui.WithTestKoin
import it.maicol07.gamerlogue.ui.components.labelRes
import it.maicol07.gamerlogue.ui.defaultPreferences
import it.maicol07.gamerlogue.ui.string
import java.util.prefs.Preferences

// The screen's own wiring, on the real ViewModel and every real connector: the rows themselves are
// covered by ServiceItemTest, ServiceActionsTest and HandleDialogTest.
@OptIn(ExperimentalTestApi::class)
class LinkedServicesContentTest : StringSpec({
    "a service with a sign-in opens its connect flow" {
        runComposeUiTest {
            val rig = Rig()
            show(rig)

            onNodeWithText(string(ExternalService.STEAM.labelRes())).performScrollTo().performClick()

            rig.navigations shouldBe listOf("STEAM CONNECT")
        }
    }

    "a service with no sign-in asks for the handle, stores it and then connects" {
        runComposeUiTest {
            val rig = Rig()
            show(rig)

            onNodeWithText(string(ExternalService.STASH.labelRes())).performScrollTo().performClick()
            rig.navigations shouldBe emptyList()
            onNodeWithText(string(Res.string.settings__service_handle_label)).performTextInput("@player_one")
            onNodeWithText(string(Res.string.settings__service_connect)).performClick()

            rig.navigations shouldBe listOf("STASH CONNECT")
            rig.settings.getStringOrNull(ExternalService.STASH.settingsKey(ServiceConnector.HANDLE_KEY)) shouldBe
                "player_one"
        }
    }

    "a connected store keeps its actions closed until it is tapped" {
        runComposeUiTest {
            val rig = Rig()
            rig.settings.putBoolean(ExternalService.STEAM.settingsKey(SyncCoordinator.CONNECTED), true)
            show(rig)

            onNodeWithText(string(Res.string.settings__service_sync_wishlist)).assertDoesNotExist()
            onNodeWithText(string(ExternalService.STEAM.labelRes())).performScrollTo().performClick()
            onNodeWithText(string(Res.string.settings__service_sync_wishlist)).assertExists()
        }
    }

    "the sync settings open from the top of the list" {
        runComposeUiTest {
            val rig = Rig()
            show(rig)

            onNodeWithText(string(Res.string.settings__sync)).performClick()

            rig.navigations shouldBe listOf("sync settings")
        }
    }

    "disconnecting asks first, then forgets the link" {
        runComposeUiTest {
            val rig = Rig()
            rig.settings.putBoolean(ExternalService.STEAM.settingsKey(SyncCoordinator.CONNECTED), true)
            show(rig)

            onNodeWithContentDescription(string(Res.string.settings__service_disconnect)).performScrollTo().performClick()
            rig.settings.getBoolean(ExternalService.STEAM.settingsKey(SyncCoordinator.CONNECTED), false) shouldBe true
            onNodeWithText(string(Res.string.settings__service_disconnect)).performClick()
            waitForIdle()

            rig.settings.getBoolean(ExternalService.STEAM.settingsKey(SyncCoordinator.CONNECTED), false) shouldBe false
            rig.viewModel.uiState.value.services.getValue(ExternalService.STEAM).connected shouldBe false
        }
    }
})

@OptIn(ExperimentalTestApi::class)
private fun ComposeUiTest.show(rig: Rig) = setContent {
    // As in a preview, Sketch draws the trackers' logos without loading them: it would start their
    // requests only on Swing's event thread, which is not the one running the test's effects.
    CompositionLocalProvider(LocalInspectionMode provides true) {
        WithTestKoin(remember { defaultPreferences() }) {
            LinkedServicesContent(
                viewModel = rig.viewModel,
                navigateToSync = { service, action -> rig.navigations += "$service $action" },
                navigateToSyncSettings = { rig.navigations += "sync settings" },
                navigateToMatches = { rig.navigations += "$it matches" },
            )
        }
    }
}

/** The ViewModel on fresh settings; nothing here reaches IGDB, a store or a WebView. */
private class Rig {
    val navigations = mutableListOf<String>()
    val settings = PreferencesSettings(Preferences.userRoot().node("gamerlogue-tests/linked-services").apply { clear() })
    val viewModel: LinkedServicesViewModel

    init {
        val http = HttpClient(MockEngine { error("No requests expected") })
        val connectors = AppModule.provideConnectors(
            PsnApi(http),
            XboxApi(http),
            EpicApi(http),
            UbisoftApi(http),
            NintendoApi(http),
            settings,
        )
        val reporter = ExceptionReporter()
        val matcher = GameMatcher(NoIgdb, reporter, MatchMemory(testSyncStorage()))
        val library = LibrarySync(
            matcher,
            reporter,
            LibraryChanges(),
            ProfileApi(),
            WishlistSyncState(testSyncStorage()),
            defaultPreferences(),
        )
        val tracker = TrackerSync(testSyncStorage(), matcher, library)
        val reviews = ReviewSyncState(testSyncStorage())
        val translations = ReviewTranslations(settings, testSyncStorage())
        val runner = SyncRunner(connectors, settings, library, tracker, matcher, reviews, translations)
        val history = SyncHistory(testSyncStorage())
        val coordinator = SyncCoordinator(settings, runner, history, NoBackground, LibraryChanges(), signedOutAccountSettings())
        viewModel = LinkedServicesViewModel(
            connectors, settings, library, tracker, runner, coordinator, reviews, AppPreferences(settings), translations,
        )
    }
}

private object NoIgdb : IgdbClient {
    override val webhookApi: IgdbWebhookApi get() = error("No webhook requests expected")

    override suspend fun <T : Any> execute(
        endpoint: IgdbEndpoint<T>,
        query: ApicalypseQuery,
    ): IgdbResult<T, IgdbHttpErrorResponse> = error("No IGDB requests expected")
}

private object NoBackground : BackgroundWebHost {
    override suspend fun <T> withSession(block: suspend (WebSession) -> T): T = error("No background syncs expected")
}
