package it.maicol07.gamerlogue.services.ai

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** A model that runs on the device. Stored in the settings by name: don't rename. */
enum class LocalModel(
    val title: String,
    /** What the app downloads for it; null for a model the system downloads and keeps by itself. */
    val file: ModelFile?,
) : AiEngine {
    GEMMA_4_E4B(
        title = "Gemma 4 E4B",
        file = ModelFile(
            url = "https://huggingface.co/litert-community/gemma-4-E4B-it-litert-lm/resolve/" +
                "b36a48015f01c40eb6f973fc4dd3b7e67d1f734e/gemma-4-E4B-it.litertlm",
            sha256 = "5fe10535721076d52470ace26f54952b1648fbbaf5e56f707e5432a74dc5bd1d",
            sizeBytes = 3_486_040_064,
            runsOnCpu = true,
        ),
    ),
    GEMMA_4_12B(
        title = "Gemma 4 12B",
        file = ModelFile(
            url = "https://huggingface.co/litert-community/gemma-4-12B-it-litert-lm/resolve/" +
                "605165c0f60f56592983fdf2a4a46af608ff37a0/gemma-4-12B-it-gpu.litertlm",
            sha256 = "c5906aebced63602be5e2681b7df34a44eee222c9143fd7d296a6aa75967cf7d",
            sizeBytes = 6_410_108_448,
            runsOnCpu = false,
        ),
    ),
    GEMINI_NANO(title = "Gemini Nano", file = null),
}

/** A model's file. The [url] is pinned to a revision, so [sha256] and [sizeBytes] always match it. */
class ModelFile(
    val url: String,
    val sha256: String,
    val sizeBytes: Long,
    /** False for a build of the model made for the GPU only. */
    val runsOnCpu: Boolean,
)

/** Where a [LocalModel] stands on this device. */
sealed interface ModelState {
    data object Absent : ModelState

    /** [fraction] from 0 to 1; at 1 the file is being verified. */
    data class Downloading(val fraction: Float) : ModelState

    data object Ready : ModelState

    /** The download stopped; starting it again resumes it. */
    data class Failed(val reason: Reason) : ModelState

    enum class Reason { NETWORK, DISK_SPACE, CORRUPTED }
}

/** Language models on the device. */
interface LocalAi {
    /** The models this device can run; with none, nothing else here is called. */
    val models: StateFlow<List<LocalModel>>

    val states: StateFlow<Map<LocalModel, ModelState>>

    /** Starts or resumes the download, which outlives the screen that asked for it. */
    fun download(model: LocalModel)

    /** Stops the download, keeping what arrived for the next [download]. */
    fun cancelDownload(model: LocalModel)

    suspend fun delete(model: LocalModel)

    /** Stops every download and frees the memory a model takes, for when AI is turned off. */
    fun stop()

    /** The engine running [model], which must be [ModelState.Ready]. */
    fun generator(model: LocalModel): TextGenerator
}

/** The platforms with no engine for [LocalModel]s. */
object NoLocalAi : LocalAi {
    override val models: StateFlow<List<LocalModel>> = MutableStateFlow(emptyList())
    override val states: StateFlow<Map<LocalModel, ModelState>> = MutableStateFlow(emptyMap())

    override fun download(model: LocalModel) = unsupported()

    override fun cancelDownload(model: LocalModel) = unsupported()

    override suspend fun delete(model: LocalModel) = unsupported()

    override fun stop() = unsupported()

    override fun generator(model: LocalModel): TextGenerator = unsupported()

    private fun unsupported(): Nothing = throw UnsupportedOperationException("No on-device AI here")
}
