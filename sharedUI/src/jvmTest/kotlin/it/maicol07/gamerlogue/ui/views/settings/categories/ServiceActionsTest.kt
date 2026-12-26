package it.maicol07.gamerlogue.ui.views.settings.categories

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.intl.Locale
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.common_select
import gamerlogue.sharedui.generated.resources.settings__service_import_library
import gamerlogue.sharedui.generated.resources.settings__service_import_reviews
import gamerlogue.sharedui.generated.resources.settings__service_read_only
import gamerlogue.sharedui.generated.resources.settings__service_review_language
import gamerlogue.sharedui.generated.resources.settings__service_sync_library
import gamerlogue.sharedui.generated.resources.settings__service_sync_now
import gamerlogue.sharedui.generated.resources.settings__service_sync_reviews
import gamerlogue.sharedui.generated.resources.settings__service_sync_wishlist
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.extensions.displayName
import it.maicol07.gamerlogue.services.ai.TranslationLanguage
import it.maicol07.gamerlogue.ui.string

@OptIn(ExperimentalTestApi::class)
class ServiceActionsTest : StringSpec({
    "a service without a wishlist has no wishlist row" {
        runComposeUiTest {
            setContent { Actions(wishlistSync = null, librarySync = false) }

            onNodeWithText(string(Res.string.settings__service_sync_wishlist)).assertDoesNotExist()
        }
    }

    "a library the app writes to is synced, with no read-only note" {
        runComposeUiTest {
            setContent { Actions(librarySync = false, writesLibrary = true) }

            onNodeWithText(string(Res.string.settings__service_sync_library)).assertExists()
            onNodeWithText(string(Res.string.settings__service_read_only)).assertDoesNotExist()
        }
    }

    "a read-only library is imported and says so" {
        runComposeUiTest {
            setContent { Actions(librarySync = false, writesLibrary = false) }

            onNodeWithText(string(Res.string.settings__service_import_library)).assertExists()
            onNodeWithText(string(Res.string.settings__service_read_only)).assertExists()
        }
    }

    "without a library sync the row is a plain import" {
        runComposeUiTest {
            val events = mutableListOf<String>()
            setContent { Actions(librarySync = null, onImport = { events += "import" }, onEvent = { events += it }) }

            onNodeWithText(string(Res.string.settings__service_import_library)).performClick()

            events shouldBe listOf("import")
        }
    }

    "a review-only service has no library row at all" {
        runComposeUiTest {
            setContent { Actions(librarySync = null, onImport = null, reviewSync = false) }

            onNodeWithText(string(Res.string.settings__service_import_library)).assertDoesNotExist()
            onNodeWithText(string(Res.string.settings__service_sync_library)).assertDoesNotExist()
        }
    }

    "tapping a row flips its automatic sync" {
        runComposeUiTest {
            val events = mutableListOf<String>()
            setContent { Actions(librarySync = false, writesLibrary = true, onEvent = { events += it }) }

            onNodeWithText(string(Res.string.settings__service_sync_library)).performClick()

            events shouldBe listOf("library auto true")
        }
    }

    "sync now runs a sync without touching the automatic one" {
        runComposeUiTest {
            val events = mutableListOf<String>()
            setContent { Actions(librarySync = true, writesLibrary = true, onEvent = { events += it }) }

            onNodeWithContentDescription(string(Res.string.settings__service_sync_now)).performClick()

            events shouldBe listOf("library now")
        }
    }

    "the language of the reviews sent is picked among the known ones" {
        val picked = mutableListOf<TranslationLanguage?>()
        var english = ""
        runComposeUiTest {
            setContent {
                english = Locale("en").displayName()
                Actions(reviewSync = true, reviewLanguage = ReviewLanguage(TranslationLanguage.ITALIAN) { picked += it })
            }

            onNodeWithText(string(Res.string.settings__service_review_language)).performClick()
            onNodeWithText(english).performClick()
            onNodeWithText(string(Res.string.common_select)).performClick()
            waitForIdle()
            picked shouldBe listOf(TranslationLanguage.ENGLISH)
        }
    }

    "reviews the app cannot write are imported" {
        runComposeUiTest {
            setContent { Actions(librarySync = null, reviewSync = true, writesReviews = false) }

            onNodeWithText(string(Res.string.settings__service_import_reviews)).assertExists()
            onNodeWithText(string(Res.string.settings__service_sync_reviews)).assertDoesNotExist()
        }
    }
})

/** [thumbsUpFrom] stays null: its row reads the rating scale from the app preferences. */
@Composable
private fun Actions(
    wishlistSync: Boolean? = null,
    librarySync: Boolean? = null,
    writesLibrary: Boolean = true,
    reviewSync: Boolean? = null,
    writesReviews: Boolean = true,
    reviewLanguage: ReviewLanguage? = null,
    onImport: (() -> Unit)? = null,
    onEvent: (String) -> Unit = {},
) = ServiceActions(
    wishlistSync = wishlistSync,
    onToggleWishlist = { onEvent("wishlist auto $it") },
    onWishlistSyncNow = { onEvent("wishlist now") },
    librarySync = librarySync,
    writesLibrary = writesLibrary,
    onToggleLibrarySync = { onEvent("library auto $it") },
    onLibrarySyncNow = { onEvent("library now") },
    reviewSync = reviewSync,
    writesReviews = writesReviews,
    onToggleReviewSync = { onEvent("reviews auto $it") },
    onReviewSyncNow = { onEvent("reviews now") },
    thumbsUpFrom = null,
    onThumbsUpFrom = {},
    reviewLanguage = reviewLanguage,
    onImport = onImport,
    platformChoices = emptyList(),
    importPlatform = null,
    onImportPlatform = {},
    segmentOffset = 0,
)
