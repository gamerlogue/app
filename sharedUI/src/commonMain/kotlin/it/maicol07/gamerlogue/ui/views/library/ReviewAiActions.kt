package it.maicol07.gamerlogue.ui.views.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.mohamedrejeb.richeditor.model.RichTextState
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.ai__correct
import gamerlogue.sharedui.generated.resources.ai__draft
import gamerlogue.sharedui.generated.resources.ai__find_spoilers
import gamerlogue.sharedui.generated.resources.ai__mark_spoiler
import gamerlogue.sharedui.generated.resources.ai__may_be_wrong
import gamerlogue.sharedui.generated.resources.ai__no_spoilers
import gamerlogue.sharedui.generated.resources.ai__proposal
import gamerlogue.sharedui.generated.resources.ai__spoilers_found
import gamerlogue.sharedui.generated.resources.ai__use_proposal
import gamerlogue.sharedui.generated.resources.common_cancel
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.VisibilityOffW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.WandStarsW500Rounded
import it.maicol07.gamerlogue.ui.components.AiButton
import it.maicol07.gamerlogue.ui.components.layout.AppAlertDialog
import it.maicol07.gamerlogue.ui.components.layout.LocalAppSnackbar
import it.maicol07.gamerlogue.ui.components.rememberAiTask
import it.maicol07.gamerlogue.ui.components.social.MarkdownText
import it.maicol07.gamerlogue.ui.theme.Dimens
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Help with writing [review]: a draft out of notes, corrections, and a check of [wholeReview] for spoilers. Nothing is
 * replaced or marked before the user accepts it.
 */
@Composable
internal fun ReviewAiActions(review: RichTextState, wholeReview: () -> String, isMarkedAsSpoiler: Boolean, onMarkAsSpoiler: () -> Unit) {
    val task = rememberAiTask() ?: return
    val snackbar = LocalAppSnackbar.current
    var proposal by remember { mutableStateOf<String?>(null) }
    var spoilers by remember { mutableStateOf(emptyList<String>()) }
    val hasText = review.annotatedString.isNotBlank()

    FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.ItemGap)) {
        AiButton(task, Res.string.ai__draft, enabled = hasText) { proposal = draftReview(review.toMarkdown()) }
        AiButton(task, Res.string.ai__correct, enabled = hasText) { proposal = correct(review.toMarkdown()) }
        if (!isMarkedAsSpoiler) {
            AiButton(task, Res.string.ai__find_spoilers, icon = Icons.VisibilityOffW500Rounded) {
                val text = wholeReview()
                spoilers = if (text.isBlank()) emptyList() else findSpoilers(text)
                if (spoilers.isEmpty()) snackbar.show(Res.string.ai__no_spoilers)
            }
        }
    }
    proposal?.let { text ->
        AnswerDialog(Res.string.ai__proposal, text, Res.string.ai__use_proposal, onConfirm = { review.setMarkdown(text) }) { proposal = null }
    }
    if (spoilers.isNotEmpty()) {
        val quoted = spoilers.joinToString("\n") { "- $it" }
        AnswerDialog(Res.string.ai__spoilers_found, quoted, Res.string.ai__mark_spoiler, onMarkAsSpoiler) { spoilers = emptyList() }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AnswerDialog(title: StringResource, markdown: String, confirm: StringResource, onConfirm: () -> Unit, onDismiss: () -> Unit) =
    AppAlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.WandStarsW500Rounded, contentDescription = null) },
        title = { Text(stringResource(title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Dimens.ItemGap)) {
                SelectionContainer { MarkdownText(markdown, MaterialTheme.typography.bodyMedium) }
                Text(stringResource(Res.string.ai__may_be_wrong), style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm()
                    onDismiss()
                },
                shapes = ButtonDefaults.shapes(),
            ) { Text(stringResource(confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) { Text(stringResource(Res.string.common_cancel)) }
        },
    )
