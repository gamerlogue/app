package it.maicol07.gamerlogue.ui.views.bulk

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import at.released.igdbclient.model.Platform
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.bulk__add
import gamerlogue.sharedui.generated.resources.bulk__add_platforms
import gamerlogue.sharedui.generated.resources.bulk__add_platforms_hint
import gamerlogue.sharedui.generated.resources.bulk__backlog_message
import gamerlogue.sharedui.generated.resources.bulk__backlog_title
import gamerlogue.sharedui.generated.resources.bulk__continue
import gamerlogue.sharedui.generated.resources.bulk__lose_reviews_message
import gamerlogue.sharedui.generated.resources.bulk__lose_reviews_title
import gamerlogue.sharedui.generated.resources.bulk__no_platforms
import gamerlogue.sharedui.generated.resources.bulk__remove_reviewed_message
import gamerlogue.sharedui.generated.resources.common_cancel
import gamerlogue.sharedui.generated.resources.library__remove_reviewed_confirm
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.BookmarkW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.DeleteW500Rounded
import it.maicol07.gamerlogue.ui.components.ConfirmDialog
import it.maicol07.gamerlogue.ui.components.layout.AppAlertDialog
import it.maicol07.gamerlogue.ui.theme.Dimens
import it.maicol07.gamerlogue.ui.views.bulk.BulkEditViewModel.ConfirmationReason
import org.jetbrains.compose.resources.stringResource

/** Asks before an edit whose consequences, told by [reason], an undo doesn't fully cover. */
@Composable
internal fun BulkConfirmDialog(reason: ConfirmationReason, onConfirm: () -> Unit, onDismiss: () -> Unit) = when (reason) {
    ConfirmationReason.REMOVES_REVIEWS -> ConfirmDialog(
        icon = Icons.DeleteW500Rounded,
        title = Res.string.bulk__lose_reviews_title,
        message = Res.string.bulk__remove_reviewed_message,
        confirmLabel = Res.string.library__remove_reviewed_confirm,
        destructive = true,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
    ConfirmationReason.CLEARS_REVIEWS -> ConfirmDialog(
        icon = Icons.DeleteW500Rounded,
        title = Res.string.bulk__lose_reviews_title,
        message = Res.string.bulk__lose_reviews_message,
        confirmLabel = Res.string.bulk__continue,
        destructive = true,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
    ConfirmationReason.FILLS_WISHLISTS -> ConfirmDialog(
        icon = Icons.BookmarkW500Rounded,
        title = Res.string.bulk__backlog_title,
        message = Res.string.bulk__backlog_message,
        confirmLabel = Res.string.bulk__continue,
        destructive = false,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

/** Picks which of [platforms] to add to the selected games. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun PlatformsDialog(platforms: List<Platform>, onConfirm: (Set<Int>) -> Unit, onDismiss: () -> Unit) {
    var picked by remember { mutableStateOf(emptySet<Int>()) }
    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.bulk__add_platforms)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(if (platforms.isEmpty()) Res.string.bulk__no_platforms else Res.string.bulk__add_platforms_hint))
                for (platform in platforms) {
                    val id = platform.id.toInt()
                    val checked = id in picked
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .toggleable(checked, role = Role.Checkbox) { picked = if (it) picked + id else picked - id }
                            .heightIn(min = 48.dp),
                    ) {
                        Checkbox(checked = checked, onCheckedChange = null)
                        Text(
                            platform.name,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = Dimens.ItemGap),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(picked) }, enabled = picked.isNotEmpty(), shapes = ButtonDefaults.shapes()) {
                Text(stringResource(Res.string.bulk__add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) { Text(stringResource(Res.string.common_cancel)) }
        },
    )
}
