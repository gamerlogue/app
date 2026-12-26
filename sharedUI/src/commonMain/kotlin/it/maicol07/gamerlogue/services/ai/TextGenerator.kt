package it.maicol07.gamerlogue.services.ai

/** A language model that answers a prompt; one implementation per engine. */
interface TextGenerator {
    /** Names the engine and its model: the same prompt gets the same kind of answer from the same [id]. */
    val id: String

    /** The longest prompt it takes, in characters, with an answer of [maxAnswerLength]. */
    val maxPromptLength: Int

    /** The longest answer to count on, in characters. */
    val maxAnswerLength: Int

    /** Throws an [AiException] when the engine can't answer. */
    suspend fun generate(prompt: String): String

    /** [text] in the language [to]. */
    suspend fun translate(text: String, to: TranslationLanguage, markup: TextMarkup): String = generate(translationPrompt(text, to, markup))
}

/** What answers the prompts, chosen in the settings and stored there by [name]. */
sealed interface AiEngine {
    val name: String

    companion object {
        fun of(name: String?): AiEngine? = LocalModel.entries.find { it.name == name }
    }
}

/** The engine failed: it couldn't start, or it refused or broke off the answer. */
class AiException(message: String, cause: Throwable? = null, val reason: Reason = Reason.OTHER) : Exception(message, cause) {
    enum class Reason {
        REFUSED,
        OTHER,
    }
}
