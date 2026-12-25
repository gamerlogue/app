package it.maicol07.gamerlogue.ui.views.settings.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import it.maicol07.gamerlogue.ui.components.layout.readableWidth
import it.maicol07.gamerlogue.ui.theme.Dimens

/** The scrolling column of a settings page, clear of the navigation bar. */
@Composable
internal fun SettingsPageColumn(content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier
        .padding(horizontal = Dimens.ScreenPadding)
        .verticalScroll(rememberScrollState())
        .readableWidth()
        .navigationBarsPadding()
        .padding(bottom = Dimens.ScreenPadding),
    content = content,
)
