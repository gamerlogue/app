package it.maicol07.gamerlogue.ui.views.userlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.common_cancel
import gamerlogue.sharedui.generated.resources.lists__add_tier
import gamerlogue.sharedui.generated.resources.lists__delete
import gamerlogue.sharedui.generated.resources.lists__delete_confirm
import gamerlogue.sharedui.generated.resources.lists__description
import gamerlogue.sharedui.generated.resources.lists__edit
import gamerlogue.sharedui.generated.resources.lists__name
import gamerlogue.sharedui.generated.resources.lists__new
import gamerlogue.sharedui.generated.resources.lists__private
import gamerlogue.sharedui.generated.resources.lists__private_hint
import gamerlogue.sharedui.generated.resources.lists__ranked
import gamerlogue.sharedui.generated.resources.lists__ranked_hint
import gamerlogue.sharedui.generated.resources.lists__remove_tier
import gamerlogue.sharedui.generated.resources.lists__save
import gamerlogue.sharedui.generated.resources.lists__tier_label
import gamerlogue.sharedui.generated.resources.lists__tier_list
import gamerlogue.sharedui.generated.resources.lists__tier_list_hint
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.DeleteW500Rounded
import it.maicol07.gamerlogue.data.ListTier
import it.maicol07.gamerlogue.data.UserList
import it.maicol07.gamerlogue.data.UserListSchema
import it.maicol07.gamerlogue.data.UserSchema
import it.maicol07.gamerlogue.ui.components.layout.AppAlertDialog
import it.maicol07.gamerlogue.ui.theme.Dimens
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid

/** What the list dialog edits; [tiers] null for a plain list. */
data class UserListForm(
    val name: String,
    val description: String?,
    val private: Boolean,
    val ranked: Boolean,
    val tiers: List<ListTier>?,
) {
    fun applyTo(list: UserList) {
        list.name = name
        list.description = description
        list.visibility = if (private) UserSchema.VISIBILITY_PRIVATE else UserSchema.VISIBILITY_PUBLIC
        list.isRanked = ranked
        list.tiers = tiers?.map(ListTier::toAttribute)
    }
}

/**
 * Creates ([initial] null) or edits a list's name, description, visibility and ranking. [onDelete],
 * for an existing list, adds the delete action, confirmed before it runs.
 */
@Composable
fun UserListFormDialog(
    initial: UserListSchema?,
    onSave: (UserListForm) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    val name = rememberTextFieldState(initial?.name.orEmpty())
    val description = rememberTextFieldState(initial?.description.orEmpty())
    var private by remember { mutableStateOf(initial?.isPrivate == true) }
    var ranked by remember { mutableStateOf(initial?.isRanked == true) }
    var tiers by remember { mutableStateOf(initial?.tierList?.takeIf { it.isNotEmpty() }) }
    var deleteOpen by remember { mutableStateOf(false) }
    val validName = name.text.isNotBlank() && name.text.length <= UserListSchema.MAX_NAME_LENGTH
    val validTiers = tiers.orEmpty().all { it.label.isNotBlank() }
    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (initial == null) Res.string.lists__new else Res.string.lists__edit)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Dimens.ItemGap),
            ) {
                FormTextFields(name, description)
                HintedSwitch(Res.string.lists__private, Res.string.lists__private_hint, private) { private = it }
                HintedSwitch(Res.string.lists__ranked, Res.string.lists__ranked_hint, ranked) { ranked = it }
                HintedSwitch(Res.string.lists__tier_list, Res.string.lists__tier_list_hint, tiers != null) { on ->
                    tiers = if (on) ListTier.defaults() else null
                }
                tiers?.let { current -> TierFields(current) { tiers = it } }
            }
        },
        confirmButton = {
            TextButton(
                enabled = validName && validTiers,
                onClick = {
                    onSave(
                        UserListForm(
                            name = name.text.toString().trim(),
                            description = description.text.toString()
                                .trim()
                                .take(UserListSchema.MAX_DESCRIPTION_LENGTH)
                                .ifBlank { null },
                            private = private,
                            ranked = ranked,
                            tiers = tiers?.map { it.copy(label = it.label.trim()) },
                        )
                    )
                    onDismiss()
                },
                shapes = ButtonDefaults.shapes(),
            ) { Text(stringResource(Res.string.lists__save)) }
        },
        dismissButton = {
            Row {
                if (onDelete != null) DeleteButton { deleteOpen = true }
                TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(Res.string.common_cancel))
                }
            }
        },
    )
    if (deleteOpen && onDelete != null) {
        DeleteConfirmDialog(
            onConfirm = {
                onDismiss()
                onDelete()
            },
            onDismiss = { deleteOpen = false }
        )
    }
}

@Composable
private fun FormTextFields(name: TextFieldState, description: TextFieldState) {
    TextField(
        state = name,
        label = { Text(stringResource(Res.string.lists__name)) },
        lineLimits = TextFieldLineLimits.SingleLine,
        modifier = Modifier.fillMaxWidth()
    )
    TextField(
        state = description,
        label = { Text(stringResource(Res.string.lists__description)) },
        lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = 5),
        modifier = Modifier.fillMaxWidth()
    )
}

/**
 * The tiers' names, best first, each removable while more than one is left; the colors follow the
 * position, so they shift with a removal.
 */
@Composable
private fun TierFields(tiers: List<ListTier>, onChange: (List<ListTier>) -> Unit) {
    val recolored = { list: List<ListTier> -> list.mapIndexed { index, tier -> ListTier.at(index, tier.id, tier.label) } }
    tiers.forEachIndexed { index, tier ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextField(
                value = tier.label,
                onValueChange = { label ->
                    onChange(tiers.toMutableList().apply { set(index, tier.copy(label = label.take(ListTier.MAX_LABEL_LENGTH))) })
                },
                label = { Text(stringResource(Res.string.lists__tier_label, index + 1)) },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            IconButton(enabled = tiers.size > 1, onClick = { onChange(recolored(tiers - tier)) }) {
                Icon(Icons.DeleteW500Rounded, stringResource(Res.string.lists__remove_tier))
            }
        }
    }
    TextButton(
        enabled = tiers.size < ListTier.MAX_TIERS,
        onClick = { onChange(recolored(tiers + ListTier(Uuid.random().toString(), "", ""))) },
        shapes = ButtonDefaults.shapes(),
    ) { Text(stringResource(Res.string.lists__add_tier)) }
}

@Composable
private fun DeleteButton(onClick: () -> Unit) = TextButton(
    onClick = onClick,
    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
    shapes = ButtonDefaults.shapes(),
) { Text(stringResource(Res.string.lists__delete)) }

@Composable
private fun DeleteConfirmDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) = AppAlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(Res.string.lists__delete)) },
    text = { Text(stringResource(Res.string.lists__delete_confirm)) },
    confirmButton = { DeleteButton(onConfirm) },
    dismissButton = {
        TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) {
            Text(stringResource(Res.string.common_cancel))
        }
    },
)

/** A switch with the line telling what it does. */
@Composable
private fun HintedSwitch(label: StringResource, hint: StringResource, checked: Boolean, onChange: (Boolean) -> Unit) =
    Column {
        SwitchRow(stringResource(label), checked, onChange)
        Text(
            stringResource(hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

@Composable
internal fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) = Row(
    // The whole row toggles, so the label is a tap target and names the switch.
    modifier = Modifier.fillMaxWidth().toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
) {
    Text(label, modifier = Modifier.weight(1f))
    Switch(checked = checked, onCheckedChange = null)
}
