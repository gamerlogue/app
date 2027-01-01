@file:Suppress("MatchingDeclarationName")

package it.maicol07.gamerlogue.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.touchlab.kermit.Logger
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.ai__error
import gamerlogue.sharedui.generated.resources.ai__error_key
import gamerlogue.sharedui.generated.resources.ai__error_quota
import gamerlogue.sharedui.generated.resources.ai__error_refused
import gamerlogue.sharedui.generated.resources.ai__error_tap_again
import gamerlogue.sharedui.generated.resources.ai__error_unreachable
import gamerlogue.sharedui.generated.resources.ai__may_be_wrong
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.WandStarsW500Rounded
import it.maicol07.gamerlogue.services.ai.AiAssistant
import it.maicol07.gamerlogue.services.ai.AiException
import it.maicol07.gamerlogue.ui.components.layout.AppSnackbar
import it.maicol07.gamerlogue.ui.components.layout.LocalAppSnackbar
import it.maicol07.gamerlogue.ui.components.social.MarkdownText
import it.maicol07.gamerlogue.ui.theme.Dimens
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/** Runs what a composable asks the language model, one request at a time; a failure goes to the snackbar. */
@Stable
class AiTask internal constructor(
    private val assistant: AiAssistant,
    private val snackbar: AppSnackbar,
    private val scope: CoroutineScope,
) {
    /** The button whose request is running, null when none is. */
    var running by mutableStateOf<StringResource?>(null)
        private set

    /** What there is so far of the answer being written, for the requests that put it here. Gone when they end. */
    var partial by mutableStateOf<String?>(null)

    fun run(label: StringResource, request: suspend AiAssistant.() -> Unit) {
        if (running != null) return
        running = label
        scope.launch {
            try {
                assistant.request()
            } catch (e: AiException) {
                Logger.w(e) { "The AI request failed" }
                snackbar.show(e.reason.message)
            } finally {
                running = null
                partial = null
            }
        }
    }
}

/** Null while AI is off or no engine is ready: the caller then shows no AI action at all. */
@Composable
fun rememberAiTask(): AiTask? = rememberTask(AiAssistant::isAvailable)

/** Like [rememberAiTask], also with an engine that can only translate. */
@Composable
fun rememberTranslationTask(): AiTask? = rememberTask(AiAssistant::canTranslate)

@Composable
private fun rememberTask(availability: (AiAssistant) -> StateFlow<Boolean>): AiTask? {
    val assistant = koinInject<AiAssistant>()
    val isAvailable by availability(assistant).collectAsStateWithLifecycle()
    if (!isAvailable) return null
    val snackbar = LocalAppSnackbar.current
    val scope = rememberCoroutineScope()
    return remember(assistant, snackbar, scope) { AiTask(assistant, snackbar, scope) }
}

internal val AiException.Reason.message: StringResource
    get() = when (this) {
        AiException.Reason.KEY -> Res.string.ai__error_key
        AiException.Reason.QUOTA -> Res.string.ai__error_quota
        AiException.Reason.NETWORK -> Res.string.ai__error_unreachable
        AiException.Reason.REFUSED -> Res.string.ai__error_refused
        AiException.Reason.TAP_AGAIN -> Res.string.ai__error_tap_again
        AiException.Reason.OTHER -> Res.string.ai__error
    }

/** Asks [task] for [request]; an indicator takes the icon's place while this button's own request runs. */
@Composable
fun AiButton(
    task: AiTask,
    label: StringResource,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector = Icons.WandStarsW500Rounded,
    request: suspend AiAssistant.() -> Unit,
) = OutlinedIconProgressButton(
    label = label,
    icon = icon,
    isRunning = task.running == label,
    enabled = enabled && task.running == null,
    modifier = modifier,
    onClick = { task.run(label, request) },
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun OutlinedIconProgressButton(
    label: StringResource,
    icon: ImageVector,
    isRunning: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) = OutlinedButton(onClick = onClick, enabled = enabled, shapes = ButtonDefaults.shapes(), modifier = modifier) {
    if (isRunning) {
        LoadingIndicator(Modifier.size(ButtonDefaults.IconSize))
    } else {
        Icon(icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
    }
    Text(stringResource(label), Modifier.padding(start = ButtonDefaults.IconSpacing))
}

/** A model's answer ([markdown]) under its [title], said to be one. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AiAnswerCard(title: StringResource, markdown: String, modifier: Modifier = Modifier) = Surface(
    color = MaterialTheme.colorScheme.tertiaryContainer,
    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
    shape = MaterialTheme.shapes.large,
    modifier = modifier.fillMaxWidth(),
) {
    Column(Modifier.padding(Dimens.ScreenPadding), verticalArrangement = Arrangement.spacedBy(Dimens.ItemGap)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.ItemGap)) {
            Icon(Icons.WandStarsW500Rounded, contentDescription = null)
            Text(stringResource(title), style = MaterialTheme.typography.titleMediumEmphasized)
        }
        SelectionContainer { MarkdownText(markdown, MaterialTheme.typography.bodyMedium) }
        Text(stringResource(Res.string.ai__may_be_wrong), style = MaterialTheme.typography.bodySmall)
    }
}
