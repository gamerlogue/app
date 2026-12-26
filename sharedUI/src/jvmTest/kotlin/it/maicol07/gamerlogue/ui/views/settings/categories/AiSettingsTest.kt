package it.maicol07.gamerlogue.ui.views.settings.categories

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.ai__cloud_continue
import gamerlogue.sharedui.generated.resources.ai__delete
import gamerlogue.sharedui.generated.resources.ai__download
import gamerlogue.sharedui.generated.resources.ai__downloading
import gamerlogue.sharedui.generated.resources.ai__enable
import gamerlogue.sharedui.generated.resources.ai__error_key
import gamerlogue.sharedui.generated.resources.common_cancel
import gamerlogue.sharedui.generated.resources.common_select
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import it.maicol07.gamerlogue.services.ai.CloudProvider
import it.maicol07.gamerlogue.services.ai.LocalModel
import it.maicol07.gamerlogue.services.ai.configureCloudAi
import it.maicol07.gamerlogue.ui.WithTestKoin
import it.maicol07.gamerlogue.ui.aiPreferences
import it.maicol07.gamerlogue.ui.defaultPreferences
import it.maicol07.gamerlogue.ui.string

@OptIn(ExperimentalTestApi::class)
class AiSettingsTest : StringSpec({
    "nothing but the switch shows until AI is turned on" {
        val preferences = defaultPreferences()
        runComposeUiTest {
            setContent { WithTestKoin(preferences) { Column { AiSettings() } } }

            onNodeWithText(LocalModel.GEMMA_4_12B.title).assertDoesNotExist()
            onNodeWithText(string(Res.string.ai__enable)).performClick()
            waitUntil { preferences.aiEnabled.value }
            onNodeWithText(LocalModel.GEMMA_4_12B.title).performClick()
            waitUntil { preferences.aiEngine.value == LocalModel.GEMMA_4_12B }

            onNodeWithText(string(Res.string.ai__enable)).performClick()
            waitUntil { !preferences.aiEnabled.value }
            onNodeWithText(LocalModel.GEMMA_4_12B.title).assertDoesNotExist()
        }
    }

    "deleting the chosen model leaves none chosen, and downloading it again chooses it" {
        val preferences = aiPreferences()
        runComposeUiTest {
            setContent { WithTestKoin(preferences) { Column { AiSettings() } } }

            onAllNodesWithContentDescription(string(Res.string.ai__delete)).onFirst().performClick()
            onNode(hasText(string(Res.string.ai__delete)) and hasClickAction()).performClick()
            waitUntil { preferences.aiEngine.value == null }

            onNodeWithContentDescription(string(Res.string.ai__download)).performClick()
            waitUntil { preferences.aiEngine.value == LocalModel.GEMMA_4_E4B }
            onNodeWithText(string(Res.string.ai__downloading, 0)).assertExists()

            onNodeWithContentDescription(string(Res.string.common_cancel)).performClick()
            waitForIdle()
            onNodeWithContentDescription(string(Res.string.ai__download)).assertExists()
        }
    }

    "an online service is chosen once its key is accepted and a model picked" {
        val preferences = aiPreferences(engine = null)
        val requests = mutableListOf<HttpRequestData>()
        val service = HttpClient(
            MockEngine { request ->
                requests += request
                val accepted = request.headers["x-api-key"] == "good"
                respond(
                    if (accepted) """{"data":[{"id":"claude-opus-5-6"},{"id":"claude-haiku-5-5"}]}""" else "{}",
                    if (accepted) HttpStatusCode.OK else HttpStatusCode.Unauthorized,
                    headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
        ) { configureCloudAi() }
        runComposeUiTest {
            setContent {
                WithTestKoin(preferences, cloudClient = service) {
                    Column(Modifier.verticalScroll(rememberScrollState())) { AiSettings() }
                }
            }

            onNodeWithText(CloudProvider.CLAUDE.title).performScrollTo().performClick()
            onNode(hasSetTextAction()).performTextInput("bad")
            onNodeWithText(string(Res.string.ai__cloud_continue)).performClick()
            waitUntil { onAllNodesWithText(string(Res.string.ai__error_key)).fetchSemanticsNodes().isNotEmpty() }
            preferences.aiEngine.value shouldBe null

            onNode(hasSetTextAction()).performTextReplacement("good")
            onNodeWithText(string(Res.string.ai__cloud_continue)).performClick()
            waitUntil { onAllNodesWithText("claude-opus-5-6").fetchSemanticsNodes().isNotEmpty() }
            // The suggested model is already picked.
            onNodeWithText(string(Res.string.common_select)).performClick()
            waitUntil { preferences.aiEngine.value == CloudProvider.CLAUDE }
            preferences.cloudModels.value shouldBe mapOf(CloudProvider.CLAUDE to "claude-opus-5-6")
        }
        requests.size shouldBe 2
    }
})
