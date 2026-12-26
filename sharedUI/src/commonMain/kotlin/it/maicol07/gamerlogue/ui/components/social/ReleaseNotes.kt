package it.maicol07.gamerlogue.ui.components.social

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** A release's notes ([html]), to translate when AI is on. */
@Composable
fun ReleaseNotesContent(html: String, modifier: Modifier = Modifier) = Column(modifier) {
    val translatable = rememberTranslatableHtml(html)
    TranslateButton(translatable)
    HtmlContent(translatable.texts.single())
}
