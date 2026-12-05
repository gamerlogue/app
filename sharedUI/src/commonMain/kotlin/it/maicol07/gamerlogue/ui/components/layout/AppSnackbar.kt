package it.maicol07.gamerlogue.ui.components.layout

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString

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

    /** Shows [message] formatted with [args]; a [StringResource] among them is resolved first. */
    fun show(message: StringResource, vararg args: Any) {
        // Cancelling showSnackbar dismisses its snackbar.
        current?.cancel()
        current = scope.launch {
            val resolved = args.map { if (it is StringResource) getString(it) else it }
            // getString takes only varargs; a message has one or two arguments.
            @Suppress("SpreadOperator")
            hostState.showSnackbar(getString(message, *resolved.toTypedArray()))
        }
    }
}
