package it.maicol07.gamerlogue.ui.views.settings.categories

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.gamelist__not_owned
import gamerlogue.sharedui.generated.resources.library__completion_status
import gamerlogue.sharedui.generated.resources.library__edition
import gamerlogue.sharedui.generated.resources.library__end_date
import gamerlogue.sharedui.generated.resources.library__overall_rating
import gamerlogue.sharedui.generated.resources.library__owned
import gamerlogue.sharedui.generated.resources.library__owned_on
import gamerlogue.sharedui.generated.resources.library__platforms
import gamerlogue.sharedui.generated.resources.library__played_time
import gamerlogue.sharedui.generated.resources.library__review
import gamerlogue.sharedui.generated.resources.library__start_date
import gamerlogue.sharedui.generated.resources.settings__import_change_added_at
import gamerlogue.sharedui.generated.resources.settings__import_change_owned_platforms
import gamerlogue.sharedui.generated.resources.settings__import_changes_title
import gamerlogue.sharedui.generated.resources.sync__duration_hours
import it.maicol07.gamerlogue.extensions.displayTimestamp
import it.maicol07.gamerlogue.extensions.expressiveSegmentedColors
import it.maicol07.gamerlogue.extensions.expressiveSegmentedShapes
import it.maicol07.gamerlogue.services.EntryChange
import it.maicol07.gamerlogue.services.ExternalService
import it.maicol07.gamerlogue.ui.components.currentRatingScale
import it.maicol07.gamerlogue.ui.components.game.rememberPlatforms
import it.maicol07.gamerlogue.ui.components.labelRes
import it.maicol07.gamerlogue.ui.components.layout.AdaptiveModalSheet
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private const val MINUTES_PER_HOUR = 60
private const val DAY_LENGTH = 10

/** What importing [row] changes on the game's library entry, field by field. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ImportChangesSheet(row: LibraryImportViewModel.Row, onDismiss: () -> Unit) =
    AdaptiveModalSheet(onDismissRequest = onDismiss) {
        val changes = row.changes.orEmpty()
        LazyColumn(
            Modifier.navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            contentPadding = PaddingValues(16.dp),
        ) {
            item {
                Text(stringResource(Res.string.settings__import_changes_title), style = MaterialTheme.typography.headlineSmall)
                Text(
                    row.game?.name.orEmpty(),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            itemsIndexed(changes) { index, change ->
                val (before, after) = change.values()
                ListItem(
                    supportingContent = { Text("${before ?: "—"} → $after") },
                    colors = ListItemDefaults.expressiveSegmentedColors(),
                    shapes = ListItemDefaults.expressiveSegmentedShapes(index, changes.size),
                ) { Text(stringResource(change.label)) }
            }
        }
    }

private val EntryChange.label: StringResource
    get() = when (this) {
        is EntryChange.Owned -> Res.string.library__owned_on
        is EntryChange.Edition -> Res.string.library__edition
        is EntryChange.OwnedPlatforms -> Res.string.settings__import_change_owned_platforms
        is EntryChange.Platforms -> Res.string.library__platforms
        is EntryChange.PlayedTime -> Res.string.library__played_time
        is EntryChange.Completion -> Res.string.library__completion_status
        is EntryChange.StartDate -> Res.string.library__start_date
        is EntryChange.EndDate -> Res.string.library__end_date
        is EntryChange.AddedAt -> Res.string.settings__import_change_added_at
        is EntryChange.Rating -> Res.string.library__overall_rating
        is EntryChange.Review -> Res.string.library__review
    }

/** The value before (null when there was none) and after the change, as the UI shows them. */
@Composable
private fun EntryChange.values(): Pair<String?, String> = when (this) {
    is EntryChange.Owned -> ownedValues()
    is EntryChange.Edition -> null to name
    is EntryChange.OwnedPlatforms -> platformNames(before).ifEmpty { null } to platformNames(before + added)
    is EntryChange.Platforms -> null to platformNames(ids)
    is EntryChange.PlayedTime -> before?.let { playedTime(it) } to playedTime(after)
    is EntryChange.Completion -> null to stringResource(after.displayName)
    is EntryChange.StartDate -> null to day(after)
    is EntryChange.EndDate -> null to day(after)
    is EntryChange.AddedAt -> before?.let { day(it) } to day(after)
    is EntryChange.Rating -> null to currentRatingScale().format(after)
    is EntryChange.Review -> null to after
}

@Composable
private fun EntryChange.Owned.ownedValues(): Pair<String, String> {
    val names = before.orEmpty().map { name ->
        ExternalService.entries.find { it.name == name }?.let { stringResource(it.labelRes()) } ?: name
    }
    val old = when {
        before == null -> stringResource(Res.string.gamelist__not_owned)
        names.isEmpty() -> stringResource(Res.string.library__owned)
        else -> names.joinToString()
    }
    return old to (names + stringResource(service.labelRes())).joinToString()
}

@Composable
private fun platformNames(ids: List<Int>): String = rememberPlatforms(ids).joinToString { it.name }

@Composable
private fun playedTime(minutes: Int): String =
    stringResource(Res.string.sync__duration_hours, minutes / MINUTES_PER_HOUR, minutes % MINUTES_PER_HOUR)

/** A service date: a plain day is read at noon, so no time zone moves it. */
@Composable
private fun day(value: String): String =
    displayTimestamp(if (value.length == DAY_LENGTH) "${value}T12:00:00Z" else value) ?: value
