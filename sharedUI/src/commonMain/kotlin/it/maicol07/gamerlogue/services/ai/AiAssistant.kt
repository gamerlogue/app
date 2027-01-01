package it.maicol07.gamerlogue.services.ai

import androidx.compose.ui.text.intl.Locale
import it.maicol07.gamerlogue.core.AppPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.koin.core.annotation.Single

/**
 * Everything the app asks a language model, through the engine chosen in the settings. Each `onPartial` gets the answer
 * as it is written, on any thread, for the screen only: the engine can still fail, and only what is returned is whole.
 */
@Single
class AiAssistant(private val preferences: AppPreferences, private val local: LocalAi, private val cloud: CloudAi) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Whether AI is on and the chosen engine ready, so the actions have something to call. */
    val canTranslate: StateFlow<Boolean> =
        combine(preferences.aiEnabled, preferences.aiEngine, local.states, cloud.ready, ::isReady).stateIn(
            scope,
            SharingStarted.Eagerly,
            isReady(preferences.aiEnabled.value, preferences.aiEngine.value, local.states.value, cloud.ready.value)
        )

    /** Whether the engine also answers prompts, as everything but the translations needs. */
    val isAvailable: StateFlow<Boolean> =
        combine(canTranslate, preferences.aiEngine) { ready, engine -> ready && !engine.onlyTranslates }
            .stateIn(scope, SharingStarted.Eagerly, canTranslate.value && !preferences.aiEngine.value.onlyTranslates)

    // ponytail: kept for this run only, the oldest dropped first; persist it (outside SyncStorage, whose documents go
    // into the backups) once an engine is slow or paid enough to matter.
    private val cache = LinkedHashMap<CacheKey, String>()
    private val cacheLock = Mutex()

    private val language: TranslationLanguage
        get() = targetLanguage(preferences.translationLanguage.value, preferences.language.value)

    /** [text] (Markdown) in the language chosen in the settings. */
    suspend fun translate(text: String, onPartial: (String) -> Unit = {}): String = translate(text, language, onPartial)

    /** [text] (Markdown) in the language [to]. */
    suspend fun translate(text: String, to: TranslationLanguage, onPartial: (String) -> Unit = {}): String =
        splitForModel(text, generator().maxAnswerLength).answerEach(PARAGRAPH_SEPARATOR, onPartial) { piece, onPiece ->
            translatePiece(piece, to, TextMarkup.MARKDOWN, onPiece)
        }

    /** [html] in the language chosen in the settings, with its tags. */
    suspend fun translateHtml(html: String, onPartial: (String) -> Unit = {}): String {
        val to = language
        return splitHtml(html, generator().maxAnswerLength).answerEach("\n", onPartial) { piece, onPiece ->
            translatePiece(piece, to, TextMarkup.HTML) { onPiece(withoutOpenTag(it)) }
        }
    }

    /** What the most relevant of [reviews] agree on, as Markdown; the ones past the engine's limit are left out. */
    suspend fun summarizeReviews(reviews: List<String>, onPartial: (String) -> Unit = {}): String {
        val room = generator().maxPromptLength - INSTRUCTIONS_LENGTH
        // One very long review must not push the others out.
        val shortened = reviews.map { it.take(room / MIN_SUMMARIZED_REVIEWS) }
        var length = 0
        val fitting = shortened.takeWhile { review -> (length + review.length <= room).also { length += review.length } }
        return ask(reviewSummaryPrompt(fitting, language), onPartial)
    }

    /** What the release [notes] (HTML) change for the user, as a Markdown list. */
    suspend fun summarizeNotes(notes: String, onPartial: (String) -> Unit = {}): String {
        val to = language
        return splitHtml(notes, generator().maxPromptLength - INSTRUCTIONS_LENGTH).answerEach("\n", onPartial) { piece, onPiece ->
            ask(notesSummaryPrompt(piece, to), onPiece)
        }
    }

    /** A review out of the user's own [notes]. */
    suspend fun draftReview(notes: String): String =
        splitForModel(notes, generator().maxAnswerLength).map { ask(draftPrompt(it)) }.joinToString(PARAGRAPH_SEPARATOR)

    /** [text] with its mistakes corrected. */
    suspend fun correct(text: String): String =
        splitForModel(text, generator().maxAnswerLength).map { ask(correctionPrompt(it)) }.joinToString(PARAGRAPH_SEPARATOR)

    /** The sentences of [text] that seem to reveal the story. */
    suspend fun findSpoilers(text: String): List<String> =
        splitForModel(text, generator().maxAnswerLength).flatMap { spoilersIn(ask(spoilerPrompt(it)), it) }

    /** The answer to [prompt], asked once per engine. Throws an [AiException], also when AI is off. */
    suspend fun ask(prompt: String, onPartial: (String) -> Unit = {}): String = cached(prompt) { it.generate(prompt, onPartial) }

    private suspend fun translatePiece(text: String, to: TranslationLanguage, markup: TextMarkup, onPartial: (String) -> Unit): String =
        cached(translationPrompt(text, to, markup)) { it.translate(text, to, markup, onPartial) }

    /** What [answer] gives for each piece, in order; [onPartial] gets the finished ones with what there is of the next. */
    private suspend fun List<String>.answerEach(
        separator: String,
        onPartial: (String) -> Unit,
        answer: suspend (piece: String, onPiece: (String) -> Unit) -> String,
    ): String = foldIndexed("") { i, done, piece ->
        val before = if (i == 0) "" else done + separator
        before + answer(piece) { (before + it).takeIf(String::isNotBlank)?.let(onPartial) }
    }

    private suspend fun cached(prompt: String, answer: suspend (TextGenerator) -> String): String {
        val generator = generator()
        val key = CacheKey(generator.id, prompt)
        cacheLock.withLock { cache[key] }?.let { return it }
        return answer(generator).trim().ifEmpty { throw AiException("${generator.id} gave an empty answer") }.also {
            cacheLock.withLock {
                cache[key] = it
                if (cache.size > CACHE_SIZE) cache.remove(cache.keys.first())
            }
        }
    }

    private fun generator(): TextGenerator {
        if (!preferences.aiEnabled.value) throw AiException("AI is turned off")
        return when (val engine = preferences.aiEngine.value) {
            null -> throw AiException("No AI engine chosen")
            is LocalModel -> local.generator(engine)
            is CloudProvider -> cloud.generator(engine)
        }
    }

    private val AiEngine?.onlyTranslates: Boolean get() = this is LocalModel && onlyTranslates

    private fun isReady(enabled: Boolean, engine: AiEngine?, states: Map<LocalModel, ModelState>, cloudReady: Set<CloudProvider>) =
        enabled && when (engine) {
            null -> false
            is LocalModel -> states[engine] == ModelState.Ready
            is CloudProvider -> engine in cloudReady
        }

    private data class CacheKey(val generator: String, val prompt: String)

    private companion object {
        const val CACHE_SIZE = 200

        /** More than any prompt's own words. */
        const val INSTRUCTIONS_LENGTH = 800
        const val MIN_SUMMARIZED_REVIEWS = 5
    }
}

/** The [chosen] language, else the app's ([appLanguage], null when it follows the system), else English. */
@Suppress("DEPRECATION") // Read outside any composition, where LocalLocale is out of reach.
internal fun targetLanguage(chosen: TranslationLanguage?, appLanguage: String?): TranslationLanguage =
    chosen ?: TranslationLanguage.of(appLanguage ?: Locale.current.language) ?: TranslationLanguage.ENGLISH
