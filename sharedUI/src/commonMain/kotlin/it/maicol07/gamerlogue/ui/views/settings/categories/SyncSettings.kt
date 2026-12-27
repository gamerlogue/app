package it.maicol07.gamerlogue.ui.views.settings.categories

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alorma.compose.settings.ui.expressive.SettingsButtonGroup
import com.alorma.compose.settings.ui.expressive.SettingsMenuLink
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.settings__service_web_unsupported
import gamerlogue.sharedui.generated.resources.settings__sync
import gamerlogue.sharedui.generated.resources.sync__history
import gamerlogue.sharedui.generated.resources.sync__history_summary
import gamerlogue.sharedui.generated.resources.sync__owned_import_status
import gamerlogue.sharedui.generated.resources.sync__period
import gamerlogue.sharedui.generated.resources.sync__period_hours
import gamerlogue.sharedui.generated.resources.sync__period_off
import gamerlogue.sharedui.generated.resources.sync__period_summary
import gamerlogue.sharedui.generated.resources.sync__recently_played
import gamerlogue.sharedui.generated.resources.sync__recently_played_days
import io.github.fopwoc.nav3ksp.annotation.Branch
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.HistoryW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.Inventory2W500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.PlayCircleW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.TimerW500Rounded
import it.maicol07.gamerlogue.core.AppPreferences
import it.maicol07.gamerlogue.core.ownedImportStatuses
import it.maicol07.gamerlogue.core.recentlyPlayedDayChoices
import it.maicol07.gamerlogue.extensions.expressiveSegmentedColors
import it.maicol07.gamerlogue.services.isServiceSyncSupported
import it.maicol07.gamerlogue.ui.components.SectionIcon
import it.maicol07.gamerlogue.ui.components.layout.ScreenScaffold
import it.maicol07.gamerlogue.ui.navigation.DetailPaneMetadata
import it.maicol07.gamerlogue.ui.navigation.LocalNavigationState
import it.maicol07.gamerlogue.ui.navigation.RootTree
import it.maicol07.gamerlogue.ui.navigation.rootTree.RootNavTree
import it.maicol07.gamerlogue.ui.views.settings.components.SettingsPageColumn
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

private val SyncPeriods = listOf(0, 3, 6, 12, 24)

/** The rows of [SyncSettings], for their segmented shapes. */
private const val SyncSettingsRows = 4

@Branch(RootTree::class, metadata = DetailPaneMetadata::class)
@Composable
fun SyncSettingsView() = ScreenScaffold(title = Res.string.settings__sync) {
    if (isServiceSyncSupported) {
        val viewModel = koinViewModel<LinkedServicesViewModel>()
        val periodHours by viewModel.syncPeriodHours.collectAsStateWithLifecycle()
        val backStack = LocalNavigationState.current.backStack
        SettingsPageColumn {
            SyncSettings(periodHours, viewModel::setSyncPeriodHours, onOpenHistory = { backStack.add(RootNavTree.SyncHistory) })
        }
    } else {
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(
                stringResource(Res.string.settings__service_web_unsupported),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** How often the enabled syncs run on their own, where imported owned games go, and the way to the history of every sync. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SyncSettings(periodHours: Int, onPeriodSelect: (Int) -> Unit, onOpenHistory: () -> Unit) {
    val labels = SyncPeriods.associateWith {
        if (it == 0) stringResource(Res.string.sync__period_off) else stringResource(Res.string.sync__period_hours, it)
    }
    val preferences = koinInject<AppPreferences>()
    val ownedImportStatus by preferences.ownedImportStatus.collectAsStateWithLifecycle()
    val statusLabels = ownedImportStatuses.associateWith { stringResource(it.displayName) }
    val recentlyPlayedDays by preferences.recentlyPlayedDays.collectAsStateWithLifecycle()
    val dayLabels = recentlyPlayedDayChoices.associateWith { stringResource(Res.string.sync__recently_played_days, it) }
    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
        SettingsButtonGroup(
            title = { Text(stringResource(Res.string.sync__period)) },
            items = SyncPeriods,
            selectedItem = periodHours,
            onItemSelected = onPeriodSelect,
            icon = {
                SectionIcon(
                    Icons.TimerW500Rounded,
                    MaterialShapes.Cookie4Sided,
                    MaterialTheme.colorScheme.primaryContainer,
                    MaterialTheme.colorScheme.onPrimaryContainer,
                )
            },
            itemTitleMap = { labels.getValue(it) },
            colors = ListItemDefaults.expressiveSegmentedColors(),
            shapes = ListItemDefaults.segmentedShapes(0, SyncSettingsRows),
        )
        SettingsButtonGroup(
            title = { Text(stringResource(Res.string.sync__owned_import_status)) },
            items = ownedImportStatuses,
            selectedItem = ownedImportStatus,
            onItemSelected = preferences::setOwnedImportStatus,
            icon = {
                SectionIcon(
                    Icons.Inventory2W500Rounded,
                    MaterialShapes.Gem,
                    MaterialTheme.colorScheme.secondaryContainer,
                    MaterialTheme.colorScheme.onSecondaryContainer,
                )
            },
            itemTitleMap = { statusLabels.getValue(it) },
            colors = ListItemDefaults.expressiveSegmentedColors(),
            shapes = ListItemDefaults.segmentedShapes(1, SyncSettingsRows),
        )
        SettingsButtonGroup(
            title = { Text(stringResource(Res.string.sync__recently_played)) },
            items = recentlyPlayedDayChoices,
            selectedItem = recentlyPlayedDays,
            onItemSelected = preferences::setRecentlyPlayedDays,
            icon = {
                SectionIcon(
                    Icons.PlayCircleW500Rounded,
                    MaterialShapes.Cookie6Sided,
                    MaterialTheme.colorScheme.tertiaryContainer,
                    MaterialTheme.colorScheme.onTertiaryContainer,
                )
            },
            itemTitleMap = { dayLabels.getValue(it) },
            colors = ListItemDefaults.expressiveSegmentedColors(),
            shapes = ListItemDefaults.segmentedShapes(2, SyncSettingsRows),
        )
        SettingsMenuLink(
            title = { Text(stringResource(Res.string.sync__history)) },
            subtitle = { Text(stringResource(Res.string.sync__history_summary)) },
            icon = {
                SectionIcon(
                    Icons.HistoryW500Rounded,
                    MaterialShapes.Clover4Leaf,
                    MaterialTheme.colorScheme.tertiaryContainer,
                    MaterialTheme.colorScheme.onTertiaryContainer,
                )
            },
            onClick = onOpenHistory,
            colors = ListItemDefaults.expressiveSegmentedColors(),
            shapes = ListItemDefaults.segmentedShapes(SyncSettingsRows - 1, SyncSettingsRows),
        )
        Text(
            stringResource(Res.string.sync__period_summary),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
}
