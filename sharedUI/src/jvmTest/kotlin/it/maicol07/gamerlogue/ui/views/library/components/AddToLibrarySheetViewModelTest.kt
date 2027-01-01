package it.maicol07.gamerlogue.ui.views.library.components

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import at.released.igdbclient.IgdbClient
import at.released.igdbclient.IgdbEndpoint
import at.released.igdbclient.IgdbWebhookApi
import at.released.igdbclient.apicalypse.ApicalypseQuery
import at.released.igdbclient.model.Game
import at.released.igdbclient.model.Platform
import com.russhwolf.settings.PreferencesSettings
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.core.AppPreferences
import it.maicol07.gamerlogue.core.ExceptionReporter
import it.maicol07.gamerlogue.data.GameLibraryStatus
import it.maicol07.gamerlogue.data.LibraryEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import java.time.Instant
import java.util.UUID
import java.util.prefs.Preferences

// The ViewModel's init block loads game editions via IgdbClient (see AddToLibrarySheetViewModel);
// this fake lets it fail harmlessly (caught by safeRequest) without a real IGDB backend.
private val fakeIgdbClient = object : IgdbClient {
    override val webhookApi: IgdbWebhookApi get() = error("not used in test")
    override suspend fun <T : Any> execute(
        endpoint: IgdbEndpoint<T>,
        query: ApicalypseQuery,
    ): Nothing = error("not used in test")
}

@OptIn(ExperimentalCoroutinesApi::class)
class AddToLibrarySheetViewModelTest : StringSpec({
    val preferences = Preferences.userRoot().node("gamerlogue-tests/${UUID.randomUUID()}")
    beforeTest {
        Dispatchers.setMain(StandardTestDispatcher())
        startKoin {
            modules(
                module {
                    single { ExceptionReporter() }
                    single<IgdbClient> { fakeIgdbClient }
                    single { AppPreferences(PreferencesSettings(preferences)) }
                }
            )
        }
    }
    afterTest {
        Dispatchers.resetMain()
        stopKoin()
    }
    afterSpec { preferences.removeNode() }

    "saveEntry without a selected status sets an error and skips save" {
        runTest {
            // Released: an unreleased game preselects the backlog, so the status would never be missing.
            val game = Game(id = 1L, first_release_date = Instant.EPOCH)
            val viewModel = AddToLibrarySheetViewModel(
                game = game,
                existingEntry = null,
                ownedPlatformIds = emptyList()
            )

            @Suppress("CanBeVal")
            var savedEntry = false

            viewModel.saveEntry { savedEntry = true }
            advanceUntilIdle()

            viewModel.error.shouldNotBeNull()
            savedEntry shouldBe false
            viewModel.saveLoading shouldBe false
        }
    }

    "owning the game on a platform owns it and selects the platform; not owning it clears them" {
        runTest {
            val pc = Platform(id = 6L, name = "PC (Microsoft Windows)")
            val game = Game(id = 1L, first_release_date = Instant.EPOCH, platforms = listOf(pc))
            val viewModel = AddToLibrarySheetViewModel(game = game, existingEntry = null, ownedPlatformIds = emptyList())

            viewModel.toggleOwnedOnPlatform(pc)

            viewModel.owned shouldBe true
            viewModel.selectedPlatforms shouldBe listOf(pc)
            viewModel.ownedOnPlatforms shouldBe listOf(6L)

            viewModel.changeOwned(false)

            viewModel.ownedOnPlatforms shouldBe emptyList()
            viewModel.selectedPlatforms shouldBe listOf(pc)
        }
    }

    "owning the game with the profile's platform preselected owns it there" {
        runTest {
            val pc = Platform(id = 6L, name = "PC (Microsoft Windows)")
            val ps5 = Platform(id = 167L, name = "PlayStation 5")
            val game = Game(id = 1L, first_release_date = Instant.EPOCH, platforms = listOf(pc, ps5))
            val viewModel = AddToLibrarySheetViewModel(game = game, existingEntry = null, ownedPlatformIds = listOf(167))

            viewModel.changeOwned(true)

            viewModel.selectedPlatforms shouldBe listOf(ps5)
            viewModel.ownedOnPlatforms shouldBe listOf(167L)
        }
    }

    "the play time is edited as hours and minutes and saved in minutes" {
        runTest {
            listOf(
                Triple("12", "30", 750), // Untouched
                Triple("1", "5", 65),
                Triple("", "45", 45),
                Triple("2", "", 120),
                Triple("", "", null),
            ).forEach { (hours, minutes, expected) ->
                val entry = LibraryEntry().apply {
                    gameId = 1
                    status = GameLibraryStatus.PLAYING
                    owned = true
                    editionsIds = emptyList()
                    platformsIds = emptyList()
                    playedTime = 750
                }
                val viewModel = AddToLibrarySheetViewModel(Game(id = 1L), entry, ownedPlatformIds = emptyList())
                viewModel.playedHours.text.toString() shouldBe "12"
                viewModel.playedMinutes.text.toString() shouldBe "30"

                viewModel.playedHours.setTextAndPlaceCursorAtEnd(hours)
                viewModel.playedMinutes.setTextAndPlaceCursorAtEnd(minutes)
                viewModel.saveEntry {}
                advanceUntilIdle()

                entry.playedTime shouldBe expected
            }
        }
    }
})
