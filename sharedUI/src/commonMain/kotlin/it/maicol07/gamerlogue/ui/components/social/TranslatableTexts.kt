package it.maicol07.gamerlogue.ui.components.social

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.translation__show_original
import gamerlogue.sharedui.generated.resources.translation__translate
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.TranslateW500Rounded
import it.maicol07.gamerlogue.services.ai.AiAssistant
import it.maicol07.gamerlogue.services.ai.AiException
import it.maicol07.gamerlogue.ui.components.OutlinedIconProgressButton
import it.maicol07.gamerlogue.ui.components.rememberTranslationTask
import org.jetbrains.compose.resources.StringResource
import org.koin.compose.koinInject

/** Texts that switch together between how they were written and their translation. */
@Stable
class TranslatableTexts internal constructor(
    private val originals: List<String>,
    private val translate: suspend (text: String, onPartial: (String) -> Unit) -> String,
) {
    private var translated by mutableStateOf<List<String>?>(null)

    /** The translation as far as it is written, then the originals still to translate. */
    private var partial by mutableStateOf<List<String>?>(null)

    var isTranslating by mutableStateOf(false)
        private set

    /** Whether [texts] are the translation. */
    var isTranslated by mutableStateOf(false)
        private set

    /** The texts to show, in the order they were given. */
    val texts: List<String> get() = translated.takeIf { isTranslated } ?: partial ?: originals

    /** Throws a [AiException] when the engine fails, leaving the originals on screen. */
    suspend fun toggle() {
        if (translated == null) {
            isTranslating = true
            try {
                translated = originals.foldIndexed(emptyList()) { i, done, text ->
                    done + if (text.isBlank()) text else translate(text) { partial = done + it + originals.drop(i + 1) }
                }
            } finally {
                isTranslating = false
                partial = null
            }
        }
        isTranslated = !isTranslated
    }
}

@Composable
fun rememberTranslatable(texts: List<String>): TranslatableTexts = rememberTranslatable(texts) { text, onPartial -> translate(text, onPartial) }

@Composable
private fun rememberTranslatable(
    texts: List<String>,
    request: suspend AiAssistant.(text: String, onPartial: (String) -> Unit) -> String,
): TranslatableTexts {
    val assistant = koinInject<AiAssistant>()
    val isAvailable by assistant.canTranslate.collectAsStateWithLifecycle()
    // Without an engine nothing could bring the originals back: turning AI off starts again from them.
    return remember(texts, assistant, isAvailable) {
        TranslatableTexts(texts) { text, onPartial -> assistant.request(text, onPartial) }
    }
}

/** [html] to translate as [rememberTranslatable] does, keeping its tags. */
@Composable
fun rememberTranslatableHtml(html: String): TranslatableTexts =
    rememberTranslatable(remember(html) { listOf(html) }) { text, onPartial -> translateHtml(text, onPartial) }

/**
 * [content] with the label and the action that translate [translatable], or bring the original back; nothing while AI
 * is off or no engine is ready.
 */
@Composable
fun TranslateAction(translatable: TranslatableTexts, content: @Composable (label: StringResource, onClick: () -> Unit) -> Unit) {
    val task = rememberTranslationTask() ?: return
    if (translatable.texts.all(String::isBlank)) return
    // ponytail: offered on texts already in the reader's language too; hide it there once a language detector is in.
    val label = if (translatable.isTranslated) Res.string.translation__show_original else Res.string.translation__translate
    content(label) { task.run(label) { translatable.toggle() } }
}

/** Translates [translatable] or brings the original back; an indicator takes the icon's place meanwhile. */
@Composable
fun TranslateButton(translatable: TranslatableTexts, modifier: Modifier = Modifier) =
    TranslateAction(translatable) { label, onClick ->
        OutlinedIconProgressButton(
            label = label,
            icon = Icons.TranslateW500Rounded,
            isRunning = translatable.isTranslating,
            enabled = !translatable.isTranslating,
            onClick = onClick,
            modifier = modifier,
        )
    }
