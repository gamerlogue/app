package it.maicol07.gamerlogue.ui.views.settings.categories

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.settings__import_deselect_all
import gamerlogue.sharedui.generated.resources.settings__wishlist_push_confirm
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.core.AppPreferences
import it.maicol07.gamerlogue.services.LibrarySync.OutgoingGame
import it.maicol07.gamerlogue.ui.WithTestKoin
import it.maicol07.gamerlogue.ui.defaultPreferences
import it.maicol07.gamerlogue.ui.string

@OptIn(ExperimentalTestApi::class)
class WishlistPushScreenTest : StringSpec({
    "the games to add start selected, a game removed from the store does not" {
        runComposeUiTest {
            val confirmed = mutableListOf<List<OutgoingGame>>()
            val games = listOf(game(1, "Hades"), game(2, "Celeste", removedFromStore = true))
            setContent { Screen(games, requiresPlatform = false, onConfirm = { confirmed += it }) }

            onNodeWithText(string(Res.string.settings__wishlist_push_confirm)).performClick()

            confirmed.single().map { it.name } shouldBe listOf("Hades")
        }
    }

    "a game already on the wishlist is never sent again" {
        runComposeUiTest {
            val confirmed = mutableListOf<List<OutgoingGame>>()
            val games = listOf(game(1, "Hades"), game(2, "Celeste", alreadyOnWishlist = true))
            setContent { Screen(games, requiresPlatform = false, onConfirm = { confirmed += it }) }

            onNodeWithText(string(Res.string.settings__wishlist_push_confirm)).performClick()

            confirmed.single().map { it.name } shouldBe listOf("Hades")
        }
    }

    "with nothing selected there is nothing to add" {
        runComposeUiTest {
            setContent { Screen(listOf(game(1, "Hades")), requiresPlatform = false) }

            onNodeWithText(string(Res.string.settings__import_deselect_all)).performClick()

            onNodeWithText(string(Res.string.settings__wishlist_push_confirm)).assertIsNotEnabled()
        }
    }

    "a game on a single platform gets it, and the platform is remembered for the next push" {
        runComposeUiTest {
            val preferences = defaultPreferences()
            val confirmed = mutableListOf<List<OutgoingGame>>()
            val games = listOf(game(1, "Hades", platformNames = mapOf(6 to listOf("PC"))))
            setContent { Screen(games, requiresPlatform = true, preferences = preferences, onConfirm = { confirmed += it }) }

            onNodeWithText(string(Res.string.settings__wishlist_push_confirm)).performClick()

            confirmed.single().single().platformIds shouldBe listOf(6)
            preferences.wishlistPlatforms shouldBe listOf(6)
        }
    }

    "a game on several platforms waits for one to be chosen" {
        runComposeUiTest {
            val games = listOf(game(1, "Hades", platformNames = mapOf(6 to listOf("PC"), 48 to listOf("PS4"))))
            setContent { Screen(games, requiresPlatform = true) }

            onNodeWithText(string(Res.string.settings__wishlist_push_confirm)).assertIsNotEnabled()
        }
    }
})

/** No cover, so the rows load no remote image. */
private fun game(
    id: Int,
    name: String,
    removedFromStore: Boolean = false,
    alreadyOnWishlist: Boolean = false,
    platformNames: Map<Int, List<String>> = emptyMap(),
) = OutgoingGame(
    gameId = id,
    uid = "uid-$id",
    name = name,
    coverImageId = null,
    storeUrl = "https://store.example/$id",
    removedFromStore = removedFromStore,
    alreadyOnWishlist = alreadyOnWishlist,
    platformNames = platformNames,
)

@Composable
private fun Screen(
    games: List<OutgoingGame>,
    requiresPlatform: Boolean,
    preferences: AppPreferences? = null,
    onConfirm: (List<OutgoingGame>) -> Unit = {},
) = WithTestKoin(remember { preferences ?: defaultPreferences() }) {
    WishlistPushScreen(
        games = games,
        requiresPlatform = requiresPlatform,
        matchesByName = false,
        onConfirm = onConfirm,
        onSkip = {},
    )
}
