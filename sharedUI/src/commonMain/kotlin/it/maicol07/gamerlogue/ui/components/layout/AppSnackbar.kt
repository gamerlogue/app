package it.maicol07.gamerlogue.ui.components.layout

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString

/** A snackbar's button, as Undo: [onAction] runs in the shell's scope once tapped. */
class SnackbarAction(val label: StringResource, val onAction: suspend () -> Unit)

val LocalAppSnackbar = staticCompositionLocalOf<AppSnackbar> { error("LocalAppSnackbar not provided") }

/**
 * The app shell's snackbar, for the result of an action.
 *
 * Messages run in the shell's [scope], so one asked for by a screen that closes right after still
 * shows. A newer message replaces the one on screen rather than queueing behind it: a burst of
 * actions would otherwise keep answering an old one for seconds each.
 */
class AppSnackbar(val hostState: SnackbarHostState, private val scope: CoroutineScope) {
    private var current: Job? = null

    /** Tops, in root coordinates, of the floating bars on screen ([snackbarObstacle]). */
    internal val obstacleTops = mutableStateMapOf<Modifier.Node, Float>()

    /**
     * Shows [message] formatted with [args]; a [StringResource] among them is resolved first. With an
     * [action] the snackbar stays longer, to leave time to reach its button.
     */
    fun show(message: StringResource, vararg args: Any, action: SnackbarAction? = null) {
        // Cancelling showSnackbar dismisses its snackbar.
        current?.cancel()
        current = scope.launch {
            val resolved = args.map { if (it is StringResource) getString(it) else it }
            // getString takes only varargs; a message has one or two arguments.
            @Suppress("SpreadOperator")
            val result = hostState.showSnackbar(
                getString(message, *resolved.toTypedArray()),
                actionLabel = action?.let { getString(it.label) },
                duration = if (action != null) SnackbarDuration.Long else SnackbarDuration.Short,
            )
            // Its own job: the message the action leads to would otherwise cancel it halfway.
            if (result == SnackbarResult.ActionPerformed) action?.let { scope.launch { it.onAction() } }
        }
    }

    /**
     * The host: above the highest floating bar on screen, so neither covers the other, or else
     * above the system navigation bar.
     */
    @Composable
    fun Host() {
        var hostBottom by remember { mutableFloatStateOf(0f) }
        val density = LocalDensity.current
        val lift = obstacleTops.values.minOrNull()?.let { with(density) { (hostBottom - it).coerceAtLeast(0f).toDp() } }
        SnackbarHost(
            hostState,
            // Measured outside the padding: the scaffold anchors that bottom edge, so lifting doesn't move it.
            Modifier
                .onGloballyPositioned { hostBottom = it.boundsInRoot().bottom }
                .then(
                    if (lift != null) {
                        Modifier.padding(bottom = lift)
                    } else {
                        Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    }
                ),
        )
    }
}

/**
 * Marks a floating bar at the bottom of a screen (toolbar, FAB) to keep the [AppSnackbar] above it.
 * Put it last in the chain, after any offset, so the bar's final position counts.
 */
fun Modifier.snackbarObstacle(): Modifier = this then ObstacleElement

private class ObstacleNode : Modifier.Node(), GlobalPositionAwareModifierNode, CompositionLocalConsumerModifierNode {
    private lateinit var snackbar: AppSnackbar

    override fun onAttach() {
        snackbar = currentValueOf(LocalAppSnackbar)
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        val top = coordinates.boundsInRoot().top
        if (snackbar.obstacleTops[this] != top) snackbar.obstacleTops[this] = top
    }

    override fun onDetach() {
        snackbar.obstacleTops.remove(this)
    }
}

private data object ObstacleElement : ModifierNodeElement<ObstacleNode>() {
    override fun create() = ObstacleNode()

    override fun update(node: ObstacleNode) = Unit
}
