package it.maicol07.gamerlogue.services.ai

import co.touchlab.kermit.Logger
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.LiteRtLmJniException
import com.google.ai.edge.litertlm.Message
import com.google.ai.edge.litertlm.MessageCallback
import com.google.ai.edge.litertlm.SamplerConfig
import com.google.ai.edge.litertlm.ThinkingConfig
import io.ktor.client.plugins.ResponseException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration.Companion.seconds

/** Runs the [LocalModel]s with LiteRT-LM, on the GPU when it can. Each has its own folder under [directory]. */
internal class LiteRtAi(
    private val downloader: FileDownloader,
    private val directory: File,
    private val scope: CoroutineScope,
) : LocalAi {
    private val natives = LiteRtNatives(downloader, File(directory, "native"))
    private val downloads = ConcurrentHashMap<LocalModel, Job>()

    /** Guards the engine: one model in memory, one answer at a time. */
    private val engineLock = Mutex()
    private var loaded: LoadedEngine? = null
    private var unloading: Job? = null

    override val models: StateFlow<List<LocalModel>> =
        MutableStateFlow(if (natives.isSupported) LocalModel.entries.filter { it.file != null } else emptyList())

    override val states: StateFlow<Map<LocalModel, ModelState>>
        field = MutableStateFlow(models.value.associateWith(::storedState))

    override fun download(model: LocalModel) {
        if (downloads[model]?.isActive == true) return
        setState(model, ModelState.Downloading(fraction(model, FileDownloader.partOf(fileOf(model)).length())))
        downloads[model] = scope.launch {
            try {
                natives.download()
                val source = model.source
                downloader.download(RemoteFile(source.url, source.sizeBytes, source.sha256), fileOf(model)) { held ->
                    val fraction = fraction(model, held)
                    // One update per thousandth, not per buffer: the screen draws nothing finer.
                    val shown = (states.value[model] as? ModelState.Downloading)?.fraction ?: 0f
                    if (fraction - shown >= PROGRESS_STEP || fraction >= 1f) setState(model, ModelState.Downloading(fraction))
                }
                setState(model, ModelState.Ready)
            } catch (e: IOException) {
                Logger.w(e) { "The download of ${model.name} stopped" }
                setState(model, ModelState.Failed(e.reason()))
            } catch (e: ResponseException) {
                Logger.w(e) { "The download of ${model.name} failed with ${e.response.status}" }
                setState(model, ModelState.Failed(ModelState.Reason.NETWORK))
            }
        }
    }

    override fun cancelDownload(model: LocalModel) {
        val job = downloads[model] ?: return
        scope.launch {
            job.cancelAndJoin()
            setState(model, storedState(model))
        }
    }

    override suspend fun delete(model: LocalModel) {
        downloads[model]?.cancelAndJoin()
        engineLock.withLock {
            if (loaded?.model == model) unload()
            withContext(Dispatchers.IO) { folderOf(model).deleteRecursively() }
            setState(model, storedState(model))
        }
    }

    override fun stop() {
        downloads.keys.forEach(::cancelDownload)
        scope.launch { engineLock.withLock { unload() } }
    }

    override fun generator(model: LocalModel) = object : TextGenerator {
        override val id = model.name
        override val maxPromptLength = MAX_PROMPT_LENGTH
        override val maxAnswerLength = MAX_ANSWER_LENGTH

        override suspend fun generate(prompt: String, onPartial: (String) -> Unit): String =
            withPlainSymbols(prompt, onPartial) { plain, onPlainPartial -> answer(model, plain, onPlainPartial) }
    }

    private suspend fun answer(model: LocalModel, prompt: String, onPartial: (String) -> Unit): String = engineLock.withLock {
        unloading?.cancel()
        try {
            withContext(Dispatchers.IO) { engineFor(model).reply(prompt, onPartial) }
        } catch (e: LiteRtLmJniException) {
            throw AiException("${model.name} failed", e)
        } catch (e: UnsatisfiedLinkError) {
            throw AiException("LiteRT-LM can't run on this system", e)
        } catch (e: IOException) {
            throw AiException("LiteRT-LM couldn't be set up", e)
        } finally {
            unloadWhenIdle()
        }
    }

    /** The models take gigabytes of video memory, which games want back. */
    private fun unloadWhenIdle() {
        unloading = scope.launch {
            delay(IDLE_TIMEOUT)
            engineLock.withLock { unload() }
        }
    }

    private fun engineFor(model: LocalModel): Engine {
        loaded?.let { if (it.model == model) return it.engine else unload() }
        natives.load()
        return startEngine(model).also { loaded = LoadedEngine(model, it) }
    }

    /**
     * The GPU first, then the CPU for the models that run there. Some drivers take the whole app down when the GPU
     * starts (LiteRT-LM#1857): the marker outlives such a crash, one byte longer each time, and after
     * [MAX_GPU_CRASHES] the GPU is skipped. Not after one: quitting the app during a start leaves the marker too.
     */
    private fun startEngine(model: LocalModel): Engine {
        val marker = File(folderOf(model), "gpu-starting")
        if (marker.length() >= MAX_GPU_CRASHES) {
            Logger.w { "The GPU crashed the app with ${model.name}; not trying it again" }
            if (!model.source.runsOnCpu) throw AiException("${model.name} needs a GPU, which crashed the app")
            return start(model, Backend.CPU())
        }
        marker.appendBytes(byteArrayOf(1))
        return try {
            start(model, Backend.GPU())
        } catch (e: LiteRtLmJniException) {
            if (!model.source.runsOnCpu) throw e
            Logger.w(e) { "The GPU can't run ${model.name}; using the CPU" }
            start(model, Backend.CPU())
        } finally {
            marker.delete()
        }
    }

    private fun start(model: LocalModel, backend: Backend) =
        Engine(EngineConfig(fileOf(model).path, backend, maxNumTokens = CONTEXT_TOKENS)).apply { initialize() }

    private suspend fun Engine.reply(prompt: String, onPartial: (String) -> Unit): String =
        createConversation(ConversationConfig(samplerConfig = GREEDY, thinkingConfig = ThinkingConfig(false, 0))).use { conversation ->
            val text = StringBuilder()
            val end = CompletableDeferred<Unit>()
            conversation.sendMessageStream(
                prompt,
                object : MessageCallback {
                    override fun onMessage(message: Message) {
                        text.append(message.toString())
                        onPartial(text.toString())
                    }

                    override fun onDone() {
                        end.complete(Unit)
                    }

                    override fun onError(throwable: Throwable) {
                        end.completeExceptionally(throwable)
                    }
                },
            )
            try {
                end.await()
            } catch (e: CancellationException) {
                conversation.cancelProcess()
                // The conversation can't be closed while the engine still writes in it.
                withContext(NonCancellable) { end.join() }
                throw e
            }
            text.toString().trim()
        }

    private fun unload() {
        loaded?.engine?.close()
        loaded = null
    }

    private fun setState(model: LocalModel, state: ModelState) = states.update { it + (model to state) }

    /** The file gets its name only once verified, so its presence is enough. */
    private fun storedState(model: LocalModel) = if (fileOf(model).exists()) ModelState.Ready else ModelState.Absent

    private fun folderOf(model: LocalModel) = File(directory, model.name.lowercase())

    /** LiteRT-LM writes its caches beside it, so deleting the folder takes them too. */
    private fun fileOf(model: LocalModel) = File(folderOf(model), "model.litertlm")

    private fun fraction(model: LocalModel, held: Long) = held.toFloat() / model.source.sizeBytes

    private fun IOException.reason() = when (this) {
        is NoSpaceException -> ModelState.Reason.DISK_SPACE
        is ChecksumException -> ModelState.Reason.CORRUPTED
        else -> ModelState.Reason.NETWORK
    }

    private val LocalModel.source: ModelFile get() = checkNotNull(file) { "$name isn't a file of ours" }

    private class LoadedEngine(val model: LocalModel, val engine: Engine)

    private companion object {
        val IDLE_TIMEOUT = 30.seconds
        const val MAX_GPU_CRASHES = 2
        const val PROGRESS_STEP = 0.001f

        /** Shared by a prompt and its answer, at three characters or so a token. */
        const val CONTEXT_TOKENS = 4096
        const val MAX_PROMPT_LENGTH = 7500
        const val MAX_ANSWER_LENGTH = 3000

        /** Always the likeliest word: the same prompt gets the same answer. */
        val GREEDY = SamplerConfig(topK = 1, topP = 1.0, temperature = 1.0)
    }
}

/**
 * What [answer] gives for [prompt], and [onPartial] on the way, with every emoji swapped for a plain symbol on the way in and put back on the way
 * out: LiteRT-LM takes the whole app down on a character beyond U+FFFF (LiteRT-LM#5225, open as of 0.21.0; drop this
 * once it is fixed). Past the symbols at hand they are left out.
 */
internal suspend fun withPlainSymbols(
    prompt: String,
    onPartial: (String) -> Unit,
    answer: suspend (prompt: String, onPartial: (String) -> Unit) -> String,
): String {
    val symbols = PLAIN_SYMBOLS.filter { it !in prompt }.iterator()
    val swapped = mutableMapOf<String, String>()
    val plain = BEYOND_BMP.replace(prompt) { match ->
        swapped.getOrPut(match.value) { if (symbols.hasNext()) symbols.next().toString() else "" }
    }
    val restored = swapped.entries.filter { it.value.isNotEmpty() }
    fun restore(text: String) = restored.fold(text) { result, (emoji, symbol) -> result.replace(symbol, emoji) }
    return restore(answer(plain) { onPartial(restore(it)) })
}

/** Emoji with what joins them into one, and halves of them that a cut left alone. */
private val BEYOND_BMP = """[\x{10000}-\x{10FFFF}\x{D800}-\x{DFFF}]""".let { Regex("""$it(?:[\x{200D}\x{FE0F}\x{2640}\x{2642}]*$it)*""") }

private val PLAIN_SYMBOLS = ('\u2460'..'\u2473').toList()
