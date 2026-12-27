package it.maicol07.gamerlogue.ui.views.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.graphics.shapes.RoundedPolygon
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alorma.compose.settings.ui.expressive.SettingsMenuLink
import com.alorma.compose.settings.ui.expressive.SettingsSwitch
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.account__delete
import gamerlogue.sharedui.generated.resources.account__delete_confirm
import gamerlogue.sharedui.generated.resources.account__delete_message
import gamerlogue.sharedui.generated.resources.account__delete_summary
import gamerlogue.sharedui.generated.resources.account__export
import gamerlogue.sharedui.generated.resources.account__export_done
import gamerlogue.sharedui.generated.resources.account__export_summary
import gamerlogue.sharedui.generated.resources.auth__cancel
import gamerlogue.sharedui.generated.resources.auth__logout
import gamerlogue.sharedui.generated.resources.auth__logout_confirm_message
import gamerlogue.sharedui.generated.resources.nav__settings
import gamerlogue.sharedui.generated.resources.profile__blocked_users
import gamerlogue.sharedui.generated.resources.settings__ai
import gamerlogue.sharedui.generated.resources.settings__ai_summary
import gamerlogue.sharedui.generated.resources.settings__appearance
import gamerlogue.sharedui.generated.resources.settings__appearance_summary
import gamerlogue.sharedui.generated.resources.settings__autolaunch
import gamerlogue.sharedui.generated.resources.settings__autolaunch_blocked
import gamerlogue.sharedui.generated.resources.settings__autolaunch_summary
import gamerlogue.sharedui.generated.resources.settings__backup
import gamerlogue.sharedui.generated.resources.settings__backup_summary
import gamerlogue.sharedui.generated.resources.settings__group_about
import gamerlogue.sharedui.generated.resources.settings__group_account
import gamerlogue.sharedui.generated.resources.settings__group_advanced
import gamerlogue.sharedui.generated.resources.settings__group_app
import gamerlogue.sharedui.generated.resources.settings__group_library
import gamerlogue.sharedui.generated.resources.settings__group_updates
import gamerlogue.sharedui.generated.resources.settings__linked_services
import gamerlogue.sharedui.generated.resources.settings__linked_services_summary
import gamerlogue.sharedui.generated.resources.settings__notifications
import gamerlogue.sharedui.generated.resources.settings__notifications_summary
import gamerlogue.sharedui.generated.resources.settings__onboarding
import gamerlogue.sharedui.generated.resources.settings__onboarding_summary
import gamerlogue.sharedui.generated.resources.settings__reviews
import gamerlogue.sharedui.generated.resources.settings__reviews_summary
import gamerlogue.sharedui.generated.resources.settings__server
import gamerlogue.sharedui.generated.resources.settings__server_summary
import gamerlogue.sharedui.generated.resources.settings__sync
import gamerlogue.sharedui.generated.resources.settings__sync_summary
import gamerlogue.sharedui.generated.resources.settings__updates_summary
import gamerlogue.sharedui.generated.resources.sync__share_settings
import gamerlogue.sharedui.generated.resources.sync__share_settings_summary
import io.github.fopwoc.nav3ksp.annotation.Branch
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.BlockW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.DeleteW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.DevicesW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.DnsW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.DownloadW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.KeyboardArrowRightW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.LinkedServicesW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.LogoutW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.NotificationsW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.PaletteW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.RateReviewW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.RocketW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.SettingsBackupRestoreW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.SyncW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.SystemUpdateW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.TranslateW500Rounded
import it.maicol07.gamerlogue.core.AppPreferences
import it.maicol07.gamerlogue.core.autoLaunchControl
import it.maicol07.gamerlogue.extensions.expressiveSegmentedColors
import it.maicol07.gamerlogue.extensions.expressiveSegmentedShapes
import it.maicol07.gamerlogue.services.Reminders
import it.maicol07.gamerlogue.services.isServiceSyncSupported
import it.maicol07.gamerlogue.ui.components.SectionIcon
import it.maicol07.gamerlogue.ui.components.layout.AppAlertDialog
import it.maicol07.gamerlogue.ui.components.layout.LocalAppSnackbar
import it.maicol07.gamerlogue.ui.components.layout.ScreenScaffold
import it.maicol07.gamerlogue.ui.components.layout.SegmentedListLayout
import it.maicol07.gamerlogue.ui.components.layout.readableWidth
import it.maicol07.gamerlogue.ui.components.saveFile
import it.maicol07.gamerlogue.ui.navigation.ListPaneMetadata
import it.maicol07.gamerlogue.ui.navigation.LocalNavigationState
import it.maicol07.gamerlogue.ui.navigation.RootTree
import it.maicol07.gamerlogue.ui.navigation.rootTree.RootNavTree
import it.maicol07.gamerlogue.ui.theme.Dimens
import it.maicol07.gamerlogue.ui.views.auth.isAuthenticated
import it.maicol07.gamerlogue.ui.views.onboarding.onboardingSupported
import it.maicol07.gamerlogue.ui.views.settings.components.SettingsGroupHeader
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

private data class SettingsGroup(val title: StringResource, val entries: List<SettingsEntry>)

private data class SettingsEntry(
    val title: StringResource,
    val summary: StringResource?,
    val icon: ImageVector,
    val iconShape: RoundedPolygon,
    val iconContainerColor: Color,
    val iconColor: Color,
    val onClick: () -> Unit,
    /** Destructive entries are tinted with the error color and, being actions, have no chevron. */
    val destructive: Boolean = false,
    /** Non-null for an entry that is a switch, which [onClick] toggles. */
    val checked: Boolean? = null,
    val switchEnabled: Boolean = true,
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Branch(RootTree::class, metadata = ListPaneMetadata::class)
@Composable
fun SettingsView(
    viewModel: SettingsViewModel = koinInject()
) {
    val backStack = LocalNavigationState.current.backStack
    val colors = MaterialTheme.colorScheme
    var logoutDialogOpen by remember { mutableStateOf(false) }
    var deleteDialogOpen by remember { mutableStateOf(false) }
    val isAuthenticated = isAuthenticated()
    val snackbar = LocalAppSnackbar.current
    val scope = rememberCoroutineScope()
    // Only where the app notifies (not the browser): the screen is about notifications.
    val notificationsSupported = koinInject<Reminders>().isSupported
    val preferences = koinInject<AppPreferences>()
    val groups = listOfNotNull(
        SettingsGroup(
            Res.string.settings__group_account,
            accountEntries(
                onOpenBlockedUsers = { backStack.add(RootNavTree.BlockedUsers) },
                onLogout = { logoutDialogOpen = true },
                onExport = {
                    scope.launch { if (viewModel.exportAccount(::saveFile)) snackbar.show(Res.string.account__export_done) }
                },
                onDelete = { deleteDialogOpen = true },
            )
        ).takeIf { isAuthenticated },
        SettingsGroup(
            Res.string.settings__group_library,
            listOfNotNull(
                SettingsEntry(
                    Res.string.settings__linked_services,
                    Res.string.settings__linked_services_summary,
                    Icons.LinkedServicesW500Rounded,
                    MaterialShapes.Clover4Leaf,
                    colors.tertiaryContainer,
                    colors.onTertiaryContainer,
                    { backStack.add(RootNavTree.LinkedServices) },
                ),
                SettingsEntry(
                    Res.string.settings__sync,
                    Res.string.settings__sync_summary,
                    Icons.SyncW500Rounded,
                    MaterialShapes.Cookie6Sided,
                    colors.primaryContainer,
                    colors.onPrimaryContainer,
                    { backStack.add(RootNavTree.SyncSettings) },
                ).takeIf { isServiceSyncSupported },
                SettingsEntry(
                    Res.string.settings__reviews,
                    Res.string.settings__reviews_summary,
                    Icons.RateReviewW500Rounded,
                    MaterialShapes.Cookie4Sided,
                    colors.secondaryContainer,
                    colors.onSecondaryContainer,
                    { backStack.add(RootNavTree.ReviewSettings) },
                ),
            )
        ),
        SettingsGroup(
            Res.string.settings__group_app,
            listOfNotNull(
                SettingsEntry(
                    Res.string.settings__appearance,
                    Res.string.settings__appearance_summary,
                    Icons.PaletteW500Rounded,
                    MaterialShapes.Cookie6Sided,
                    colors.primaryContainer,
                    colors.onPrimaryContainer,
                    { backStack.add(RootNavTree.Appearance) },
                ),
                SettingsEntry(
                    Res.string.settings__notifications,
                    Res.string.settings__notifications_summary,
                    Icons.NotificationsW500Rounded,
                    MaterialShapes.Sunny,
                    colors.secondaryContainer,
                    colors.onSecondaryContainer,
                    { backStack.add(RootNavTree.NotificationSettings) },
                ).takeIf { notificationsSupported },
                SettingsEntry(
                    Res.string.settings__ai,
                    Res.string.settings__ai_summary,
                    Icons.TranslateW500Rounded,
                    MaterialShapes.Pill,
                    colors.tertiaryContainer,
                    colors.onTertiaryContainer,
                    { backStack.add(RootNavTree.AiSettings) },
                ),
                autoLaunchEntry(),
            )
        ),
        SettingsGroup(
            Res.string.settings__group_advanced,
            listOf(
                SettingsEntry(
                    Res.string.settings__backup,
                    Res.string.settings__backup_summary,
                    Icons.SettingsBackupRestoreW500Rounded,
                    MaterialShapes.Pill,
                    colors.secondaryContainer,
                    colors.onSecondaryContainer,
                    { backStack.add(RootNavTree.Backup) },
                ),
                SettingsEntry(
                    Res.string.settings__server,
                    Res.string.settings__server_summary,
                    Icons.DnsW500Rounded,
                    MaterialShapes.Gem,
                    colors.tertiaryContainer,
                    colors.onTertiaryContainer,
                    { backStack.add(RootNavTree.ServerSettings) },
                ),
            )
        ),
        SettingsGroup(
            Res.string.settings__group_about,
            listOfNotNull(
                SettingsEntry(
                    Res.string.settings__group_updates,
                    Res.string.settings__updates_summary,
                    Icons.SystemUpdateW500Rounded,
                    MaterialShapes.Gem,
                    colors.primaryContainer,
                    colors.onPrimaryContainer,
                    { backStack.add(RootNavTree.UpdateSettings) },
                ),
                SettingsEntry(
                    Res.string.settings__onboarding,
                    Res.string.settings__onboarding_summary,
                    Icons.RocketW500Rounded,
                    MaterialShapes.Flower,
                    colors.tertiaryContainer,
                    colors.onTertiaryContainer,
                    { preferences.setOnboardingDone(false) },
                ).takeIf { onboardingSupported },
            )
        ),
    )

    ScreenScaffold(title = Res.string.nav__settings) {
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
            groups.forEach { group ->
                SettingsGroupHeader(stringResource(group.title))
                SegmentedListLayout {
                    group.entries.forEachIndexed { index, entry -> SettingsEntryItem(entry, index, group.entries.size) }
                }
            }
        }
    }

    if (deleteDialogOpen) {
        DeleteAccountDialog(onConfirm = viewModel::deleteAccount, onDismiss = { deleteDialogOpen = false })
    }

    if (logoutDialogOpen) {
        AppAlertDialog(
            onDismissRequest = { logoutDialogOpen = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        logoutDialogOpen = false
                        viewModel.logout()
                    },
                    shapes = ButtonDefaults.shapes(),
                ) { Text(stringResource(Res.string.auth__logout)) }
            },
            dismissButton = {
                TextButton(onClick = { logoutDialogOpen = false }, shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(Res.string.auth__cancel))
                }
            },
            icon = { Icon(Icons.LogoutW500Rounded, null) },
            title = { Text(stringResource(Res.string.auth__logout)) },
            text = { Text(stringResource(Res.string.auth__logout_confirm_message)) },
        )
    }
}

/** Settings sharing, blocked users, data export, sign-out and account deletion for the signed-in user. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun accountEntries(
    onOpenBlockedUsers: () -> Unit,
    onLogout: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
): List<SettingsEntry> {
    val colors = MaterialTheme.colorScheme
    val preferences = koinInject<AppPreferences>()
    val shareSettings by preferences.shareSettings.collectAsStateWithLifecycle()
    val share = SettingsEntry(
        title = Res.string.sync__share_settings,
        summary = Res.string.sync__share_settings_summary,
        icon = Icons.DevicesW500Rounded,
        iconShape = MaterialShapes.Sunny,
        iconContainerColor = colors.primaryContainer,
        iconColor = colors.onPrimaryContainer,
        onClick = { preferences.setShareSettings(!shareSettings) },
        checked = shareSettings,
    )
    val blockedUsers = SettingsEntry(
        title = Res.string.profile__blocked_users,
        summary = null,
        icon = Icons.BlockW500Rounded,
        iconShape = MaterialShapes.Cookie6Sided,
        iconContainerColor = colors.tertiaryContainer,
        iconColor = colors.onTertiaryContainer,
        onClick = onOpenBlockedUsers,
    )
    val logout = SettingsEntry(
        title = Res.string.auth__logout,
        summary = null,
        icon = Icons.LogoutW500Rounded,
        iconShape = MaterialShapes.Cookie4Sided,
        iconContainerColor = colors.errorContainer,
        iconColor = colors.onErrorContainer,
        onClick = onLogout,
        destructive = true,
    )
    val export = SettingsEntry(
        title = Res.string.account__export,
        summary = Res.string.account__export_summary,
        icon = Icons.DownloadW500Rounded,
        iconShape = MaterialShapes.Pill,
        iconContainerColor = colors.secondaryContainer,
        iconColor = colors.onSecondaryContainer,
        onClick = onExport,
    )
    val delete = SettingsEntry(
        title = Res.string.account__delete,
        summary = Res.string.account__delete_summary,
        icon = Icons.DeleteW500Rounded,
        iconShape = MaterialShapes.Cookie4Sided,
        iconContainerColor = colors.errorContainer,
        iconColor = colors.onErrorContainer,
        onClick = onDelete,
        destructive = true,
    )
    // Not on the web, which has no shared settings.
    return listOfNotNull(share.takeIf { isServiceSyncSupported }, blockedUsers, export, logout, delete)
}

/** Asks before deleting the account for good. */
@Composable
private fun DeleteAccountDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) = AppAlertDialog(
    onDismissRequest = onDismiss,
    confirmButton = {
        TextButton(
            onClick = {
                onDismiss()
                onConfirm()
            },
            shapes = ButtonDefaults.shapes(),
        ) { Text(stringResource(Res.string.account__delete_confirm), color = MaterialTheme.colorScheme.error) }
    },
    dismissButton = {
        TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) {
            Text(stringResource(Res.string.auth__cancel))
        }
    },
    icon = { Icon(Icons.DeleteW500Rounded, null) },
    title = { Text(stringResource(Res.string.account__delete)) },
    text = { Text(stringResource(Res.string.account__delete_message)) },
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsEntryItem(entry: SettingsEntry, index: Int, count: Int) {
    val contentColor = if (entry.destructive) MaterialTheme.colorScheme.error else Color.Unspecified
    val shapes = ListItemDefaults.expressiveSegmentedShapes(index, count)
    val colors = ListItemDefaults.expressiveSegmentedColors(contentColor = contentColor)
    if (entry.checked != null && entry.switchEnabled) {
        SettingsSwitch(
            state = entry.checked,
            title = { Text(stringResource(entry.title)) },
            subtitle = entry.summary?.let { { Text(stringResource(it)) } },
            icon = { SectionIcon(entry.icon, entry.iconShape, entry.iconContainerColor, entry.iconColor) },
            onCheckedChange = { entry.onClick() },
            shapes = shapes,
            colors = colors,
        )
    } else {
        SettingsMenuLink(
            title = { Text(stringResource(entry.title)) },
            subtitle = entry.summary?.let { { Text(stringResource(it)) } },
            onClick = entry.onClick,
            icon = { SectionIcon(entry.icon, entry.iconShape, entry.iconContainerColor, entry.iconColor) },
            action = when {
                entry.checked != null -> {
                    // Disabled switch on a row that opens system settings instead of toggling.
                    { Switch(entry.checked, onCheckedChange = null, enabled = false) }
                }

                entry.destructive -> null

                else -> {
                    { Icon(Icons.KeyboardArrowRightW500Rounded, null) }
                }
            },
            shapes = shapes,
            colors = colors,
        )
    }
}

/** Starting at login, where the platform has it; when the system blocks it, the row opens the system's settings. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun autoLaunchEntry(): SettingsEntry? {
    val autoLaunch = remember { autoLaunchControl() } ?: return null
    var enabled by remember { mutableStateOf(autoLaunch.isEnabled) }
    val blocked = autoLaunch.isBlockedBySystem
    return SettingsEntry(
        title = Res.string.settings__autolaunch,
        summary = if (blocked) Res.string.settings__autolaunch_blocked else Res.string.settings__autolaunch_summary,
        icon = Icons.RocketW500Rounded,
        iconShape = MaterialShapes.Cookie4Sided,
        iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
        iconColor = MaterialTheme.colorScheme.onPrimaryContainer,
        onClick = {
            if (blocked) {
                autoLaunch.openSystemSettings()
            } else if (autoLaunch.setEnabled(!enabled)) {
                enabled = autoLaunch.isEnabled
            }
        },
        checked = enabled,
        switchEnabled = !blocked,
    )
}
