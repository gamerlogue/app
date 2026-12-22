package it.maicol07.gamerlogue.ui.views.settings.categories

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecureTextField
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
import androidx.compose.ui.semantics.Role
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
import gamerlogue.sharedui.generated.resources.backup__group_content
import gamerlogue.sharedui.generated.resources.backup__group_encryption
import gamerlogue.sharedui.generated.resources.backup__group_transfer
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
import gamerlogue.sharedui.generated.resources.backup__password_change
import gamerlogue.sharedui.generated.resources.backup__password_confirm
import gamerlogue.sharedui.generated.resources.backup__password_message
import gamerlogue.sharedui.generated.resources.backup__password_mismatch
import gamerlogue.sharedui.generated.resources.backup__password_session_only
import gamerlogue.sharedui.generated.resources.backup__password_title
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
import gamerlogue.sharedui.generated.resources.common_ok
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
import it.maicol07.gamerlogue.ui.components.layout.AppAlertDialog
import it.maicol07.gamerlogue.ui.components.layout.LocalAppSnackbar
import it.maicol07.gamerlogue.ui.components.layout.ScreenScaffold
import it.maicol07.gamerlogue.ui.components.layout.SegmentedListLayout
import it.maicol07.gamerlogue.ui.components.layout.readableWidth
import it.maicol07.gamerlogue.ui.components.saveFile
import it.maicol07.gamerlogue.ui.navigation.DetailPaneMetadata
import it.maicol07.gamerlogue.ui.navigation.RootTree
import it.maicol07.gamerlogue.ui.theme.Dimens
import it.maicol07.gamerlogue.ui.views.auth.isAuthenticated
import it.maicol07.gamerlogue.ui.views.settings.components.SettingsGroupHeader
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Instant

/**
 * Backup settings in four groups: what a backup holds, how it is encrypted, the automatic one, and moving a backup
 * by hand. Content and password are shared by the manual export and the automatic run, so they are chosen once.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Branch(RootTree::class, metadata = DetailPaneMetadata::class)
@Composable
fun BackupView() {
    // Injected in the body: nav3ksp turns @Branch parameters into nav key properties.
    val viewModel = koinViewModel<BackupViewModel>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val folderName by viewModel.folderName.collectAsStateWithLifecycle()
    val lastRun by viewModel.lastRun.collectAsStateWithLifecycle(initialValue = null)
    val snackbar = LocalAppSnackbar.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val isAuthenticated = isAuthenticated()
    // The account's sections need a signed-in user: there is nothing to read or write without one.
    val available = BackupSection.entries.filter { !it.isAccount || isAuthenticated }
    var passwordDialogOpen by remember { mutableStateOf(false) }

    ScreenScaffold(title = Res.string.settings__backup) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .readableWidth()
                .navigationBarsPadding()
                .padding(horizontal = Dimens.ScreenPadding)
                // The last group would otherwise sit against the navigation bar.
                .padding(bottom = Dimens.ScreenPadding)
        ) {
            SettingsGroupHeader(stringResource(Res.string.backup__group_content))
            SegmentedListLayout {
                available.forEachIndexed { index, section ->
                    SettingsCheckbox(
                        state = section in state.exportSections,
                        title = { Text(stringResource(section.title)) },
                        subtitle = { Text(stringResource(section.summary)) },
                        icon = {
                            SectionIcon(
                                section.icon,
                                section.iconShape,
                                colors.secondaryContainer,
                                colors.onSecondaryContainer,
                            )
                        },
                        onCheckedChange = { viewModel.toggleExportSection(section) },
                        shapes = ListItemDefaults.expressiveSegmentedShapes(index, available.size),
                        colors = ListItemDefaults.expressiveSegmentedColors(),
                    )
                }
            }
            Note(stringResource(Res.string.backup__sessions_note))
            if (isAuthenticated) Note(stringResource(Res.string.backup__account_note))

            SettingsGroupHeader(stringResource(Res.string.backup__group_encryption))
            EncryptionRows(
                encrypted = state.encrypted,
                busy = state.busy,
                onToggle = { on -> if (on) passwordDialogOpen = true else viewModel.clearPassword() },
                onChange = { passwordDialogOpen = true },
            )
            if (!state.passwordPersists) Note(stringResource(Res.string.backup__password_session_only))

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

            SettingsGroupHeader(stringResource(Res.string.backup__group_transfer))
            SegmentedListLayout {
                SettingsMenuLink(
                    title = { Text(stringResource(Res.string.backup__export)) },
                    enabled = !state.busy && state.exportSections.isNotEmpty(),
                    onClick = {
                        scope.launch { if (viewModel.export(::saveFile)) snackbar.show(Res.string.backup__export_done) }
                    },
                    icon = {
                        SectionIcon(
                            Icons.DownloadW500Rounded,
                            MaterialShapes.Gem,
                            colors.primaryContainer,
                            colors.onPrimaryContainer,
                        )
                    },
                    action = if (state.busy && state.pending == null) ({ LoadingIndicator() }) else null,
                    shapes = ListItemDefaults.expressiveSegmentedShapes(0, TRANSFER_ROWS),
                    colors = ListItemDefaults.expressiveSegmentedColors(),
                )
                SettingsMenuLink(
                    title = { Text(stringResource(Res.string.backup__import)) },
                    subtitle = { Text(stringResource(Res.string.backup__import_summary)) },
                    enabled = !state.busy,
                    onClick = {
                        scope.launch {
                            val file = FileKit.openFilePicker() ?: return@launch
                            if (!viewModel.pick(file.readBytes(), available.toSet())) {
                                snackbar.show(Res.string.backup__invalid)
                            }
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
                    shapes = ListItemDefaults.expressiveSegmentedShapes(1, TRANSFER_ROWS),
                    colors = ListItemDefaults.expressiveSegmentedColors(),
                )
            }
        }
    }

    if (passwordDialogOpen) {
        PasswordDialog(
            onConfirm = {
                viewModel.setPassword(it)
                passwordDialogOpen = false
            },
            onDismiss = { passwordDialogOpen = false },
        )
    }

    state.pending?.let { file ->
        RestoreDialog(
            createdAt = Instant.fromEpochMilliseconds(file.createdAtEpochMillis),
            sections = file.knownSections.intersect(available.toSet()),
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

/** The switch that turns encryption on by setting a password, and the way to change it once there is one. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun EncryptionRows(encrypted: Boolean, busy: Boolean, onToggle: (Boolean) -> Unit, onChange: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val rows = if (encrypted) 2 else 1
    SegmentedListLayout {
        SettingsSwitch(
            encrypted,
            title = { Text(stringResource(Res.string.backup__encrypt)) },
            subtitle = { Text(stringResource(Res.string.backup__encrypt_summary)) },
            enabled = !busy,
            icon = {
                SectionIcon(
                    Icons.LockW500Rounded,
                    MaterialShapes.Sunny,
                    colors.tertiaryContainer,
                    colors.onTertiaryContainer,
                )
            },
            onCheckedChange = onToggle,
            shapes = ListItemDefaults.expressiveSegmentedShapes(0, rows),
            colors = ListItemDefaults.expressiveSegmentedColors(),
        )
        if (encrypted) {
            SettingsMenuLink(
                title = { Text(stringResource(Res.string.backup__password_change)) },
                enabled = !busy,
                onClick = onChange,
                icon = {
                    SectionIcon(
                        Icons.SettingsBackupRestoreW500Rounded,
                        MaterialShapes.Pill,
                        colors.secondaryContainer,
                        colors.onSecondaryContainer,
                    )
                },
                shapes = ListItemDefaults.expressiveSegmentedShapes(1, rows),
                colors = ListItemDefaults.expressiveSegmentedColors(),
            )
        }
    }
}

/** Asks for the password every backup is encrypted with, twice so a typo cannot lock the user out. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun PasswordDialog(onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    // Not saveable: a password must not land in the saved instance state.
    val password = remember { TextFieldState() }
    val confirmation = remember { TextFieldState() }
    val mismatch = password.text != confirmation.text && confirmation.text.isNotEmpty()

    AppAlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.LockW500Rounded, null) },
        title = { Text(stringResource(Res.string.backup__password_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(Res.string.backup__password_message))
                SecureTextField(
                    password,
                    Modifier.fillMaxWidth(),
                    label = { Text(stringResource(Res.string.backup__password)) },
                )
                SecureTextField(
                    confirmation,
                    Modifier.fillMaxWidth(),
                    label = { Text(stringResource(Res.string.backup__password_confirm)) },
                    isError = mismatch,
                    supportingText = if (mismatch) {
                        { Text(stringResource(Res.string.backup__password_mismatch)) }
                    } else {
                        null
                    },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(password.text.toString()) },
                enabled = password.text.isNotEmpty() && password.text == confirmation.text,
                shapes = ButtonDefaults.shapes(),
            ) { Text(stringResource(Res.string.common_ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) {
                Text(stringResource(Res.string.auth__cancel))
            }
        },
    )
}

/**
 * The sections of the picked backup to restore and, for an encrypted one, its password. [onConfirm] answers false
 * when the password is wrong, which keeps the dialog open with the error.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
@Suppress("LongParameterList")
internal fun RestoreDialog(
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
    val date = createdAt.toLocalDateTime(TimeZoneContext.System.currentTimeZone()).date

    AppAlertDialog(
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
                    // The whole row toggles, so the label is a tap target and names the checkbox.
                    Row(
                        Modifier.fillMaxWidth().toggleable(
                            value = section in chosen,
                            enabled = !busy,
                            role = Role.Checkbox,
                            onValueChange = { onToggle(section) },
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = section in chosen, onCheckedChange = null, enabled = !busy)
                        Text(stringResource(section.title))
                    }
                }
                if (encrypted) {
                    Text(stringResource(Res.string.backup__import_encrypted))
                    SecureTextField(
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

/** A line of explanation under a group, in the muted style the settings use for them. */
@Composable
private fun Note(text: String) {
    Text(
        text,
        Modifier.padding(vertical = 8.dp),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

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

private const val TRANSFER_ROWS = 2
