package it.maicol07.gamerlogue.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.approachLayout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.common__more_options
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.CheckW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.MoreVertW500Rounded
import org.jetbrains.compose.resources.stringResource

@Composable
fun <T> ConnectedButtonGroup(
    options: List<T>,
    checked: (T) -> Boolean,
    onCheckedChange: (T, Boolean) -> Unit,
    toggleButtonText: @Composable (T) -> String,
    modifier: Modifier = Modifier,
    toggleButtonIcon: (T) -> ImageVector? = { null },
    toggleButtonEnabled: (T) -> Boolean = { true },
    showChecks: Boolean = false,
    toggleButtonModifier: (T) -> Modifier = { Modifier },
    multiple: Boolean = false,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    /** Arbitrary leading content (e.g. a remote logo); takes precedence over [toggleButtonIcon]. */
    toggleButtonLeading: (@Composable (T) -> Unit)? = null
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        for ((index, type) in options.withIndex()) {
            ToggleButton(
                checked = checked(type),
                onCheckedChange = { onCheckedChange(type, it) },
                enabled = toggleButtonEnabled(type),
                modifier = toggleButtonModifier(
                    type
                ).semantics { role = if (multiple) Role.Checkbox else Role.RadioButton },
                shapes = connectedShapes(index, options.lastIndex),
                colors = ToggleButtonDefaults.colors(
                    containerColor = containerColor
                )
            ) {
                AnimatedVisibility(showChecks && checked(type)) {
                    Row {
                        ButtonIcon(
                            Icons.CheckW500Rounded,
                            spacing = ToggleButtonDefaults.IconSpacing,
                            size = ToggleButtonDefaults.IconSize
                        )
                    }
                }

                if (toggleButtonLeading != null) {
                    toggleButtonLeading(type)
                    Spacer(Modifier.width(ToggleButtonDefaults.IconSpacing))
                } else {
                    toggleButtonIcon(type)?.let { icon ->
                        ButtonIcon(
                            icon,
                            spacing = ToggleButtonDefaults.IconSpacing,
                            size = ToggleButtonDefaults.IconSize
                        )
                    }
                }

                Text(toggleButtonText(type))
            }
        }
    }
}

/** Shapes for the button at [index] of a connected group; a lone button has no neighbours, so stays round. */
@Composable
private fun connectedShapes(index: Int, lastIndex: Int): ToggleButtonShapes = when {
    lastIndex == 0 -> ToggleButtonDefaults.shapesFor(ToggleButtonDefaults.MinHeight)
    index == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
    index == lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
}

/**
 * ButtonGroup measures its overflow indicator only in the pass that overflows. While a pane animates its
 * bounds, the approach pass gets narrower constraints than the lookahead one: it overflows alone and
 * places an indicator never measured in lookahead ("LookaheadDelegate has not been measured yet").
 * Capping the approach width at the lookahead one makes both passes pick the same items; minWidth stays
 * 0 (see [ConnectedActionButtonGroup]). The group may overhang its slot while the pane catches up.
 */
private fun Modifier.overflowLikeLookahead() = approachLayout(
    isMeasurementApproachInProgress = { false },
) { measurable, constraints ->
    val placeable = measurable.measure(Constraints(maxWidth = lookaheadSize.width, maxHeight = constraints.maxHeight))
    layout(constraints.constrainWidth(placeable.width), constraints.constrainHeight(placeable.height)) {
        placeable.place(0, 0)
    }
}

/**
 * One connected row of plain action buttons, for options that act (open a link) rather than select:
 * the ones that don't fit move to a menu behind a tonal overflow button, which then closes the row
 * as its trailing piece.
 *
 * Never give it a minimum width (e.g. `fillMaxWidth`): ButtonGroup keeps it while measuring the
 * overflow button and crashes with maxWidth < minWidth.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> ConnectedActionButtonGroup(
    options: List<T>,
    onClick: (T) -> Unit,
    buttonText: @Composable (T) -> String,
    buttonIcon: (T) -> ImageVector,
    trailingIcon: ImageVector,
    modifier: Modifier = Modifier,
) {
    val overflow = remember { OverflowMenuState() }
    ButtonGroup(
        overflowIndicator = {
            val label = stringResource(Res.string.common__more_options)
            TooltipBox({ PlainTooltip { Text(label) } }) {
                FilledTonalIconButton(
                    onClick = { overflow.isOpen = true },
                    modifier = with(overflow) { Modifier.overflowButton() },
                    shape = ButtonGroupDefaults.connectedTrailingButtonShapes().shape,
                ) { Icon(Icons.MoreVertW500Rounded, contentDescription = label) }
            }
            GroupedMenu(expanded = overflow.isOpen, onDismissRequest = { overflow.isOpen = false }) {
                val hidden = options.filterIndexed { index, _ -> overflow.isHidden(index) }
                hidden.forEachIndexed { index, option ->
                    DropdownMenuItem(
                        text = { Text(buttonText(option)) },
                        shape = MenuDefaults.itemShape(index, hidden.size).shape,
                        leadingIcon = { Icon(buttonIcon(option), contentDescription = null) },
                        trailingContent = { Icon(trailingIcon, contentDescription = null) },
                        onClick = {
                            overflow.isOpen = false
                            onClick(option)
                        },
                    )
                }
            }
        },
        modifier = modifier.overflowLikeLookahead(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        for ((index, option) in options.withIndex()) {
            customItem(
                buttonGroupContent = {
                    val shapes = connectedShapes(index, options.lastIndex)
                    Button(
                        onClick = { onClick(option) },
                        modifier = with(overflow) { Modifier.overflowItem(index) },
                        shapes = ButtonDefaults.shapes(shapes.shape, shapes.pressedShape),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        ButtonIcon(buttonIcon(option))
                        Text(buttonText(option))
                        ButtonIcon(trailingIcon, end = true)
                    }
                },
                menuContent = {},
            )
        }
    }
}

@Composable
fun <T> SingleSelectConnectedButtonGroup(
    options: List<T>,
    selected: T?,
    onSelectedChange: (T?) -> Unit,
    toggleButtonText: @Composable (T) -> String,
    modifier: Modifier = Modifier,
    toggleButtonIcon: (T) -> ImageVector? = { null },
    toggleButtonEnabled: (T) -> Boolean = { true },
    showChecks: Boolean = false,
    toggleButtonModifier: (T) -> Modifier = { Modifier },
    deselectable: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest
) {
    ConnectedButtonGroup(
        options = options,
        checked = { selected == it },
        onCheckedChange = { option, isChecked ->
            if (isChecked) {
                onSelectedChange(option)
            } else if (deselectable) {
                onSelectedChange(null)
            }
        },
        toggleButtonText = toggleButtonText,
        toggleButtonIcon = toggleButtonIcon,
        toggleButtonEnabled = toggleButtonEnabled,
        showChecks = showChecks,
        toggleButtonModifier = toggleButtonModifier,
        modifier = modifier,
        multiple = false,
        containerColor = containerColor
    )
}
