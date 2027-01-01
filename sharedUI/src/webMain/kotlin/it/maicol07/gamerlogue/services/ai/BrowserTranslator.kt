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
    override val models: StateFlow<List<LocalModel>>
        field = MutableStateFlow(if (hasTranslator()) listOf(LocalModel.BROWSER) else emptyList())

    override val states: StateFlow<Map<LocalModel, ModelState>>
        field = MutableStateFlow(models.value.associateWith { ModelState.Ready })

    private var nextRequestId = 0

    init {
        if (models.value.isNotEmpty()) {
            checkDetectorAvailability { available ->
                if (!available) {
                    models.value = emptyList()
                    states.value = emptyMap()
                }
            }
        }
    }

    override fun download(model: LocalModel) = Unit

    override fun cancelDownload(model: LocalModel) = Unit

    override suspend fun delete(model: LocalModel) = Unit

    override fun stop() = Unit

    override fun generator(model: LocalModel) = object : TextGenerator {
        override val id = model.name
        override val maxPromptLength = MAX_LENGTH
        override val maxAnswerLength = MAX_LENGTH

        override suspend fun generate(prompt: String, onPartial: (String) -> Unit): String = throw AiException("The browser can only translate")

        override suspend fun translate(text: String, to: TranslationLanguage, markup: TextMarkup, onPartial: (String) -> Unit): String =
            markup.translateWords(text) { words -> if (words.isEmpty()) words else translate(words, to) }
    }

    private suspend fun translate(words: List<String>, to: TranslationLanguage): List<String> {
        val id = ++nextRequestId
        val answer = suspendCancellableCoroutine { continuation ->
            continuation.invokeOnCancellation { abortBrowserTranslation(id) }
            translateInBrowser(
                id,
                Json.encodeToString(words),
                to.code,
                onDone = { if (continuation.isActive) continuation.resume(it) },
                onError = {
                    if (continuation.isActive) {
                        // A tap lasts a few seconds: the language detector's download, the first time, can outlive it.
                        val reason = if (it.startsWith("NotAllowedError")) AiException.Reason.TAP_AGAIN else AiException.Reason.OTHER
                        continuation.resumeWithException(AiException("The browser couldn't translate: $it", reason = reason))
                    }
                },
            )
        }
        return Json.decodeFromString(answer)
    }

    private const val MAX_LENGTH = 20_000
}

private fun hasTranslator(): Boolean = js("'Translator' in globalThis && 'LanguageDetector' in globalThis")

private fun checkDetectorAvailability(onResult: (Boolean) -> Unit): Unit = js(
    """{
    if (typeof globalThis.LanguageDetector.availability !== 'function') { onResult(true); return; }
    globalThis.LanguageDetector.availability()
        .then(function (status) { onResult(status !== 'unavailable'); }, function () { onResult(false); });
    }"""
)

private fun abortBrowserTranslation(id: Int): Unit = js(
    """{
    var map = globalThis.__glTranslatorAborts;
    if (map && map[id]) {
        map[id].abort();
        delete map[id];
    }
    }"""
)

/** Translates the [words] (a JSON list) from the language they are found to be in; as they are when it is already [to]. */
// Callbacks and no arrow functions: the same code goes through the JS and the Wasm compiler.
private fun translateInBrowser(id: Int, words: String, to: String, onDone: (String) -> Unit, onError: (String) -> Unit): Unit = js(
    """{
    var list = JSON.parse(words);
    var controller = typeof AbortController !== 'undefined' ? new AbortController() : null;
    var signal = controller ? controller.signal : undefined;
    if (controller) {
        globalThis.__glTranslatorAborts = globalThis.__glTranslatorAborts || {};
        globalThis.__glTranslatorAborts[id] = controller;
    }
    var cleanup = function () {
        if (globalThis.__glTranslatorAborts) delete globalThis.__glTranslatorAborts[id];
    };
    var destroyQuietly = function (handle) {
        if (handle && typeof handle.destroy === 'function') {
            try { handle.destroy(); } catch (_) {}
        }
    };
    globalThis.LanguageDetector.create(signal ? { signal: signal } : undefined)
        .then(function (detector) {
            return detector.detect(list.join('\n'), signal ? { signal: signal } : undefined)
                .then(
                    function (found) { destroyQuietly(detector); return found; },
                    function (err) { destroyQuietly(detector); throw err; }
                );
        })
        .then(function (found) {
            var from = found && found.length > 0 ? found[0].detectedLanguage : null;
            if (!from || from === 'und') throw new Error('Undetermined language');
            if (from.split('-')[0] === to) return words;
            var options = signal ? { sourceLanguage: from, targetLanguage: to, signal: signal } : { sourceLanguage: from, targetLanguage: to };
            return globalThis.Translator.create(options).then(function (translator) {
                var chain = list.reduce(function (previous, text) {
                    return previous.then(function (done) {
                        return translator.translate(text, signal ? { signal: signal } : undefined)
                            .then(function (translated) { return done.concat([translated]); });
                    });
                }, Promise.resolve([])).then(function (done) { return JSON.stringify(done); });
                return chain.then(
                    function (result) { destroyQuietly(translator); return result; },
                    function (err) { destroyQuietly(translator); throw err; }
                );
            });
        })
        .then(
            function (answer) { cleanup(); onDone(answer); },
            function (error) { cleanup(); onError(String(error)); }
        );
    }"""
)
