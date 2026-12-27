package it.maicol07.gamerlogue.ui.views.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.intl.Locale
import co.touchlab.kermit.Logger
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.ai__may_be_wrong
import gamerlogue.sharedui.generated.resources.translation__approve
import gamerlogue.sharedui.generated.resources.translation__not_now
import gamerlogue.sharedui.generated.resources.translation__review_message
import gamerlogue.sharedui.generated.resources.translation__review_title
import gamerlogue.sharedui.generated.resources.translation__use_original
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.TranslateW500Rounded
import it.maicol07.gamerlogue.extensions.displayName
import it.maicol07.gamerlogue.services.PendingTranslation
import it.maicol07.gamerlogue.services.ai.AiAssistant
import it.maicol07.gamerlogue.services.ai.AiException
import it.maicol07.gamerlogue.ui.components.labelRes
import it.maicol07.gamerlogue.ui.components.layout.AppAlertDialog
import it.maicol07.gamerlogue.ui.components.message
import it.maicol07.gamerlogue.ui.theme.Dimens
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/** Translates [pending] and lets the user edit it; [onSettle] gets the approved text, or null to decide later. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ReviewTranslationDialog(pending: PendingTranslation, settling: Boolean = false, onSettle: (String?) -> Unit) {
    val assistant = koinInject<AiAssistant>()
    val translation = rememberTextFieldState()
    var translating by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<StringResource?>(null) }
    LaunchedEffect(pending) {
        try {
            val answer = assistant.translate(pending.text, pending.language)
            // Not over what the user wrote or chose meanwhile.
            if (translation.text.isEmpty()) translation.setTextAndPlaceCursorAtEnd(answer)
        } catch (e: AiException) {
            Logger.w(e) { "The review couldn't be translated" }
            error = e.reason.message
        } finally {
            translating = false
        }
    }
    val language = Locale(pending.language.code).displayName()
    AppAlertDialog(
        // Not by a tap outside, which would lose the edits.
        onDismissRequest = {},
        icon = { Icon(Icons.TranslateW500Rounded, contentDescription = null) },
        title = { Text(stringResource(Res.string.translation__review_title, language)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Dimens.ItemGap)) {
                Text(stringResource(Res.string.translation__review_message, pending.services.map { stringResource(it.labelRes()) }.joinToString()))
                if (translating) LinearWavyProgressIndicator(Modifier.fillMaxWidth())
                TextField(translation, Modifier.fillMaxWidth(), label = { Text(language) })
                error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
                Text(stringResource(Res.string.ai__may_be_wrong), style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = { translation.setTextAndPlaceCursorAtEnd(pending.text) }, shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(Res.string.translation__use_original))
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSettle(translation.text.toString().trim()) },
                enabled = !settling && translation.text.isNotBlank(),
                shapes = ButtonDefaults.shapes(),
            ) { Text(stringResource(Res.string.translation__approve)) }
        },
        dismissButton = {
            TextButton(onClick = { onSettle(null) }, enabled = !settling, shapes = ButtonDefaults.shapes()) {
                Text(stringResource(Res.string.translation__not_now))
            }
        },
    )
}
