package it.maicol07.gamerlogue.ui.views.profile

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.common__more_options
import gamerlogue.sharedui.generated.resources.common_cancel
import gamerlogue.sharedui.generated.resources.nav__settings
import gamerlogue.sharedui.generated.resources.profile__block
import gamerlogue.sharedui.generated.resources.profile__block_confirm_message
import gamerlogue.sharedui.generated.resources.profile__block_confirm_title
import gamerlogue.sharedui.generated.resources.profile__blocked_users
import gamerlogue.sharedui.generated.resources.profile__edit
import gamerlogue.sharedui.generated.resources.profile__report
import gamerlogue.sharedui.generated.resources.profile__share
import gamerlogue.sharedui.generated.resources.profile__unblock
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.EditW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.MoreVertW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.SettingsW500Rounded
import it.maicol07.gamerlogue.ui.components.GroupedMenu
import it.maicol07.gamerlogue.ui.components.layout.AppAlertDialog
import it.maicol07.gamerlogue.ui.components.layout.NotificationsAction
import it.maicol07.gamerlogue.ui.components.layout.appNavigationSuiteType
import it.maicol07.gamerlogue.ui.navigation.LocalNavigationState
import it.maicol07.gamerlogue.ui.navigation.rootTree.RootNavTree
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Hidden beside the rail, which keeps Settings at its bottom. */
@Composable
internal fun SettingsAction(onClick: () -> Unit) {
    if (appNavigationSuiteType() == NavigationSuiteType.NavigationRail) return
    IconButton(onClick = onClick, shapes = IconButtonDefaults.shapes()) {
        Icon(Icons.SettingsW500Rounded, contentDescription = stringResource(Res.string.nav__settings))
    }
}

/**
 * The own profile's bar: notifications, edit, settings and a menu with the blocked users and, where the platform can
 * share, [onShare].
 */
@Composable
internal fun SelfActions(onEdit: () -> Unit, onShare: (() -> Unit)?) {
    val navigationState = LocalNavigationState.current
    NotificationsAction(navigationState)
    IconButton(onClick = onEdit, shapes = IconButtonDefaults.shapes()) {
        Icon(Icons.EditW500Rounded, contentDescription = stringResource(Res.string.profile__edit))
    }
    SettingsAction { navigationState.backStack.add(RootNavTree.Settings) }
    OverflowMenu(
        listOfNotNull(
            onShare?.let { Res.string.profile__share to it },
            Res.string.profile__blocked_users to { navigationState.backStack.add(RootNavTree.BlockedUsers) },
        )
    )
}

/** Another user's menu: share where the platform can, block (after a confirmation) or unblock, and report. */
@Composable
internal fun OtherUserMenu(
    onShare: (() -> Unit)?,
    blocked: Boolean,
    blockedByMe: Boolean,
    onBlock: () -> Unit,
    onUnblock: () -> Unit,
    onReport: () -> Unit,
) {
    var confirmBlock by remember { mutableStateOf(false) }
    val blockEntry = when {
        !blocked -> Res.string.profile__block to { confirmBlock = true }
        blockedByMe -> Res.string.profile__unblock to onUnblock
        else -> null
    }
    OverflowMenu(
        listOfNotNull(onShare?.let { Res.string.profile__share to it }, blockEntry, Res.string.profile__report to onReport)
    )
    if (confirmBlock) BlockConfirmDialog(onConfirm = onBlock, onDismiss = { confirmBlock = false })
}

/** A "more" button opening [entries]; each entry closes the menu before running. */
@Composable
private fun OverflowMenu(entries: List<Pair<StringResource, () -> Unit>>) {
    var menuOpen by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { menuOpen = true }, shapes = IconButtonDefaults.shapes()) {
            Icon(Icons.MoreVertW500Rounded, contentDescription = stringResource(Res.string.common__more_options))
        }
        GroupedMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            entries.forEachIndexed { index, (label, action) ->
                DropdownMenuItem(
                    text = { Text(stringResource(label)) },
                    shape = MenuDefaults.itemShape(index, entries.size).shape,
                    onClick = {
                        menuOpen = false
                        action()
                    }
                )
            }
        }
    }
}

@Composable
private fun BlockConfirmDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) = AppAlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(Res.string.profile__block_confirm_title)) },
    text = { Text(stringResource(Res.string.profile__block_confirm_message)) },
    confirmButton = {
        TextButton(
            onClick = {
                onDismiss()
                onConfirm()
            },
            shapes = ButtonDefaults.shapes(),
        ) { Text(stringResource(Res.string.profile__block)) }
    },
    dismissButton = {
        TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) {
            Text(stringResource(Res.string.common_cancel))
        }
    },
)
