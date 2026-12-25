package it.maicol07.gamerlogue.ui.views.settings.categories

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.app_name
import gamerlogue.sharedui.generated.resources.settings__library_sync_apply
import gamerlogue.sharedui.generated.resources.settings__library_sync_group_conflicts
import gamerlogue.sharedui.generated.resources.settings__library_sync_group_from
import gamerlogue.sharedui.generated.resources.settings__library_sync_group_to
import gamerlogue.sharedui.generated.resources.settings__reviews_sync_hint
import gamerlogue.sharedui.generated.resources.settings__reviews_sync_none
import it.maicol07.gamerlogue.extensions.expressiveSegmentedColors
import it.maicol07.gamerlogue.extensions.expressiveSegmentedShapes
import it.maicol07.gamerlogue.services.ExternalService
import it.maicol07.gamerlogue.services.ReviewSyncChange
import it.maicol07.gamerlogue.services.ReviewValue
import it.maicol07.gamerlogue.services.SyncSide
import it.maicol07.gamerlogue.ui.components.HintCard
import it.maicol07.gamerlogue.ui.components.currentRatingScale
import it.maicol07.gamerlogue.ui.components.labelRes
import it.maicol07.gamerlogue.ui.components.layout.CollapsibleSectionHeader
import it.maicol07.gamerlogue.ui.components.layout.ExpandArrow
import it.maicol07.gamerlogue.ui.components.layout.collapsibleSection
import it.maicol07.gamerlogue.ui.components.social.MarkdownText
import it.maicol07.gamerlogue.ui.theme.Dimens
import org.jetbrains.compose.resources.stringResource

/** Lines of a review text a collapsed plan row shows, like the profile's review list. */
private const val PREVIEW_LINES = 3

/**
 * The review sync plan the sync screen shows before writing
 * ([it.maicol07.gamerlogue.ui.components.WebSession.confirmReviews]): reviews received from the service, sent to it,
 * and conflicts, where the user picks the review to keep. Rows read like the profile's reviews and open to the whole
 * text from the arrow; tapping a settled row leaves it out. [onApply] gets the changes to apply, each with the kept side
 * as its winner.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ReviewSyncPlan(
    service: ExternalService,
    changes: List<ReviewSyncChange>,
    onApply: (List<ReviewSyncChange>) -> Unit,
) {
    val state = remember(changes) { PlanState() }
    val serviceName = stringResource(service.labelRes())
    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            item(key = "hint") {
                HintCard(stringResource(Res.string.settings__reviews_sync_hint), Modifier.padding(bottom = 8.dp))
            }
            reviewGroups(changes, serviceName, state)
        }
        Button(
            onClick = {
                onApply(
                    changes.filter { state.excluded[it.gameId] != true }
                        .map { it.copy(winner = state.kept(it)) },
                )
            },
            shapes = ButtonDefaults.shapes(),
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
        ) { Text(stringResource(Res.string.settings__library_sync_apply)) }
    }
}

/** What the user did on the plan, by IGDB id: the side picked for a conflict, the rows left out and the ones opened. */
private class PlanState {
    val choice = mutableStateMapOf<Int, SyncSide>()
    val excluded = mutableStateMapOf<Int, Boolean>()
    val expanded = mutableStateMapOf<Int, Boolean>()
    val collapsedGroups = mutableStateMapOf<String, Boolean>()

    /** The side kept for [change]: its winner, or for a conflict the one picked (Gamerlogue's at first). */
    fun kept(change: ReviewSyncChange) = choice[change.gameId] ?: change.winner ?: SyncSide.LOCAL
}

/** The plan's groups (received, sent, conflicts), each collapsing on its header's tap. */
private fun LazyListScope.reviewGroups(changes: List<ReviewSyncChange>, serviceName: String, state: PlanState) {
    val (conflicts, settled) = changes.partition { it.winner == null }
    val (pulled, pushed) = settled.partition { it.winner == SyncSide.REMOTE }
    listOf(
        Res.string.settings__library_sync_group_from to pulled,
        Res.string.settings__library_sync_group_to to pushed,
        Res.string.settings__library_sync_group_conflicts to conflicts,
    ).filter { it.second.isNotEmpty() }.forEach { (title, group) ->
        val open = state.collapsedGroups[title.key] != true
        collapsibleSection(
            key = "group-${title.key}",
            rows = group,
            rowKey = { it.gameId },
            expanded = open,
            header = { shapes, modifier ->
                CollapsibleSectionHeader(
                    title = stringResource(title, serviceName, group.size),
                    icon = null,
                    supporting = null,
                    expanded = open,
                    shapes = shapes,
                    onToggle = { state.collapsedGroups[title.key] = open },
                    modifier = modifier,
                )
            },
        ) { change, position, count ->
            ReviewPlanItem(change, serviceName, state, position, count)
        }
    }
}

/**
 * A plan row, shaped like the profile's review cards: the game's cover and name, then each side's rating and rendered
 * text, cut short until the row is opened. A conflict picks its side; any other row is toggled to leave it out.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ReviewPlanItem(
    change: ReviewSyncChange,
    serviceName: String,
    state: PlanState,
    index: Int,
    count: Int,
) {
    val app = stringResource(Res.string.app_name)
    val conflict = change.winner == null
    val expanded = state.expanded[change.gameId] == true
    val toggleExpanded = { state.expanded[change.gameId] = !expanded }
    val modifier = Modifier.fillMaxWidth().animateContentSize()
    val shapes = ListItemDefaults.expressiveSegmentedShapes(index, count)
    val colors = ListItemDefaults.expressiveSegmentedColors()
    val leading = @Composable { GameCover(change.coverImageId, change.name) }
    val title = @Composable {
        Text(change.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    val supporting = @Composable {
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.ItemGap)) {
            ReviewSide(app, change.local, expanded)
            ReviewSide(serviceName, change.remote, expanded)
            if (conflict) SidePicker(change, app, serviceName, state)
        }
    }
    if (conflict) {
        // A conflict is always applied: the tap opens it, the side is picked below.
        SegmentedListItem(
            onClick = toggleExpanded,
            shapes = shapes,
            modifier = modifier,
            colors = colors,
            leadingContent = leading,
            trailingContent = { ExpandArrow(expanded, Modifier) },
            supportingContent = supporting,
            content = title,
        )
    } else {
        // The tap includes/excludes the row; the arrow (or a long press) opens it.
        SegmentedListItem(
            checked = state.excluded[change.gameId] != true,
            onCheckedChange = { state.excluded[change.gameId] = !it },
            shapes = shapes,
            modifier = modifier,
            colors = colors,
            leadingContent = leading,
            trailingContent = {
                IconButton(onClick = toggleExpanded, shapes = IconButtonDefaults.shapes()) {
                    ExpandArrow(expanded, Modifier)
                }
            },
            supportingContent = supporting,
            onLongClick = toggleExpanded,
            content = title,
        )
    }
}

/** A conflict's choice of the review to keep: Gamerlogue's or the service's. */
@Composable
private fun SidePicker(change: ReviewSyncChange, app: String, serviceName: String, state: PlanState) =
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        val sides = listOf(SyncSide.LOCAL to app, SyncSide.REMOTE to serviceName)
        sides.forEachIndexed { i, (side, name) ->
            SegmentedButton(
                selected = state.kept(change) == side,
                onClick = { state.choice[change.gameId] = side },
                shape = SegmentedButtonDefaults.itemShape(index = i, count = 2),
            ) { Text(name) }
        }
    }

/**
 * One side's review in a plan row, on its own tonal block so Gamerlogue's and the service's read apart: who holds it
 * with its rating, then its text rendered from Markdown.
 */
@Composable
private fun ReviewSide(side: String, review: ReviewValue, expanded: Boolean) = Surface(
    color = MaterialTheme.colorScheme.surfaceContainerHighest,
    shape = MaterialTheme.shapes.medium,
    modifier = Modifier.fillMaxWidth(),
) {
    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        val scale = currentRatingScale()
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.ItemGap)) {
            Text(side, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            review.rating?.let { Text("★ ${scale.format(it)}", style = MaterialTheme.typography.labelLarge) }
        }
        val text = review.text?.takeIf { it.isNotBlank() }
        if (text != null) {
            MarkdownText(
                text,
                MaterialTheme.typography.bodyMedium,
                maxLines = if (expanded) Int.MAX_VALUE else PREVIEW_LINES,
            )
        } else if (review.rating == null) {
            Text(
                stringResource(Res.string.settings__reviews_sync_none),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
