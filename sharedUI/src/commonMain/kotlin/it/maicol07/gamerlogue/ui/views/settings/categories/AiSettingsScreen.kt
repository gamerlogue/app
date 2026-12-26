package it.maicol07.gamerlogue.ui.views.settings.categories

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.intl.Locale
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alorma.compose.settings.ui.expressive.SettingsMenuLink
import com.alorma.compose.settings.ui.expressive.SettingsSwitch
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.ai__delete
import gamerlogue.sharedui.generated.resources.ai__delete_message
import gamerlogue.sharedui.generated.resources.ai__download
import gamerlogue.sharedui.generated.resources.ai__downloading
import gamerlogue.sharedui.generated.resources.ai__enable
import gamerlogue.sharedui.generated.resources.ai__enable_description
import gamerlogue.sharedui.generated.resources.ai__error_corrupted
import gamerlogue.sharedui.generated.resources.ai__error_network
import gamerlogue.sharedui.generated.resources.ai__error_space
import gamerlogue.sharedui.generated.resources.ai__local_description
import gamerlogue.sharedui.generated.resources.ai__local_title
import gamerlogue.sharedui.generated.resources.ai__model_12b
import gamerlogue.sharedui.generated.resources.ai__model_browser
import gamerlogue.sharedui.generated.resources.ai__model_e4b
import gamerlogue.sharedui.generated.resources.ai__model_nano
import gamerlogue.sharedui.generated.resources.ai__verifying
import gamerlogue.sharedui.generated.resources.common_cancel
import gamerlogue.sharedui.generated.resources.settings__ai
import gamerlogue.sharedui.generated.resources.translation__language
import gamerlogue.sharedui.generated.resources.translation__language_app
import gamerlogue.sharedui.generated.resources.translation__title
import io.github.fopwoc.nav3ksp.annotation.Branch
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.CloseW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.DeleteW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.DownloadW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.LanguageW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.WandStarsW500Rounded
import it.maicol07.gamerlogue.core.AppPreferences
import it.maicol07.gamerlogue.extensions.displayName
import it.maicol07.gamerlogue.extensions.expressiveSegmentedColors
import it.maicol07.gamerlogue.services.ai.LocalAi
import it.maicol07.gamerlogue.services.ai.LocalModel
import it.maicol07.gamerlogue.services.ai.ModelState
import it.maicol07.gamerlogue.services.ai.TranslationLanguage
import it.maicol07.gamerlogue.ui.components.ConfirmDialog
import it.maicol07.gamerlogue.ui.components.SectionIcon
import it.maicol07.gamerlogue.ui.components.layout.ScreenScaffold
import it.maicol07.gamerlogue.ui.components.layout.SegmentedListLayout
import it.maicol07.gamerlogue.ui.navigation.DetailPaneMetadata
import it.maicol07.gamerlogue.ui.navigation.RootTree
import it.maicol07.gamerlogue.ui.theme.Dimens
import it.maicol07.gamerlogue.ui.views.settings.components.SettingsGroupHeader
import it.maicol07.gamerlogue.ui.views.settings.components.SettingsPageColumn
import it.maicol07.gamerlogue.ui.views.settings.components.SingleChoiceAlertDialog
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.math.roundToInt

@Branch(RootTree::class, metadata = DetailPaneMetadata::class)
@Composable
fun AiSettingsView() = ScreenScaffold(title = Res.string.settings__ai) {
    SettingsPageColumn { AiSettings() }
}

@Composable
internal fun AiSettings() {
    val preferences = koinInject<AppPreferences>()
    val local = koinInject<LocalAi>()
    val aiEnabled by preferences.aiEnabled.collectAsStateWithLifecycle()
    val language by preferences.translationLanguage.collectAsStateWithLifecycle()
    val selected by preferences.aiEngine.collectAsStateWithLifecycle()
    val models by local.models.collectAsStateWithLifecycle()
    val states by local.states.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    SegmentedListLayout {
        AiSwitch(aiEnabled) { enabled ->
            preferences.setAiEnabled(enabled)
            if (!enabled && models.isNotEmpty()) local.stop()
        }
    }
    if (!aiEnabled) return

    SettingsGroupHeader(stringResource(Res.string.translation__title))
    SegmentedListLayout { TargetLanguageSetting(language, preferences::setTranslationLanguage) }

    if (models.isNotEmpty()) {
        SettingsGroupHeader(stringResource(Res.string.ai__local_title))
        Text(
            stringResource(Res.string.ai__local_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = Dimens.ScreenPadding, vertical = Dimens.ItemGap)
        )
        SegmentedListLayout {
            models.forEachIndexed { index, model ->
                ModelItem(
                    model = model,
                    state = states[model] ?: ModelState.Absent,
                    isSelected = selected == model,
                    index = index,
                    count = models.size,
                    onSelect = { preferences.setAiEngine(model) },
                    onDownload = {
                        // Chosen right away, so it translates as soon as it is ready.
                        if (selected == null) preferences.setAiEngine(model)
                        local.download(model)
                    },
                    onCancel = { local.cancelDownload(model) },
                    onDelete = {
                        if (selected == model) preferences.setAiEngine(null)
                        scope.launch { local.delete(model) }
                    },
                )
            }
        }
    }
    CloudAiSettings()
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TargetLanguageSetting(selected: TranslationLanguage?, onSelect: (TranslationLanguage?) -> Unit) {
    var dialogOpen by remember { mutableStateOf(false) }
    SettingsMenuLink(
        title = { Text(stringResource(Res.string.translation__language)) },
        subtitle = { Text(selected?.let { Locale(it.code).displayName() } ?: stringResource(Res.string.translation__language_app)) },
        icon = {
            SectionIcon(
                Icons.LanguageW500Rounded,
                MaterialShapes.Clover4Leaf,
                MaterialTheme.colorScheme.tertiaryContainer,
                MaterialTheme.colorScheme.onTertiaryContainer
            )
        },
        onClick = { dialogOpen = true },
        colors = ListItemDefaults.expressiveSegmentedColors(),
        shapes = ListItemDefaults.segmentedShapes(0, 1)
    )
    if (dialogOpen) {
        SingleChoiceAlertDialog(
            dialogTitle = stringResource(Res.string.translation__language),
            selectedItem = selected,
            items = TranslationLanguage.entries,
            onItemSelect = {
                onSelect(it)
                dialogOpen = false
            },
            // No language follows the app's.
            onClear = {
                onSelect(null)
                dialogOpen = false
            },
            onDismiss = { dialogOpen = false },
            itemTitle = { Locale(it.code).displayName() },
        )
    }
}

/** The switch over everything that uses AI. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AiSwitch(isEnabled: Boolean, onToggle: (Boolean) -> Unit) = SettingsSwitch(
    isEnabled,
    title = { Text(stringResource(Res.string.ai__enable)) },
    subtitle = { Text(stringResource(Res.string.ai__enable_description)) },
    icon = {
        SectionIcon(
            Icons.WandStarsW500Rounded,
            MaterialShapes.Sunny,
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer
        )
    },
    onCheckedChange = onToggle,
    colors = ListItemDefaults.expressiveSegmentedColors(),
    shapes = ListItemDefaults.segmentedShapes(0, 1)
)

/** A model: downloaded by tapping it, then chosen, with its download, progress and deletion. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ModelItem(
    model: LocalModel,
    state: ModelState,
    isSelected: Boolean,
    index: Int,
    count: Int,
    onSelect: () -> Unit,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
) {
    var confirmDelete by remember { mutableStateOf(false) }
    // While it downloads too: it translates as soon as it is ready.
    val canBeChosen = state == ModelState.Ready || state is ModelState.Downloading
    SegmentedListItem(
        onClick = if (canBeChosen) onSelect else onDownload,
        selected = isSelected,
        shapes = ListItemDefaults.segmentedShapes(index, count),
        colors = ListItemDefaults.expressiveSegmentedColors(),
        leadingContent = { RadioButton(selected = isSelected, onClick = null, enabled = canBeChosen) },
        supportingContent = { ModelDetails(model, state) },
        trailingContent = {
            when (state) {
                is ModelState.Downloading -> ModelAction(Icons.CloseW500Rounded, Res.string.common_cancel, onCancel)
                // The system keeps its own model.
                ModelState.Ready -> if (model.file != null) ModelAction(Icons.DeleteW500Rounded, Res.string.ai__delete) { confirmDelete = true }
                ModelState.Absent, is ModelState.Failed ->
                    ModelAction(Icons.DownloadW500Rounded, Res.string.ai__download, onDownload)
            }
        },
    ) { Text(model.title) }
    if (confirmDelete) {
        ConfirmDialog(
            icon = Icons.DeleteW500Rounded,
            title = Res.string.ai__delete,
            message = Res.string.ai__delete_message,
            confirmLabel = Res.string.ai__delete,
            destructive = true,
            onConfirm = onDelete,
            onDismiss = { confirmDelete = false },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ModelDetails(model: LocalModel, state: ModelState) = Column(verticalArrangement = Arrangement.spacedBy(Dimens.ItemGap)) {
    Text(
        stringResource(
            when (model) {
                LocalModel.GEMMA_4_E4B -> Res.string.ai__model_e4b
                LocalModel.GEMMA_4_12B -> Res.string.ai__model_12b
                LocalModel.GEMINI_NANO -> Res.string.ai__model_nano
                LocalModel.BROWSER -> Res.string.ai__model_browser
            }
        )
    )
    when (state) {
        is ModelState.Downloading -> {
            val percent = (state.fraction * PERCENT).roundToInt()
            Text(
                if (state.fraction < 1f) {
                    stringResource(Res.string.ai__downloading, percent)
                } else {
                    stringResource(Res.string.ai__verifying)
                }
            )
            LinearWavyProgressIndicator(progress = { state.fraction }, modifier = Modifier.fillMaxWidth())
        }

        is ModelState.Failed -> Text(
            stringResource(
                when (state.reason) {
                    ModelState.Reason.NETWORK -> Res.string.ai__error_network
                    ModelState.Reason.DISK_SPACE -> Res.string.ai__error_space
                    ModelState.Reason.CORRUPTED -> Res.string.ai__error_corrupted
                }
            ),
            color = MaterialTheme.colorScheme.error
        )

        ModelState.Absent, ModelState.Ready -> Unit
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ModelAction(icon: ImageVector, label: StringResource, onClick: () -> Unit) =
    IconButton(onClick = onClick, shapes = IconButtonDefaults.shapes()) {
        Icon(icon, contentDescription = stringResource(label))
    }

private const val PERCENT = 100
