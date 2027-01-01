package it.maicol07.gamerlogue.services.ai

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.core.AppPreferences
import it.maicol07.gamerlogue.services.backup.SessionBackupSecrets
import it.maicol07.gamerlogue.ui.FakeLocalAi
import it.maicol07.gamerlogue.ui.aiPreferences
import it.maicol07.gamerlogue.ui.defaultPreferences
import kotlinx.coroutines.flow.first

class AiAssistantTest : StringSpec({
    "it is available only while the chosen model is downloaded" {
        val preferences = aiPreferences()
        val local = FakeLocalAi()
        val translations = AiAssistant(preferences, local, noCloud(preferences))
        translations.isAvailable.first { it }

        local.states.value = mapOf(LocalModel.GEMMA_4_E4B to ModelState.Downloading(0.5f))
        translations.isAvailable.first { !it }
    }

    "with no model chosen nothing is translated" {
        val preferences = aiPreferences(engine = null)
        shouldThrow<AiException> { AiAssistant(preferences, FakeLocalAi(), noCloud(preferences)).translate("Hi") }
    }

    "turning AI off stops translations and keeps the chosen model" {
        val preferences = aiPreferences()
        val local = FakeLocalAi()
        val translations = AiAssistant(preferences, local, noCloud(preferences))
        translations.isAvailable.first { it }

        preferences.setAiEnabled(false)
        translations.isAvailable.first { !it }
        shouldThrow<AiException> { translations.translate("Hi") }

        local.prompts shouldBe emptyList()
        preferences.aiEngine.value shouldBe LocalModel.GEMMA_4_E4B
    }

    "a text is translated once per language" {
        val preferences = defaultPreferences {
            setAiEnabled(true)
            setAiEngine(LocalModel.GEMMA_4_E4B)
            setTranslationLanguage(TranslationLanguage.ITALIAN)
        }
        val local = FakeLocalAi()
        val translations = AiAssistant(preferences, local, noCloud(preferences))
        translations.isAvailable.first { it }

        repeat(2) { translations.translate("Hi") shouldBe "AI: Hi" }
        preferences.setTranslationLanguage(TranslationLanguage.FRENCH)
        preferences.translationLanguage.first { it == TranslationLanguage.FRENCH }
        translations.translate("Hi") shouldBe "AI: Hi"

        local.prompts.size shouldBe 2
    }

    "a long text's translation is shown as it is written, the finished pieces first" {
        val preferences = aiPreferences()
        val local = FakeLocalAi(partials = listOf("A")) { "AI" }
        val translations = AiAssistant(preferences, local, noCloud(preferences))
        translations.isAvailable.first { it }

        val partials = mutableListOf<String>()
        translations.translate("a".repeat(2000) + "\n\n" + "b".repeat(2000), partials::add) shouldBe "AI\n\nAI"
        partials shouldBe listOf("A", "AI\n\nA")
    }

    "an HTML translation is shown without the tag still being written" {
        withoutOpenTag("<p>Ciao</p") shouldBe "<p>Ciao"
        withoutOpenTag("<p>Ciao</p>") shouldBe "<p>Ciao</p>"
        withoutOpenTag("Ciao") shouldBe "Ciao"
    }

    "the target follows the app's language unless one is chosen" {
        targetLanguage(TranslationLanguage.GERMAN, "it") shouldBe TranslationLanguage.GERMAN
        targetLanguage(null, "it") shouldBe TranslationLanguage.ITALIAN
        targetLanguage(null, "xx") shouldBe TranslationLanguage.ENGLISH
    }
})

private fun noCloud(preferences: AppPreferences) = CloudAi(preferences, CloudKeys { SessionBackupSecrets() }, cloudAiClient())
