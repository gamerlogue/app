package it.maicol07.gamerlogue.services.ai

import co.touchlab.kermit.Logger
import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.common.GenAiException
import com.google.mlkit.genai.prompt.Candidate
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.GenerativeModel
import com.google.mlkit.genai.prompt.TextPart
import com.google.mlkit.genai.prompt.generateContentRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Gemini Nano, which Android downloads, keeps and shares among the apps on the phones that have it. */
internal class GeminiNano(private val scope: CoroutineScope) : LocalAi {
    private val nano: GenerativeModel by lazy { Generation.getClient() }
    private var downloading: Job? = null

    /** The system answers one request of an app at a time, and refuses the others as busy. */
    private val lock = Mutex()

    override val models: StateFlow<List<LocalModel>>
        field = MutableStateFlow(emptyList())

    override val states: StateFlow<Map<LocalModel, ModelState>>
        field = MutableStateFlow(emptyMap())

    init {
        scope.launch {
            val status = try {
                nano.checkStatus()
            } catch (e: GenAiException) {
                Logger.w(e) { "Gemini Nano can't be asked for its status" }
                return@launch
            }
            if (status == FeatureStatus.UNAVAILABLE) return@launch
            val state = when (status) {
                FeatureStatus.AVAILABLE -> ModelState.Ready
                FeatureStatus.DOWNLOADING -> ModelState.Downloading(0f)
                else -> ModelState.Absent
            }
            states.value = mapOf(LocalModel.GEMINI_NANO to state)
            models.value = listOf(LocalModel.GEMINI_NANO)
            if (status == FeatureStatus.DOWNLOADING) download(LocalModel.GEMINI_NANO)
        }
    }

    override fun download(model: LocalModel) {
        if (downloading?.isActive == true) return
        downloading = scope.launch {
            var total = 0L
            setState(ModelState.Downloading(0f))
            try {
                nano.download().collect { status ->
                    when (status) {
                        is DownloadStatus.DownloadStarted -> total = status.bytesToDownload
                        is DownloadStatus.DownloadProgress ->
                            if (total > 0) setState(ModelState.Downloading(status.totalBytesDownloaded.toFloat() / total))
                        is DownloadStatus.DownloadFailed -> throw status.e
                        DownloadStatus.DownloadCompleted -> setState(ModelState.Ready)
                    }
                }
            } catch (e: GenAiException) {
                Logger.w(e) { "The download of Gemini Nano stopped" }
                val reason = if (e.errorCode == GenAiException.ErrorCode.NOT_ENOUGH_DISK_SPACE) {
                    ModelState.Reason.DISK_SPACE
                } else {
                    ModelState.Reason.NETWORK
                }
                setState(ModelState.Failed(reason))
            }
        }
    }

    override fun cancelDownload(model: LocalModel) {
        // The system may go on by itself: only the app stops waiting.
        val job = downloading?.takeIf { it.isActive } ?: return
        job.cancel()
        setState(ModelState.Absent)
    }

    override suspend fun delete(model: LocalModel) = throw UnsupportedOperationException("The system keeps Gemini Nano")

    override fun stop() = cancelDownload(LocalModel.GEMINI_NANO)

    override fun generator(model: LocalModel) = object : TextGenerator {
        override val id = model.name
        override val maxPromptLength = MAX_PROMPT_LENGTH
        override val maxAnswerLength = MAX_ANSWER_LENGTH

        override suspend fun generate(prompt: String, onPartial: (String) -> Unit): String = lock.withLock {
            val text = StringBuilder()
            val candidate = try {
                nano.generateContent(generateContentRequest(TextPart(prompt)) { temperature = TEMPERATURE }) { piece ->
                    onPartial(text.append(piece).toString())
                }.candidates.firstOrNull()
            } catch (e: GenAiException) {
                throw AiException("Gemini Nano failed (${e.errorCode})", e)
            } ?: throw AiException("Gemini Nano refused to answer", reason = AiException.Reason.REFUSED)
            val finish = candidate.finishReason
            if (finish != null && finish != Candidate.FinishReason.STOP) {
                throw AiException("Gemini Nano stopped early ($finish)")
            }
            candidate.text
        }
    }

    private fun setState(state: ModelState) {
        states.value = mapOf(LocalModel.GEMINI_NANO to state)
    }

    private companion object {
        const val TEMPERATURE = 0.2f

        /** It takes 4000 tokens. */
        const val MAX_PROMPT_LENGTH = 9000

        /** It answers with 256 tokens at most, three characters or so each. */
        const val MAX_ANSWER_LENGTH = 700
    }
}
