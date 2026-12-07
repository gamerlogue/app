package it.maicol07.gamerlogue.ui.views.settings

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alorma.compose.settings.ui.expressive.SettingsMenuLink
import com.alorma.compose.settings.ui.expressive.SettingsSwitch
import com.github.michaelbull.result.get
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.settings__group_updates
import gamerlogue.sharedui.generated.resources.updates__check
import gamerlogue.sharedui.generated.resources.updates__check_on_start
import gamerlogue.sharedui.generated.resources.updates__current_version
import gamerlogue.sharedui.generated.resources.updates__prereleases
import gamerlogue.sharedui.generated.resources.updates__prereleases_summary
import gamerlogue.sharedui.generated.resources.updates__up_to_date
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.RocketW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.ScienceW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.SystemUpdateW500Rounded
import it.maicol07.gamerlogue.BuildConfig
import it.maicol07.gamerlogue.core.AppPreferences
import it.maicol07.gamerlogue.core.AppUpdate
import it.maicol07.gamerlogue.core.AppUpdater
import it.maicol07.gamerlogue.core.ExceptionReporter
import it.maicol07.gamerlogue.core.safeRequest
import it.maicol07.gamerlogue.extensions.expressiveSegmentedColors
import it.maicol07.gamerlogue.extensions.expressiveSegmentedShapes
import it.maicol07.gamerlogue.ui.components.AppUpdateDialog
import it.maicol07.gamerlogue.ui.components.SectionIcon
import it.maicol07.gamerlogue.ui.components.layout.LocalAppSnackbar
import it.maicol07.gamerlogue.ui.components.layout.SegmentedListLayout
import it.maicol07.gamerlogue.ui.views.settings.components.SettingsGroupHeader
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

private const val EntryCount = 3

/**
 * The on-demand update check with the running version, the toggle of the one at startup and the release channel,
 * which also decides whether a pre-release counts as an update.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun UpdatesGroup(updater: AppUpdater) {
    val preferences = koinInject<AppPreferences>()
    val reporter = koinInject<ExceptionReporter>()
    val snackbar = LocalAppSnackbar.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val checkOnStart by preferences.checkUpdatesOnStart.collectAsStateWithLifecycle()
    val prereleases by preferences.updatePrereleases.collectAsStateWithLifecycle()
    var found by remember { mutableStateOf<AppUpdate?>(null) }

    SettingsGroupHeader(stringResource(Res.string.settings__group_updates))
    SegmentedListLayout {
        SettingsMenuLink(
            title = { Text(stringResource(Res.string.updates__check)) },
            subtitle = { Text(stringResource(Res.string.updates__current_version, BuildConfig.APP_VERSION)) },
            onClick = {
                scope.launch {
                    val result = reporter.safeRequest { updater.check() }
                    if (!result.isOk) return@launch
                    found = result.get() ?: return@launch snackbar.show(Res.string.updates__up_to_date)
                }
            },
            icon = {
                SectionIcon(
                    Icons.SystemUpdateW500Rounded,
                    MaterialShapes.Gem,
                    colors.primaryContainer,
                    colors.onPrimaryContainer,
                )
            },
            shapes = ListItemDefaults.expressiveSegmentedShapes(0, EntryCount),
            colors = ListItemDefaults.expressiveSegmentedColors(),
        )
        SettingsSwitch(
            checkOnStart,
            title = { Text(stringResource(Res.string.updates__check_on_start)) },
            icon = {
                SectionIcon(
                    Icons.RocketW500Rounded,
                    MaterialShapes.Sunny,
                    colors.secondaryContainer,
                    colors.onSecondaryContainer,
                )
            },
            onCheckedChange = preferences::setCheckUpdatesOnStart,
            colors = ListItemDefaults.expressiveSegmentedColors(),
            shapes = ListItemDefaults.expressiveSegmentedShapes(1, EntryCount),
        )
        SettingsSwitch(
            prereleases,
            title = { Text(stringResource(Res.string.updates__prereleases)) },
            subtitle = { Text(stringResource(Res.string.updates__prereleases_summary)) },
            icon = {
                SectionIcon(
                    Icons.ScienceW500Rounded,
                    MaterialShapes.Clover4Leaf,
                    colors.tertiaryContainer,
                    colors.onTertiaryContainer,
                )
            },
            onCheckedChange = preferences::setUpdatePrereleases,
            colors = ListItemDefaults.expressiveSegmentedColors(),
            shapes = ListItemDefaults.expressiveSegmentedShapes(2, EntryCount),
        )
    }
    found?.let { AppUpdateDialog(it, onDismiss = { found = null }) }
}
