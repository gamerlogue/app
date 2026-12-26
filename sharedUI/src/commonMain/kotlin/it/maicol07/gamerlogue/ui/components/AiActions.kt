@file:Suppress("MatchingDeclarationName")

package it.maicol07.gamerlogue.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import it.maicol07.gamerlogue.services.ai.AiAssistant
import it.maicol07.gamerlogue.services.ai.AiException
import it.maicol07.gamerlogue.ui.components.layout.AppSnackbar
import it.maicol07.gamerlogue.ui.components.layout.LocalAppSnackbar
import kotlinx.coroutines.CoroutineScope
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
            }
        }
    }
}

/** Null while AI is off or no engine is ready: the caller then shows no translation action at all. */
@Composable
fun rememberTranslationTask(): AiTask? {
    val assistant = koinInject<AiAssistant>()
    val canTranslate by assistant.canTranslate.collectAsStateWithLifecycle()
    if (!canTranslate) return null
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ProgressTextButton(
    label: StringResource,
    icon: ImageVector,
    isRunning: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) = TextButton(onClick = onClick, enabled = enabled, shapes = ButtonDefaults.shapes(), modifier = modifier) {
    if (isRunning) {
        LoadingIndicator(Modifier.size(ButtonDefaults.IconSize))
    } else {
        Icon(icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
    }
    Text(stringResource(label), Modifier.padding(start = ButtonDefaults.IconSpacing))
}
