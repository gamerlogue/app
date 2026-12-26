package it.maicol07.gamerlogue.ui.views.settings.categories

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Badge
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import it.maicol07.gamerlogue.extensions.expressiveSegmentedColors
import it.maicol07.gamerlogue.extensions.expressiveSegmentedShapes
import it.maicol07.gamerlogue.ui.components.EmptyState
import it.maicol07.gamerlogue.ui.components.layout.ExpandArrow
import it.maicol07.gamerlogue.ui.components.layout.ReadableWidthLayout
import it.maicol07.gamerlogue.ui.components.layout.ScreenScaffold
import it.maicol07.gamerlogue.ui.components.layout.SegmentedListLayout
import it.maicol07.gamerlogue.ui.components.layout.rememberCollapsibleHeaderShapes
import it.maicol07.gamerlogue.ui.components.social.ReleaseNotesContent
import it.maicol07.gamerlogue.ui.navigation.DetailPaneMetadata
import it.maicol07.gamerlogue.ui.navigation.RootTree
import it.maicol07.gamerlogue.ui.theme.Dimens
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * What changed in the running version and in the ones before it, as published with each release. Opened after an
 * update, [since] is the version updated from: every release installed since then starts open, skipped ones included.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Branch(RootTree::class, metadata = DetailPaneMetadata::class)
@Composable
fun ChangelogView(since: String?) {
    // Injected in the body: nav3ksp turns @Branch parameters into nav key properties.
    val viewModel = koinViewModel<ChangelogViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel, since) { viewModel.load(since) }

    ScreenScaffold(title = Res.string.settings__changelog) {
        when {
            uiState.loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { LoadingIndicator() }
            uiState.releases.isEmpty() -> EmptyState(
                icon = Icons.HistoryW500Rounded,
                title = stringResource(Res.string.updates__changelog_empty),
                hint = stringResource(Res.string.updates__changelog_empty_hint),
                modifier = Modifier.fillMaxSize().padding(Dimens.ScreenPadding),
            )
            else -> ReadableWidthLayout { side ->
                LazyColumn(
                    Modifier.fillMaxSize().navigationBarsPadding(),
                    contentPadding = PaddingValues(horizontal = Dimens.ScreenPadding + side, vertical = Dimens.ScreenPadding),
                    verticalArrangement = Arrangement.spacedBy(Dimens.ItemGap),
                ) {
                    items(uiState.releases, key = AppRelease::tagName) { release ->
                        // Without a version to start from, the newest release is the one the user came to read.
                        val startOpen = since?.let(release::isInstalledSince) ?: (release == uiState.releases.first())
                        ReleaseSection(release, startOpen)
                    }
                }
            }
        }
    }
}

/**
 * One release, like a linked service's row: the segment with its version, which opens onto the segment with its
 * notes. [startOpen] is only the first state, so collapsing the newest release keeps it collapsed.
 */
@Composable
private fun ReleaseSection(release: AppRelease, startOpen: Boolean) {
    var expanded by rememberSaveable(release.tagName) { mutableStateOf(startOpen) }
    SegmentedListLayout(Modifier.fillMaxWidth()) {
        ReleaseHeader(release, expanded, rememberCollapsibleHeaderShapes(expanded)) { expanded = !expanded }
        AnimatedVisibility(expanded) { ReleaseNotes(release) }
    }
}

/** The release's own segment: version, badges, publication date and the arrow that opens its notes. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ReleaseHeader(
    release: AppRelease,
    expanded: Boolean,
    shapes: ListItemShapes,
    onToggle: () -> Unit,
) = SegmentedListItem(
    onClick = onToggle,
    shapes = shapes,
    colors = ListItemDefaults.expressiveSegmentedColors(),
    supportingContent = displayTimestamp(release.publishedAt)?.let { { Text(it) } },
    trailingContent = { ExpandArrow(expanded, Modifier) },
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.ItemGap)) {
        Text(release.tagName, style = MaterialTheme.typography.titleMedium)
        if (release.isCurrent) Badge { Text(stringResource(Res.string.updates__changelog_current)) }
        if (release.prerelease) Badge { Text(stringResource(Res.string.updates__changelog_prerelease)) }
    }
}

/** The notes of a release, as the second segment of its group. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ReleaseNotes(release: AppRelease) = SegmentedListItem(
    shapes = ListItemDefaults.expressiveSegmentedShapes(index = 1, count = 2),
    colors = ListItemDefaults.expressiveSegmentedColors(),
) {
    release.releaseNotes?.let { ReleaseNotesContent(it) }
        ?: Text(
            stringResource(Res.string.updates__changelog_no_notes),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
}
