package it.maicol07.gamerlogue.ui.components.layout

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.VerticalDragHandle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.gamelist__resize_panel
import org.jetbrains.compose.resources.stringResource

internal val SideSheetWidth = 400.dp
private val ExpandedWidth = 720.dp

/** Fits in the side padding of the panel's content, so it covers nothing. */
private val HandleWidth = 16.dp

/** The width of a panel at the end edge, which [SidePanelHandle] changes; [onSettle] gets each choice, to remember it. */
@Stable
class SidePanelWidth(initial: Dp, private val onSettle: (Dp) -> Unit) {
    private var chosen by mutableStateOf(initial)

    /** The chosen width, in a window that leaves [max] to the panel. */
    fun within(max: Dp): Dp = chosen.coerceIn(SideSheetWidth, max.coerceAtLeast(SideSheetWidth))

    internal fun growBy(delta: Dp, max: Dp) {
        chosen = within(max) + delta
    }

    internal fun toggle(max: Dp) {
        chosen = if (within(max) > SideSheetWidth) SideSheetWidth else ExpandedWidth
        settle(max)
    }

    internal fun settle(max: Dp) = onSettle(within(max))
}

/** Over the start edge of a panel as wide as [width]: dragged to resize it, clicked to switch between narrow and wide. */
@Composable
fun SidePanelHandle(width: SidePanelWidth, max: Dp, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val interactions = remember { MutableInteractionSource() }
    val label = stringResource(Res.string.gamelist__resize_panel)
    Box(
        modifier
            .fillMaxHeight()
            .width(HandleWidth)
            .pointerHoverIcon(PointerIcon.Hand)
            .draggable(
                state = rememberDraggableState { width.growBy(with(density) { it.toDp() }, max) },
                orientation = Orientation.Horizontal,
                interactionSource = interactions,
                // The panel is at the end: it grows towards the start.
                reverseDirection = LocalLayoutDirection.current == LayoutDirection.Ltr,
                onDragStopped = { width.settle(max) },
            ),
        contentAlignment = Alignment.Center,
    ) {
        // The whole strip takes the drag, so the handle doesn't need a wider target of its own.
        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides HandleWidth) {
            VerticalDragHandle(
                modifier = Modifier
                    .semantics { contentDescription = label }
                    .clickable(interactions, indication = null, role = Role.Button) { width.toggle(max) },
                interactionSource = interactions,
            )
        }
    }
}
