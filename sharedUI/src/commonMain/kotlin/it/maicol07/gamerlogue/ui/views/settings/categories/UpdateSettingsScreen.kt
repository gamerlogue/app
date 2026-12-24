package it.maicol07.gamerlogue.ui.views.settings.categories

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alorma.compose.settings.ui.expressive.SettingsMenuLink
import com.alorma.compose.settings.ui.expressive.SettingsSwitch
import com.github.michaelbull.result.get
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.install__summary
import gamerlogue.sharedui.generated.resources.install__title
import gamerlogue.sharedui.generated.resources.settings__changelog
import gamerlogue.sharedui.generated.resources.settings__changelog_summary
import gamerlogue.sharedui.generated.resources.settings__group_updates
import gamerlogue.sharedui.generated.resources.updates__check
import gamerlogue.sharedui.generated.resources.updates__check_on_start
import gamerlogue.sharedui.generated.resources.updates__current_version
import gamerlogue.sharedui.generated.resources.updates__prereleases
import gamerlogue.sharedui.generated.resources.updates__prereleases_summary
import gamerlogue.sharedui.generated.resources.updates__up_to_date
import io.github.fopwoc.nav3ksp.annotation.Branch
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.DownloadW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.KeyboardArrowRightW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.NewsstandW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.RocketW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.ScienceW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.SystemUpdateW500Rounded
import it.maicol07.gamerlogue.BuildConfig
import it.maicol07.gamerlogue.core.AppPreferences
import it.maicol07.gamerlogue.core.AppUpdate
import it.maicol07.gamerlogue.core.ExceptionReporter
import it.maicol07.gamerlogue.core.rememberAppUpdater
import it.maicol07.gamerlogue.core.safeRequest
import it.maicol07.gamerlogue.extensions.expressiveSegmentedColors
import it.maicol07.gamerlogue.extensions.expressiveSegmentedShapes
import it.maicol07.gamerlogue.installableApp
import it.maicol07.gamerlogue.ui.components.AppUpdateDialog
import it.maicol07.gamerlogue.ui.components.InstallAppDialog
import it.maicol07.gamerlogue.ui.components.SectionIcon
import it.maicol07.gamerlogue.ui.components.layout.LocalAppSnackbar
import it.maicol07.gamerlogue.ui.components.layout.ScreenScaffold
import it.maicol07.gamerlogue.ui.components.layout.SegmentedListLayout
import it.maicol07.gamerlogue.ui.components.layout.readableWidth
import it.maicol07.gamerlogue.ui.navigation.DetailPaneMetadata
import it.maicol07.gamerlogue.ui.navigation.LocalNavigationState
import it.maicol07.gamerlogue.ui.navigation.RootTree
import it.maicol07.gamerlogue.ui.navigation.rootTree.RootNavTree
import it.maicol07.gamerlogue.ui.theme.Dimens
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/**
 * The on-demand update check with the running version, the toggle of the one at startup, the release channel and
 * the changelog. Only the changelog where the app cannot update itself (no updater): the web is always current,
 * and a desktop build run from Gradle is not the packaged app.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Branch(RootTree::class, metadata = DetailPaneMetadata::class)
@Composable
fun UpdateSettingsView() {
    // Injected in the body: nav3ksp turns @Branch parameters into nav key properties.
    val preferences = koinInject<AppPreferences>()
    val reporter = koinInject<ExceptionReporter>()
    val updater = rememberAppUpdater()
    val backStack = LocalNavigationState.current.backStack
    val snackbar = LocalAppSnackbar.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val checkOnStart by preferences.checkUpdatesOnStart.collectAsStateWithLifecycle()
    val prereleases by preferences.updatePrereleases.collectAsStateWithLifecycle()
    var found by remember { mutableStateOf<AppUpdate?>(null) }
    var installOpen by remember { mutableStateOf(false) }

    val entries = buildList<@Composable (ListItemShapes) -> Unit> {
        if (installableApp != null) {
            add { shapes ->
                SettingsMenuLink(
                    title = { Text(stringResource(Res.string.install__title)) },
                    subtitle = { Text(stringResource(Res.string.install__summary)) },
                    onClick = { installOpen = true },
                    icon = {
                        SectionIcon(
                            Icons.DownloadW500Rounded,
                            MaterialShapes.Arch,
                            colors.primaryContainer,
                            colors.onPrimaryContainer,
                        )
                    },
                    shapes = shapes,
                    colors = ListItemDefaults.expressiveSegmentedColors(),
                )
            }
        }
        if (updater != null) {
            add { shapes ->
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
                    shapes = shapes,
                    colors = ListItemDefaults.expressiveSegmentedColors(),
                )
            }
            add { shapes ->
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
                    shapes = shapes,
                )
            }
        }
        add { shapes ->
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
                shapes = shapes,
            )
        }
        add { shapes ->
            SettingsMenuLink(
                title = { Text(stringResource(Res.string.settings__changelog)) },
                subtitle = { Text(stringResource(Res.string.settings__changelog_summary)) },
                onClick = { backStack.add(RootNavTree.Changelog(since = null)) },
                icon = {
                    SectionIcon(
                        Icons.NewsstandW500Rounded,
                        MaterialShapes.Pill,
                        colors.secondaryContainer,
                        colors.onSecondaryContainer,
                    )
                },
                action = { Icon(Icons.KeyboardArrowRightW500Rounded, null) },
                shapes = shapes,
                colors = ListItemDefaults.expressiveSegmentedColors(),
            )
        }
    }

    ScreenScaffold(title = Res.string.settings__group_updates) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .readableWidth()
                .navigationBarsPadding()
                .padding(Dimens.ScreenPadding)
        ) {
            SegmentedListLayout {
                entries.forEachIndexed { index, entry ->
                    entry(ListItemDefaults.expressiveSegmentedShapes(index, entries.size))
                }
            }
        }
    }
    found?.let { AppUpdateDialog(it, onDismiss = { found = null }) }
    if (installOpen) installableApp?.let { InstallAppDialog(it, onDismiss = { installOpen = false }) }
}
