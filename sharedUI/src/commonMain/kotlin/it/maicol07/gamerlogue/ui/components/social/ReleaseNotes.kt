package it.maicol07.gamerlogue.ui.components.social

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.ai__summarize
import gamerlogue.sharedui.generated.resources.ai__summary
import it.maicol07.gamerlogue.ui.components.AiAnswerCard
import it.maicol07.gamerlogue.ui.components.AiButton
import it.maicol07.gamerlogue.ui.components.rememberAiTask
import it.maicol07.gamerlogue.ui.theme.Dimens

/** A release's notes ([html]), to translate or sum up when AI is on. */
@Composable
fun ReleaseNotesContent(html: String, modifier: Modifier = Modifier) = Column(modifier) {
    val task = rememberAiTask()
    val translatable = rememberTranslatableHtml(html)
    var summary by rememberSaveable(html) { mutableStateOf<String?>(null) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.ItemGap)) {
        TranslateButton(translatable)
        if (task != null && summary == null) AiButton(task, Res.string.ai__summarize) { summary = summarizeNotes(html) { task.partial = it } }
    }
    if (task != null) (summary ?: task.partial)?.let { AiAnswerCard(Res.string.ai__summary, it) }
    HtmlContent(translatable.texts.single())
}
