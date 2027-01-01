package it.maicol07.gamerlogue.ui

import it.maicol07.gamerlogue.services.ai.LocalAi
import it.maicol07.gamerlogue.services.ai.LocalModel
import it.maicol07.gamerlogue.services.ai.ModelState
import it.maicol07.gamerlogue.services.ai.TextGenerator
import kotlinx.coroutines.flow.MutableStateFlow

/** Every model downloaded; by default it answers with the text it was given, after "AI: ". Each of [partials] comes first. */
class FakeLocalAi(
    private val partials: List<String> = emptyList(),
    private val answer: (prompt: String) -> String = { "AI: " + it.substringAfterLast("\n\n") },
) : LocalAi {
    override val models = MutableStateFlow(LocalModel.entries.filter { it.file != null })
    override val states = MutableStateFlow(models.value.associateWith<LocalModel, ModelState> { ModelState.Ready })

    /** What reached the engine. */
    val prompts = mutableListOf<String>()

    override fun download(model: LocalModel) = setState(model, ModelState.Downloading(0f))

    override fun cancelDownload(model: LocalModel) = setState(model, ModelState.Absent)

    override suspend fun delete(model: LocalModel) = setState(model, ModelState.Absent)

    override fun stop() = models.value.filter { states.value[it] is ModelState.Downloading }.forEach(::cancelDownload)

    override fun generator(model: LocalModel) = object : TextGenerator {
        override val id = model.name
        override val maxPromptLength = 7000
        override val maxAnswerLength = 3000

        override suspend fun generate(prompt: String, onPartial: (String) -> Unit): String {
            prompts += prompt
            partials.forEach(onPartial)
            return answer(prompt)
        }
    }

    private fun setState(model: LocalModel, state: ModelState) {
        states.value += model to state
    }
}
