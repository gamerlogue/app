/*
 * Source: https://github.com/alorma/Compose-Settings/blob/main/samples/shared/src/commonMain/kotlin/com/alorma/compose/settings/sample/shared/internal/SingleChoiceAlertDialog.kt
 */

package it.maicol07.gamerlogue.ui.views.settings.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.common_cancel
import gamerlogue.sharedui.generated.resources.common_clear
import gamerlogue.sharedui.generated.resources.common_select
import it.maicol07.gamerlogue.ui.components.layout.AppAlertDialog
import org.jetbrains.compose.resources.stringResource

/**
 * Picks one of [items], confirmed with Select. Closing the dialog, by Cancel or outside it, picks
 * nothing; [onClear], when given, adds a Clear button that unsets the choice.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun <T : Any> SingleChoiceAlertDialog(
    dialogTitle: String,
    selectedItem: T?,
    items: List<T>,
    onItemSelect: (T) -> Unit,
    onClear: (() -> Unit)?,
    onDismiss: () -> Unit,
    itemTitle: @Composable (T) -> String,
    itemIcon: (@Composable (T) -> Unit)? = null,
    itemDescription: (T) -> String = { "" },
) {
    var userSelectedItem by remember { mutableStateOf(selectedItem) }

    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = dialogTitle) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                itemsIndexed(items) { index, sampleItem ->
                    val isSelected = sampleItem == userSelectedItem
                    LabelRadioButton(
                        item = sampleItem,
                        itemIcon = itemIcon?.let { { it(sampleItem) } },
                        isSelected = isSelected,
                        index = index,
                        count = items.size,
                        onClick = { userSelectedItem = sampleItem },
                        itemTitle = itemTitle,
                        itemDescription = itemDescription,
                    )
                }
            }
        },
        confirmButton = {
            val picked = userSelectedItem
            if (picked == null) {
                TextButton(shapes = ButtonDefaults.shapes(), onClick = onDismiss) {
                    Text(text = stringResource(Res.string.common_cancel))
                }
            } else {
                TextButton(shapes = ButtonDefaults.shapes(), onClick = { onItemSelect(picked) }) {
                    Text(text = stringResource(Res.string.common_select))
                }
            }
        },
        dismissButton = when {
            userSelectedItem == null -> null
            onClear == null -> {
                {
                    TextButton(shapes = ButtonDefaults.shapes(), onClick = onDismiss) {
                        Text(text = stringResource(Res.string.common_cancel))
                    }
                }
            }
            else -> {
                {
                    TextButton(shapes = ButtonDefaults.shapes(), onClick = onClear) {
                        Text(text = stringResource(Res.string.common_clear))
                    }
                }
            }
        },
    )
}
