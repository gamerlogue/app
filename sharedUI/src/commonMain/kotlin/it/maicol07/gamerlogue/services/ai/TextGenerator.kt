package it.maicol07.gamerlogue.services.ai

/** A language model that answers a prompt; one implementation per engine, on the device or in the cloud. */
interface TextGenerator {
    /** Names the engine and its model: the same prompt gets the same kind of answer from the same [id]. */
    val id: String

    /** The longest prompt it takes, in characters, with an answer of [maxAnswerLength]. */
    val maxPromptLength: Int

    /** The longest answer to count on, in characters. */
    val maxAnswerLength: Int

    /**
     * The whole answer. While it is written, [onPartial] gets all there is of it so far, on any thread; an engine that
     * can't tell never calls it. Throws an [AiException] when the engine can't answer, also after some partial ones.
     */
    suspend fun generate(prompt: String, onPartial: (String) -> Unit = {}): String

    /** [text] in the language [to]; [onPartial] as in [generate]. */
    suspend fun translate(text: String, to: TranslationLanguage, markup: TextMarkup, onPartial: (String) -> Unit = {}): String =
        generate(translationPrompt(text, to, markup), onPartial)
}

/** What answers the prompts, chosen in the settings and stored there by [name]: a [LocalModel] or a [CloudProvider]. */
sealed interface AiEngine {
    val name: String

    companion object {
        fun of(name: String?): AiEngine? = (LocalModel.entries + CloudProvider.entries).find { it.name == name }
    }
}

/** The engine failed: it couldn't start, or it refused or broke off the answer. */
class AiException(message: String, cause: Throwable? = null, val reason: Reason = Reason.OTHER) : Exception(message, cause) {
    enum class Reason {
        /** The online service didn't accept the key. */
        KEY,

        /** Too many requests, or no credit left. */
        QUOTA,
        NETWORK,
        REFUSED,

        /** The browser allows its next download only from another tap. */
        TAP_AGAIN,
        OTHER,
    }
}
