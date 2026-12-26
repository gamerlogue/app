package it.maicol07.gamerlogue.services.ai

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.Json
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * The browser's own translator (https://developer.mozilla.org/docs/Web/API/Translator_and_Language_Detector_APIs), on
 * the desktop browsers that have it. The browser downloads a pair of languages at its first use and keeps it.
 */
internal object BrowserTranslator : LocalAi {
    override val models: StateFlow<List<LocalModel>> =
        MutableStateFlow(if (hasTranslator()) listOf(LocalModel.BROWSER) else emptyList())

    override val states: StateFlow<Map<LocalModel, ModelState>> = MutableStateFlow(models.value.associateWith { ModelState.Ready })

    override fun download(model: LocalModel) = Unit

    override fun cancelDownload(model: LocalModel) = Unit

    override suspend fun delete(model: LocalModel) = Unit

    override fun stop() = Unit

    override fun generator(model: LocalModel) = object : TextGenerator {
        override val id = model.name
        override val maxPromptLength = MAX_LENGTH
        override val maxAnswerLength = MAX_LENGTH

        override suspend fun generate(prompt: String): String = throw AiException("The browser can only translate")

        override suspend fun translate(text: String, to: TranslationLanguage, markup: TextMarkup): String =
            markup.translateWords(text) { words -> if (words.isEmpty()) words else translate(words, to) }
    }

    private suspend fun translate(words: List<String>, to: TranslationLanguage): List<String> {
        val answer = suspendCancellableCoroutine { continuation ->
            translateInBrowser(
                Json.encodeToString(words),
                to.code,
                onDone = { continuation.resume(it) },
                onError = {
                    // A tap lasts a few seconds: the language detector's download, the first time, can outlive it.
                    val reason = if (it.startsWith("NotAllowedError")) AiException.Reason.TAP_AGAIN else AiException.Reason.OTHER
                    continuation.resumeWithException(AiException("The browser couldn't translate: $it", reason = reason))
                },
            )
        }
        return Json.decodeFromString(answer)
    }

    private const val MAX_LENGTH = 20_000
}

private fun hasTranslator(): Boolean = js("'Translator' in globalThis && 'LanguageDetector' in globalThis")

/** Translates the [words] (a JSON list) from the language they are found to be in; as they are when it is already [to]. */
// Callbacks and no arrow functions: the same code goes through the JS and the Wasm compiler.
private fun translateInBrowser(words: String, to: String, onDone: (String) -> Unit, onError: (String) -> Unit): Unit = js(
    """{
    var list = JSON.parse(words);
    globalThis.LanguageDetector.create()
        .then(function (detector) { return detector.detect(list.join('\\n')); })
        .then(function (found) {
            var from = found[0].detectedLanguage;
            if (from.split('-')[0] === to) return words;
            return globalThis.Translator.create({ sourceLanguage: from, targetLanguage: to }).then(function (translator) {
                return list.reduce(function (previous, text) {
                    return previous.then(function (done) {
                        return translator.translate(text).then(function (translated) { return done.concat([translated]); });
                    });
                }, Promise.resolve([])).then(function (done) { return JSON.stringify(done); });
            });
        })
        .then(function (answer) { onDone(answer); }, function (error) { onError(String(error)); });
    }"""
)
