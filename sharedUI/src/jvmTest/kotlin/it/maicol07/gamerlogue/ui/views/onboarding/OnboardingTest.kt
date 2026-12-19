package it.maicol07.gamerlogue.ui.views.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.onboarding__appearance_title
import gamerlogue.sharedui.generated.resources.onboarding__next
import gamerlogue.sharedui.generated.resources.onboarding__skip
import gamerlogue.sharedui.generated.resources.onboarding__welcome_title
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.core.AppPreferences
import it.maicol07.gamerlogue.ui.WithTestKoin
import it.maicol07.gamerlogue.ui.defaultPreferences
import it.maicol07.gamerlogue.ui.navigation.AppNavigationState
import it.maicol07.gamerlogue.ui.navigation.LocalNavigationState
import it.maicol07.gamerlogue.ui.navigation.rememberAppNavigationState
import it.maicol07.gamerlogue.ui.navigation.rootTree.RootNavTree
import it.maicol07.gamerlogue.ui.string
import java.util.concurrent.atomic.AtomicReference

@OptIn(ExperimentalTestApi::class)
class OnboardingTest : StringSpec({
    "a fresh install sees the tour, and skipping it is remembered" {
        runComposeUiTest {
            val preferences = defaultPreferences()
            setContent { Host(preferences) {} }

            onNodeWithText(string(Res.string.onboarding__welcome_title)).assertExists()
            onNodeWithText(string(Res.string.onboarding__next)).performClick()
            onNodeWithText(string(Res.string.onboarding__appearance_title)).assertExists()

            onNodeWithText(string(Res.string.onboarding__skip)).performClick()
            // The preferences' flows follow the store's listener, which runs on its own thread.
            waitUntil { preferences.onboardingDone.value }
            onNodeWithText(string(Res.string.onboarding__appearance_title)).assertDoesNotExist()

            preferences.setOnboardingDone(false)
            waitUntil { !preferences.onboardingDone.value }
            onNodeWithText(string(Res.string.onboarding__welcome_title)).assertExists()
        }
    }

    "linking a service sets the tour aside, and going back returns to the same step" {
        runComposeUiTest {
            val preferences = defaultPreferences()
            val navigation = AtomicReference<AppNavigationState>()
            setContent { Host(preferences, navigation::set) }
            onNodeWithText(string(Res.string.onboarding__next)).performClick()

            runOnIdle { navigation.get().backStack.add(RootNavTree.LinkedServices) }
            onNodeWithText(string(Res.string.onboarding__appearance_title)).assertDoesNotExist()
            preferences.onboardingDone.value shouldBe false

            runOnIdle { navigation.get().backStack.removeLast() }
            onNodeWithText(string(Res.string.onboarding__appearance_title)).assertExists()
        }
    }
})

/** The onboarding as `App()` hosts it: the page kept outside it, over a navigation state of its own. */
@Composable
private fun Host(preferences: AppPreferences, onNavigation: (AppNavigationState) -> Unit) = WithTestKoin(preferences) {
    val navigation = rememberAppNavigationState()
    onNavigation(navigation)
    var page by remember { mutableIntStateOf(0) }
    CompositionLocalProvider(LocalNavigationState provides navigation) {
        OnboardingHost(page = { page }, onPageChange = { page = it })
    }
}
