package it.maicol07.gamerlogue.ui.views.library.components

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.unit.dp
import at.released.igdbclient.IgdbClient
import at.released.igdbclient.IgdbEndpoint
import at.released.igdbclient.IgdbWebhookApi
import at.released.igdbclient.apicalypse.ApicalypseQuery
import at.released.igdbclient.model.Game
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.library__error_select_status
import gamerlogue.sharedui.generated.resources.library__save
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.comparables.shouldBeLessThanOrEqualTo
import it.maicol07.gamerlogue.core.ExceptionReporter
import it.maicol07.gamerlogue.core.LibraryChanges
import it.maicol07.gamerlogue.ui.defaultPreferences
import it.maicol07.gamerlogue.ui.string
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import java.time.Instant

private const val PHONE_WIDTH = 360f
private const val PHONE_HEIGHT = 560f

private val failingIgdbClient = object : IgdbClient {
    override val webhookApi: IgdbWebhookApi get() = error("not used in test")
    override suspend fun <T : Any> execute(endpoint: IgdbEndpoint<T>, query: ApicalypseQuery): Nothing = error("not used in test")
}

@OptIn(ExperimentalTestApi::class)
class AddToLibrarySheetTest : StringSpec({
    beforeTest {
        startKoin {
            modules(
                module {
                    single { ExceptionReporter() }
                    single { LibraryChanges() }
                    single<IgdbClient> { failingIgdbClient }
                    single { defaultPreferences() }
                }
            )
        }
    }
    afterTest { stopKoin() }

    "on a small phone save and its error show without scrolling the form" {
        runSkikoComposeUiTest(size = Size(PHONE_WIDTH, PHONE_HEIGHT)) {
            // Released, so no status is preselected and saving reports the missing one.
            val game = Game(id = 1L, name = "Hades", first_release_date = Instant.EPOCH)
            val viewModel = AddToLibrarySheetViewModel(game, existingEntry = null, ownedPlatformIds = emptyList())
            setContent {
                CompositionLocalProvider(LocalInspectionMode provides true) {
                    GameAddEditLibrarySheet(
                        game = game,
                        onDismiss = {},
                        onWriteReview = {},
                        onSave = {},
                        ownedPlatformIds = emptyList(),
                        viewModel = viewModel,
                    )
                }
            }

            val save = onNodeWithText(string(Res.string.library__save))
            save.assertIsDisplayed()
            save.getUnclippedBoundsInRoot().bottom shouldBeLessThanOrEqualTo PHONE_HEIGHT.dp
            save.performClick()

            onNodeWithText(string(Res.string.library__error_select_status)).assertIsDisplayed()
        }
    }
})
