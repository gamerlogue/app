package it.maicol07.gamerlogue.ui.views.settings.categories

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alorma.compose.settings.ui.expressive.SettingsCheckbox
import com.alorma.compose.settings.ui.expressive.SettingsMenuLink
import com.alorma.compose.settings.ui.expressive.SettingsSwitch
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.auth__cancel
import gamerlogue.sharedui.generated.resources.backup__account_note
import gamerlogue.sharedui.generated.resources.backup__account_overwrite
import gamerlogue.sharedui.generated.resources.backup__encrypt
import gamerlogue.sharedui.generated.resources.backup__encrypt_summary
import gamerlogue.sharedui.generated.resources.backup__export
import gamerlogue.sharedui.generated.resources.backup__export_done
import gamerlogue.sharedui.generated.resources.backup__group_export
import gamerlogue.sharedui.generated.resources.backup__group_import
import gamerlogue.sharedui.generated.resources.backup__import
import gamerlogue.sharedui.generated.resources.backup__import_confirm
import gamerlogue.sharedui.generated.resources.backup__import_created
import gamerlogue.sharedui.generated.resources.backup__import_done
import gamerlogue.sharedui.generated.resources.backup__import_encrypted
import gamerlogue.sharedui.generated.resources.backup__import_summary
import gamerlogue.sharedui.generated.resources.backup__import_title
import gamerlogue.sharedui.generated.resources.backup__invalid
import gamerlogue.sharedui.generated.resources.backup__now_done
import gamerlogue.sharedui.generated.resources.backup__password
import gamerlogue.sharedui.generated.resources.backup__password_confirm
import gamerlogue.sharedui.generated.resources.backup__password_mismatch
import gamerlogue.sharedui.generated.resources.backup__password_wrong
import gamerlogue.sharedui.generated.resources.backup__section_library
import gamerlogue.sharedui.generated.resources.backup__section_library_summary
import gamerlogue.sharedui.generated.resources.backup__section_lists
import gamerlogue.sharedui.generated.resources.backup__section_lists_summary
import gamerlogue.sharedui.generated.resources.backup__section_settings
import gamerlogue.sharedui.generated.resources.backup__section_settings_summary
import gamerlogue.sharedui.generated.resources.backup__section_sync_state
import gamerlogue.sharedui.generated.resources.backup__section_sync_state_summary
import gamerlogue.sharedui.generated.resources.backup__sessions_note
import gamerlogue.sharedui.generated.resources.settings__backup
import io.github.fopwoc.nav3ksp.annotation.Branch
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.DownloadW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.FormatListBulletedW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.Inventory2W500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.LockW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.PublishW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.SettingsBackupRestoreW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.SyncW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.TuneW500Rounded
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.dialogs.openFilePicker
import io.github.vinceglb.filekit.readBytes
import it.maicol07.gamerlogue.extensions.expressiveSegmentedColors
import it.maicol07.gamerlogue.extensions.expressiveSegmentedShapes
import it.maicol07.gamerlogue.services.backup.BackupSection
import it.maicol07.gamerlogue.services.backup.supportsBackupFolder
import it.maicol07.gamerlogue.ui.components.SectionIcon
import it.maicol07.gamerlogue.ui.components.layout.LocalAppSnackbar
import it.maicol07.gamerlogue.ui.components.layout.ScreenScaffold
import it.maicol07.gamerlogue.ui.components.layout.SegmentedListLayout
import it.maicol07.gamerlogue.ui.components.saveFile
import it.maicol07.gamerlogue.ui.navigation.DetailPaneMetadata
import it.maicol07.gamerlogue.ui.navigation.RootTree
import it.maicol07.gamerlogue.ui.theme.Dimens
import it.maicol07.gamerlogue.ui.views.auth.isAuthenticated
import it.maicol07.gamerlogue.ui.views.settings.components.SettingsGroupHeader
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Instant

private val BackupSection.title: StringResource
    get() = when (this) {
        BackupSection.SETTINGS -> Res.string.backup__section_settings
        BackupSection.SYNC_STATE -> Res.string.backup__section_sync_state
        BackupSection.LIBRARY -> Res.string.backup__section_library
        BackupSection.LISTS -> Res.string.backup__section_lists
    }

private val BackupSection.summary: StringResource
    get() = when (this) {
        BackupSection.SETTINGS -> Res.string.backup__section_settings_summary
        BackupSection.SYNC_STATE -> Res.string.backup__section_sync_state_summary
        BackupSection.LIBRARY -> Res.string.backup__section_library_summary
        BackupSection.LISTS -> Res.string.backup__section_lists_summary
    }

/** Export of the chosen sections, optionally encrypted, and restore from a backup file. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Branch(RootTree::class, metadata = DetailPaneMetadata::class)
@Composable
fun BackupView() {
    // Injected in the body: nav3ksp turns @Branch parameters into nav key properties.
    val viewModel = koinViewModel<BackupViewModel>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = LocalAppSnackbar.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    var encrypt by remember { mutableStateOf(false) }
    // Not saveable: a password must not land in the saved instance state.
    val password = remember { TextFieldState() }
    val confirmation = remember { TextFieldState() }
    val isAuthenticated = isAuthenticated()
    val folderName by viewModel.folderName.collectAsStateWithLifecycle()
    val lastRun by viewModel.lastRun.collectAsStateWithLifecycle(initialValue = null)
    // The account's sections need a signed-in user: there is nothing to read or write without one.
    val available = BackupSection.entries.filter { !it.isAccount || isAuthenticated }.toSet()
    val mismatch = encrypt && password.text != confirmation.text
    val canExport = !state.busy && state.exportSections.isNotEmpty() && (!encrypt || password.text.isNotEmpty()) &&
        !mismatch

    val exportEntries = buildList<@Composable (ListItemShapes) -> Unit> {
        available.forEach { section ->
            add { shapes ->
                SettingsCheckbox(
                    state = section in state.exportSections,
                    title = { Text(stringResource(section.title)) },
                    subtitle = { Text(stringResource(section.summary)) },
                    icon = { SectionIcon(section.icon, section.iconShape, colors.secondaryContainer, colors.onSecondaryContainer) },
                    onCheckedChange = { viewModel.toggleExportSection(section) },
                    shapes = shapes,
                    colors = ListItemDefaults.expressiveSegmentedColors(),
                )
            }
        }
        add { shapes ->
            SettingsSwitch(
                encrypt,
                title = { Text(stringResource(Res.string.backup__encrypt)) },
                subtitle = { Text(stringResource(Res.string.backup__encrypt_summary)) },
                icon = { SectionIcon(Icons.LockW500Rounded, MaterialShapes.Sunny, colors.tertiaryContainer, colors.onTertiaryContainer) },
                onCheckedChange = { encrypt = it },
                shapes = shapes,
                colors = ListItemDefaults.expressiveSegmentedColors(),
            )
        }
        add { shapes ->
            SettingsMenuLink(
                title = { Text(stringResource(Res.string.backup__export)) },
                enabled = canExport,
                onClick = {
                    scope.launch {
                        val exported = viewModel.export(password.text.toString().takeIf { encrypt }, ::saveFile)
                        if (exported) snackbar.show(Res.string.backup__export_done)
                    }
                },
                icon = { SectionIcon(Icons.DownloadW500Rounded, MaterialShapes.Gem, colors.primaryContainer, colors.onPrimaryContainer) },
                action = if (state.busy && state.pending == null) ({ LoadingIndicator() }) else null,
                shapes = shapes,
                colors = ListItemDefaults.expressiveSegmentedColors(),
            )
        }
    }

    ScreenScaffold(title = Res.string.settings__backup) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = Dimens.ScreenPadding)
        ) {
            SettingsGroupHeader(stringResource(Res.string.backup__group_export))
            SegmentedListLayout {
                exportEntries.forEachIndexed { index, entry ->
                    entry(ListItemDefaults.expressiveSegmentedShapes(index, exportEntries.size))
                }
            }
            if (encrypt) {
                Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedSecureTextField(
                        password,
                        Modifier.fillMaxWidth(),
                        label = { Text(stringResource(Res.string.backup__password)) },
                    )
                    OutlinedSecureTextField(
                        confirmation,
                        Modifier.fillMaxWidth(),
                        label = { Text(stringResource(Res.string.backup__password_confirm)) },
                        isError = mismatch && confirmation.text.isNotEmpty(),
                        supportingText = if (mismatch && confirmation.text.isNotEmpty()) {
                            { Text(stringResource(Res.string.backup__password_mismatch)) }
                        } else {
                            null
                        },
                    )
                }
            }

            if (supportsBackupFolder) {
                AutomaticBackupSettings(
                    folderName = folderName,
                    intervalHours = state.intervalHours,
                    lastRun = lastRun,
                    busy = state.busy,
                    onPickFolder = { scope.launch { viewModel.chooseFolder() } },
                    onForgetFolder = viewModel::forgetFolder,
                    onIntervalSelect = viewModel::setInterval,
                    onBackupNow = {
                        scope.launch { if (viewModel.backupNow()) snackbar.show(Res.string.backup__now_done) }
                    },
                )
            }

            SettingsGroupHeader(stringResource(Res.string.backup__group_import))
            SegmentedListLayout {
                SettingsMenuLink(
                    title = { Text(stringResource(Res.string.backup__import)) },
                    subtitle = { Text(stringResource(Res.string.backup__import_summary)) },
                    enabled = !state.busy,
                    onClick = {
                        scope.launch {
                            val file = FileKit.openFilePicker() ?: return@launch
                            if (!viewModel.pick(file.readBytes(), available)) snackbar.show(Res.string.backup__invalid)
                        }
                    },
                    icon = {
                        SectionIcon(
                            Icons.PublishW500Rounded,
                            MaterialShapes.Clover4Leaf,
                            colors.tertiaryContainer,
                            colors.onTertiaryContainer,
                        )
                    },
                    shapes = ListItemDefaults.expressiveSegmentedShapes(0, 1),
                    colors = ListItemDefaults.expressiveSegmentedColors(),
                )
            }
            Text(
                stringResource(Res.string.backup__sessions_note),
                Modifier.padding(top = 16.dp),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
            if (isAuthenticated) {
                Text(
                    stringResource(Res.string.backup__account_note),
                    Modifier.padding(top = 8.dp, bottom = 16.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }

    state.pending?.let { file ->
        RestoreDialog(
            createdAt = Instant.fromEpochMilliseconds(file.createdAtEpochMillis),
            sections = file.knownSections.intersect(available),
            chosen = state.importSections,
            encrypted = file.encryption != null,
            busy = state.busy,
            onToggle = viewModel::toggleImportSection,
            onConfirm = { importPassword ->
                when (viewModel.restore(importPassword)) {
                    RestoreResult.DONE -> {
                        snackbar.show(Res.string.backup__import_done)
                        true
                    }
                    RestoreResult.WRONG_PASSWORD -> false
                    RestoreResult.INVALID -> {
                        viewModel.cancelImport()
                        snackbar.show(Res.string.backup__invalid)
                        true
                    }
                    // The reporter already showed what went wrong; the dialog stays for another try.
                    RestoreResult.FAILED -> true
                }
            },
            onDismiss = viewModel::cancelImport,
        )
    }
}

private val BackupSection.icon
    get() = when (this) {
        BackupSection.SETTINGS -> Icons.TuneW500Rounded
        BackupSection.SYNC_STATE -> Icons.SyncW500Rounded
        BackupSection.LIBRARY -> Icons.Inventory2W500Rounded
        BackupSection.LISTS -> Icons.FormatListBulletedW500Rounded
    }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private val BackupSection.iconShape
    get() = when (this) {
        BackupSection.SETTINGS -> MaterialShapes.Cookie6Sided
        BackupSection.SYNC_STATE -> MaterialShapes.Pill
        BackupSection.LIBRARY -> MaterialShapes.Clover4Leaf
        BackupSection.LISTS -> MaterialShapes.Gem
    }

/**
 * The sections of the picked backup to restore and, for an encrypted one, its password. [onConfirm] answers false
 * when the password is wrong, which keeps the dialog open with the error.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
@Suppress("LongParameterList")
private fun RestoreDialog(
    createdAt: Instant,
    sections: Set<BackupSection>,
    chosen: Set<BackupSection>,
    encrypted: Boolean,
    busy: Boolean,
    onToggle: (BackupSection) -> Unit,
    onConfirm: suspend (password: String?) -> Boolean,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val password = remember { TextFieldState() }
    var wrongPassword by remember { mutableStateOf(false) }
    val date = createdAt.toLocalDateTime(TimeZone.currentSystemDefault()).date

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        icon = { Icon(Icons.SettingsBackupRestoreW500Rounded, null) },
        title = { Text(stringResource(Res.string.backup__import_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(Res.string.backup__import_created, date.toString()))
                if (chosen.any { it.isAccount }) {
                    Text(
                        stringResource(Res.string.backup__account_overwrite),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                sections.forEach { section ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = section in chosen, onCheckedChange = { onToggle(section) }, enabled = !busy)
                        Text(stringResource(section.title))
                    }
                }
                if (encrypted) {
                    Text(stringResource(Res.string.backup__import_encrypted))
                    OutlinedSecureTextField(
                        password,
                        Modifier.fillMaxWidth(),
                        label = { Text(stringResource(Res.string.backup__password)) },
                        isError = wrongPassword,
                        supportingText = if (wrongPassword) {
                            { Text(stringResource(Res.string.backup__password_wrong)) }
                        } else {
                            null
                        },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    scope.launch {
                        val done = onConfirm(password.text.toString().takeIf { encrypted })
                        wrongPassword = !done
                        if (!done) password.clearText()
                    }
                },
                enabled = !busy && chosen.isNotEmpty() && (!encrypted || password.text.isNotEmpty()),
                shapes = ButtonDefaults.shapes(),
            ) {
                if (busy) LoadingIndicator() else Text(stringResource(Res.string.backup__import_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy, shapes = ButtonDefaults.shapes()) {
                Text(stringResource(Res.string.auth__cancel))
            }
        },
    )
}
