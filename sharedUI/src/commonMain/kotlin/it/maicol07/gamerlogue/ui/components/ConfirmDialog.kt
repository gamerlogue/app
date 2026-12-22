package it.maicol07.gamerlogue.ui.components

import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.common_cancel
import it.maicol07.gamerlogue.ui.components.layout.AppAlertDialog
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * A yes/no question before an action; [destructive] colors the confirm button as an error, for
 * deletions and other losses.
 */
@Composable
fun ConfirmDialog(
    icon: ImageVector,
    title: StringResource,
    message: StringResource,
    confirmLabel: StringResource,
    destructive: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) = AppAlertDialog(
    onDismissRequest = onDismiss,
    icon = { Icon(icon, contentDescription = null) },
    title = { Text(stringResource(title)) },
    text = { Text(stringResource(message)) },
    confirmButton = {
        TextButton(
            onClick = {
                onDismiss()
                onConfirm()
            },
            shapes = ButtonDefaults.shapes(),
            colors = if (destructive) {
                ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            } else {
                ButtonDefaults.textButtonColors()
            },
        ) { Text(stringResource(confirmLabel)) }
    },
    dismissButton = {
        TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) {
            Text(stringResource(Res.string.common_cancel))
        }
    },
)
