package it.maicol07.gamerlogue.ui.views.settings.categories

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.alorma.compose.settings.ui.expressive.SettingsMenuLink
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.backup__automatic_note
import gamerlogue.sharedui.generated.resources.backup__folder
import gamerlogue.sharedui.generated.resources.backup__folder_forget
import gamerlogue.sharedui.generated.resources.backup__folder_none
import gamerlogue.sharedui.generated.resources.backup__group_automatic
import gamerlogue.sharedui.generated.resources.backup__interval
import gamerlogue.sharedui.generated.resources.backup__interval_daily
import gamerlogue.sharedui.generated.resources.backup__interval_monthly
import gamerlogue.sharedui.generated.resources.backup__interval_off
import gamerlogue.sharedui.generated.resources.backup__interval_twice_daily
import gamerlogue.sharedui.generated.resources.backup__interval_weekly
import gamerlogue.sharedui.generated.resources.backup__last_error
import gamerlogue.sharedui.generated.resources.backup__last_never
import gamerlogue.sharedui.generated.resources.backup__last_run
import gamerlogue.sharedui.generated.resources.backup__now
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.CloseW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.FolderW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.KeyboardArrowRightW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.SaveW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.ScheduleW500Rounded
import it.maicol07.gamerlogue.extensions.expressiveSegmentedColors
import it.maicol07.gamerlogue.extensions.expressiveSegmentedShapes
import it.maicol07.gamerlogue.services.backup.BackupDestination
import it.maicol07.gamerlogue.services.backup.BackupIntervals
import it.maicol07.gamerlogue.services.backup.BackupRun
import it.maicol07.gamerlogue.ui.components.SectionIcon
import it.maicol07.gamerlogue.ui.components.layout.SegmentedListLayout
import it.maicol07.gamerlogue.ui.views.settings.components.SettingsGroupHeader
import it.maicol07.gamerlogue.ui.views.settings.components.SingleChoiceAlertDialog
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/** The destination folder, how often the backup runs on its own, how the last one went, and a run on demand. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
@Suppress("LongParameterList") // One callback per row; a state object would only move the count.
internal fun AutomaticBackupSettings(
    folderName: String?,
    intervalHours: Int,
    lastRun: BackupRun?,
    busy: Boolean,
    onPickFolder: () -> Unit,
    onForgetFolder: () -> Unit,
    onIntervalSelect: (Int) -> Unit,
    onBackupNow: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var intervalDialogOpen by remember { mutableStateOf(false) }

    SettingsGroupHeader(stringResource(Res.string.backup__group_automatic))
    SegmentedListLayout {
        SettingsMenuLink(
            title = { Text(stringResource(Res.string.backup__folder)) },
            subtitle = { Text(folderName ?: stringResource(Res.string.backup__folder_none)) },
            enabled = !busy,
            onClick = onPickFolder,
            icon = {
                SectionIcon(
                    Icons.FolderW500Rounded,
                    MaterialShapes.Cookie6Sided,
                    colors.primaryContainer,
                    colors.onPrimaryContainer,
                )
            },
            action = if (folderName != null) {
                {
                    IconButton(onClick = onForgetFolder, enabled = !busy) {
                        Icon(Icons.CloseW500Rounded, stringResource(Res.string.backup__folder_forget))
                    }
                }
            } else {
                null
            },
            shapes = ListItemDefaults.expressiveSegmentedShapes(0, ROWS),
            colors = ListItemDefaults.expressiveSegmentedColors(),
        )
        // A row with its own dialog, not a button group: the intervals read as words, which a phone has no room for.
        SettingsMenuLink(
            title = { Text(stringResource(Res.string.backup__interval)) },
            subtitle = { Text(stringResource(intervalHours.intervalLabel)) },
            enabled = folderName != null,
            onClick = { intervalDialogOpen = true },
            icon = {
                SectionIcon(
                    Icons.ScheduleW500Rounded,
                    MaterialShapes.Cookie4Sided,
                    colors.secondaryContainer,
                    colors.onSecondaryContainer,
                )
            },
            action = { Icon(Icons.KeyboardArrowRightW500Rounded, null) },
            shapes = ListItemDefaults.expressiveSegmentedShapes(1, ROWS),
            colors = ListItemDefaults.expressiveSegmentedColors(),
        )
        SettingsMenuLink(
            title = { Text(stringResource(Res.string.backup__now)) },
            subtitle = { Text(lastRun.summary()) },
            enabled = !busy && folderName != null,
            onClick = onBackupNow,
            icon = {
                SectionIcon(
                    Icons.SaveW500Rounded,
                    MaterialShapes.Gem,
                    colors.tertiaryContainer,
                    colors.onTertiaryContainer,
                )
            },
            action = if (busy) ({ LoadingIndicator() }) else null,
            shapes = ListItemDefaults.expressiveSegmentedShapes(2, ROWS),
            colors = ListItemDefaults.expressiveSegmentedColors(),
        )
    }
    Text(
        stringResource(Res.string.backup__automatic_note, BackupDestination.KEEP),
        Modifier.padding(vertical = 8.dp),
        style = MaterialTheme.typography.bodySmall,
        color = colors.onSurfaceVariant,
    )

    if (intervalDialogOpen) {
        SingleChoiceAlertDialog(
            dialogTitle = stringResource(Res.string.backup__interval),
            items = BackupIntervals,
            selectedItem = intervalHours,
            onItemSelect = { hours ->
                onIntervalSelect(hours)
                intervalDialogOpen = false
            },
            // An interval is always set: there is nothing to clear.
            onClear = null,
            onDismiss = { intervalDialogOpen = false },
            itemTitle = { stringResource(it.intervalLabel) },
        )
    }
}

/** The error of the last attempt, else when the last backup was taken, else that none has run. */
@Composable
private fun BackupRun?.summary(): String = when {
    this == null -> stringResource(Res.string.backup__last_never)
    error != null -> stringResource(Res.string.backup__last_error, error)
    atEpochMillis != null -> stringResource(
        Res.string.backup__last_run,
        Instant.fromEpochMilliseconds(atEpochMillis).toLocalDateTime(TimeZoneContext.System.currentTimeZone()).toString(),
    )
    else -> stringResource(Res.string.backup__last_never)
}

private val Int.intervalLabel
    get() = when (this) {
        0 -> Res.string.backup__interval_off
        HALF_DAY -> Res.string.backup__interval_twice_daily
        DAY -> Res.string.backup__interval_daily
        WEEK -> Res.string.backup__interval_weekly
        else -> Res.string.backup__interval_monthly
    }

private const val ROWS = 3
private const val HALF_DAY = 12
private const val DAY = 24
private const val WEEK = 24 * 7
