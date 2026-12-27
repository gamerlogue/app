package it.maicol07.gamerlogue.ui.views.settings.categories

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SecureTextField
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.touchlab.kermit.Logger
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.ai__cloud_continue
import gamerlogue.sharedui.generated.resources.ai__cloud_description
import gamerlogue.sharedui.generated.resources.ai__cloud_key
import gamerlogue.sharedui.generated.resources.ai__cloud_key_kept
import gamerlogue.sharedui.generated.resources.ai__cloud_key_session
import gamerlogue.sharedui.generated.resources.ai__cloud_model
import gamerlogue.sharedui.generated.resources.ai__cloud_no_models
import gamerlogue.sharedui.generated.resources.ai__cloud_remove_key
import gamerlogue.sharedui.generated.resources.ai__cloud_server
import gamerlogue.sharedui.generated.resources.ai__cloud_server_hint
import gamerlogue.sharedui.generated.resources.ai__cloud_server_invalid
import gamerlogue.sharedui.generated.resources.ai__cloud_set_up
import gamerlogue.sharedui.generated.resources.ai__cloud_title
import gamerlogue.sharedui.generated.resources.ai__cloud_warning
import gamerlogue.sharedui.generated.resources.common_cancel
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.TuneW500Rounded
import it.maicol07.gamerlogue.core.AppPreferences
import it.maicol07.gamerlogue.extensions.expressiveSegmentedColors
import it.maicol07.gamerlogue.services.ai.AiException
import it.maicol07.gamerlogue.services.ai.CloudAi
import it.maicol07.gamerlogue.services.ai.CloudProvider
import it.maicol07.gamerlogue.services.ai.isUsableServer
import it.maicol07.gamerlogue.ui.components.layout.AppAlertDialog
import it.maicol07.gamerlogue.ui.components.layout.SegmentedListLayout
import it.maicol07.gamerlogue.ui.components.message
import it.maicol07.gamerlogue.ui.theme.Dimens
import it.maicol07.gamerlogue.ui.views.settings.components.SettingsGroupHeader
import it.maicol07.gamerlogue.ui.views.settings.components.SingleChoiceAlertDialog
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/** The online services: chosen by tapping one, once its key and model are set. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun CloudAiSettings() {
    val preferences = koinInject<AppPreferences>()
    val cloud = koinInject<CloudAi>()
    val selected by preferences.aiEngine.collectAsStateWithLifecycle()
    val models by preferences.cloudModels.collectAsStateWithLifecycle()
    val ready by cloud.ready.collectAsStateWithLifecycle()
    var settingUp by remember { mutableStateOf<CloudProvider?>(null) }

    SettingsGroupHeader(stringResource(Res.string.ai__cloud_title))
    Text(
        stringResource(Res.string.ai__cloud_description),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = Dimens.ScreenPadding, vertical = Dimens.ItemGap)
    )
    SegmentedListLayout {
        CloudProvider.entries.forEachIndexed { index, provider ->
            val isReady = provider in ready
            SegmentedListItem(
                onClick = { if (isReady) preferences.setAiEngine(provider) else settingUp = provider },
                selected = selected == provider,
                shapes = ListItemDefaults.segmentedShapes(index, CloudProvider.entries.size),
                colors = ListItemDefaults.expressiveSegmentedColors(),
                leadingContent = { RadioButton(selected = selected == provider, onClick = null, enabled = isReady) },
                supportingContent = {
                    Text(models[provider]?.takeIf { isReady } ?: stringResource(Res.string.ai__cloud_set_up))
                },
                trailingContent = {
                    IconButton(onClick = { settingUp = provider }, shapes = IconButtonDefaults.shapes()) {
                        Icon(Icons.TuneW500Rounded, contentDescription = stringResource(Res.string.ai__cloud_set_up))
                    }
                },
            ) { Text(provider.title) }
        }
    }
    settingUp?.let { provider -> CloudProviderSetup(provider, cloud, preferences, onDismiss = { settingUp = null }) }
}

/** Asks for the key, checks it by listing the service's models, then for the model, which also chooses the service. */
@Composable
private fun CloudProviderSetup(provider: CloudProvider, cloud: CloudAi, preferences: AppPreferences, onDismiss: () -> Unit) {
    var models by remember { mutableStateOf<List<String>?>(null) }
    val listed = models
    if (listed == null) {
        CloudAccessDialog(provider, cloud, preferences, onModelsLoad = { models = it }, onDismiss = onDismiss)
    } else {
        SingleChoiceAlertDialog(
            dialogTitle = stringResource(Res.string.ai__cloud_model, provider.title),
            selectedItem = preferences.cloudModels.value[provider]?.takeIf { it in listed } ?: listed.find { it == SUGGESTED_MODELS[provider] },
            items = listed,
            onItemSelect = {
                preferences.setCloudModel(provider, it)
                preferences.setAiEngine(provider)
                onDismiss()
            },
            onClear = null,
            onDismiss = onDismiss,
            itemTitle = { it },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CloudAccessDialog(
    provider: CloudProvider,
    cloud: CloudAi,
    preferences: AppPreferences,
    onModelsLoad: (List<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    val withKey by cloud.withKey.collectAsStateWithLifecycle()
    // Not saveable: the key must not end up in the saved state.
    val key = remember { TextFieldState() }
    val server = rememberTextFieldState(preferences.openAiBaseUrl.value.orEmpty())
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<StringResource?>(null) }
    val takesServer = provider == CloudProvider.OPENAI
    val address = server.text.trim().toString()
    // A new server gets a new key.
    val hasKey = provider in withKey && (!takesServer || address == preferences.openAiBaseUrl.value.orEmpty())

    fun connect() {
        if (takesServer && address.isNotEmpty() && !isUsableServer(address)) {
            error = Res.string.ai__cloud_server_invalid
            return
        }
        checking = true
        error = null
        scope.launch {
            try {
                val models = cloud.connect(
                    provider = provider,
                    key = key.text.trim().toString().ifEmpty { null },
                    openAiServer = if (takesServer) address.ifEmpty { null } else null,
                )
                if (models.isEmpty()) error = Res.string.ai__cloud_no_models else onModelsLoad(models)
            } catch (e: AiException) {
                Logger.w(e) { "${provider.name} can't be set up" }
                error = e.reason.message
            } finally {
                checking = false
            }
        }
    }

    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(provider.title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Dimens.ItemGap)) {
                Text(stringResource(Res.string.ai__cloud_warning, provider.title))
                if (takesServer) {
                    TextField(
                        state = server,
                        label = { Text(stringResource(Res.string.ai__cloud_server)) },
                        supportingText = { Text(stringResource(Res.string.ai__cloud_server_hint)) },
                        lineLimits = TextFieldLineLimits.SingleLine,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                SecureTextField(
                    key,
                    Modifier.fillMaxWidth(),
                    label = { Text(stringResource(Res.string.ai__cloud_key)) },
                    supportingText = when {
                        hasKey -> {
                            { Text(stringResource(Res.string.ai__cloud_key_kept)) }
                        }
                        !cloud.persistsKeys -> {
                            { Text(stringResource(Res.string.ai__cloud_key_session)) }
                        }
                        else -> null
                    },
                )
                if (hasKey) {
                    TextButton(
                        onClick = {
                            if (preferences.aiEngine.value == provider) preferences.setAiEngine(null)
                            scope.launch {
                                cloud.removeKey(provider)
                                onDismiss()
                            }
                        },
                        shapes = ButtonDefaults.shapes(),
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) { Text(stringResource(Res.string.ai__cloud_remove_key)) }
                }
                if (checking) LinearWavyProgressIndicator(Modifier.fillMaxWidth())
                error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(
                onClick = ::connect,
                enabled = !checking && (hasKey || key.text.isNotBlank() || (takesServer && address.isNotEmpty())),
                shapes = ButtonDefaults.shapes(),
            ) { Text(stringResource(Res.string.ai__cloud_continue)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) { Text(stringResource(Res.string.common_cancel)) }
        },
    )
}

/** Preselected where the service's own names say too little; the user still confirms it. */
private val SUGGESTED_MODELS = mapOf(CloudProvider.CLAUDE to "claude-opus-5-6")
