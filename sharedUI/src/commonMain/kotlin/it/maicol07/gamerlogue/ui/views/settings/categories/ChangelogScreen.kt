package it.maicol07.gamerlogue.ui.views.settings.categories

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.settings__changelog
import gamerlogue.sharedui.generated.resources.updates__changelog_current
import gamerlogue.sharedui.generated.resources.updates__changelog_empty
import gamerlogue.sharedui.generated.resources.updates__changelog_empty_hint
import gamerlogue.sharedui.generated.resources.updates__changelog_no_notes
import gamerlogue.sharedui.generated.resources.updates__changelog_prerelease
import io.github.fopwoc.nav3ksp.annotation.Branch
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.HistoryW500Rounded
import it.maicol07.gamerlogue.core.AppRelease
import it.maicol07.gamerlogue.extensions.displayTimestamp
import it.maicol07.gamerlogue.ui.components.EmptyState
import it.maicol07.gamerlogue.ui.components.layout.ScreenScaffold
import it.maicol07.gamerlogue.ui.components.social.MarkdownText
import it.maicol07.gamerlogue.ui.navigation.DetailPaneMetadata
import it.maicol07.gamerlogue.ui.navigation.RootTree
import it.maicol07.gamerlogue.ui.theme.Dimens
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val TagPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)

/** What changed in the running version and in the ones before it, as published with each release. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Branch(RootTree::class, metadata = DetailPaneMetadata::class)
@Composable
fun ChangelogView() {
    // Injected in the body: nav3ksp turns @Branch parameters into nav key properties.
    val viewModel = koinViewModel<ChangelogViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.load() }

    ScreenScaffold(title = Res.string.settings__changelog) {
        when {
            uiState.loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { LoadingIndicator() }
            uiState.releases.isEmpty() -> EmptyState(
                icon = Icons.HistoryW500Rounded,
                title = stringResource(Res.string.updates__changelog_empty),
                hint = stringResource(Res.string.updates__changelog_empty_hint),
                modifier = Modifier.fillMaxSize().padding(Dimens.ScreenPadding),
            )
            else -> LazyColumn(
                Modifier.fillMaxSize().navigationBarsPadding(),
                contentPadding = PaddingValues(Dimens.ScreenPadding),
                verticalArrangement = Arrangement.spacedBy(Dimens.SectionGap),
            ) {
                items(uiState.releases, key = AppRelease::tagName) { release ->
                    ReleaseNotes(release)
                    HorizontalDivider(Modifier.padding(top = Dimens.SectionGap))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ReleaseNotes(release: AppRelease) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(Dimens.ItemGap)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.ItemGap)) {
            Text(release.tagName, style = MaterialTheme.typography.titleMediumEmphasized)
            if (release.isCurrent) {
                ReleaseTag(stringResource(Res.string.updates__changelog_current), colors.primaryContainer, colors.onPrimaryContainer)
            }
            if (release.prerelease) {
                ReleaseTag(stringResource(Res.string.updates__changelog_prerelease), colors.tertiaryContainer, colors.onTertiaryContainer)
            }
        }
        displayTimestamp(release.publishedAt)?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        release.releaseNotes?.let { MarkdownText(it, MaterialTheme.typography.bodyMedium) }
            ?: Text(
                stringResource(Res.string.updates__changelog_no_notes),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
    }
}

/** A non-interactive label beside the version, for what sets that release apart. */
@Composable
private fun ReleaseTag(text: String, container: Color, content: Color) = Surface(
    color = container,
    contentColor = content,
    shape = MaterialTheme.shapes.small,
) {
    Text(text, Modifier.padding(TagPadding), style = MaterialTheme.typography.labelSmall)
}
