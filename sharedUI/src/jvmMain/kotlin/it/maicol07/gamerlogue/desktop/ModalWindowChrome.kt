package it.maicol07.gamerlogue.desktop

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import dev.nucleusframework.application.NucleusDecoratedWindowScope
import dev.nucleusframework.core.runtime.Platform
import dev.nucleusframework.window.LocalIsDarkTheme
import dev.nucleusframework.window.WindowControlType
import dev.nucleusframework.window.WindowControls
import dev.nucleusframework.window.WindowControlsRenderer
import dev.nucleusframework.window.utils.linux.rememberLinuxButtonLayout
import dev.nucleusframework.window.windowDragArea
import it.maicol07.gamerlogue.ui.components.layout.WindowTitleBarState

private object WindowOrigin : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset = IntOffset.Zero
}

/**
 * Keeps the window movable and its buttons working while a modal is open: a dialog's layer takes every click of the
 * window, title bar included. The app's own title bar controls stay below it, dimmed and blocked like the content.
 */
@Composable
internal fun NucleusDecoratedWindowScope.ModalWindowChrome(titleBar: WindowTitleBarState, onClose: () -> Unit) {
    ModalTitleBarLayer(titleBar) {
        // Light glyphs, whatever the theme: they sit on the scrim.
        CompositionLocalProvider(LocalIsDarkTheme provides true) {
            when (Platform.Current) {
                Platform.Windows -> WindowsControls(onClose, Modifier.align(Alignment.CenterEnd))
                Platform.Linux -> WindowControls(
                    Modifier.align(
                        if (rememberLinuxButtonLayout().controlsOnRight) Alignment.CenterEnd else Alignment.CenterStart,
                    ),
                )
                // The macOS buttons are native, out of the dialog's reach.
                else -> Unit
            }
        }
    }
}

/** A strip as tall as the title bar, above every open modal; it never takes the keyboard focus from them. */
@Composable
internal fun ModalTitleBarLayer(titleBar: WindowTitleBarState, content: @Composable BoxScope.() -> Unit) {
    if (titleBar.openModals == 0 || titleBar.contentTop <= 0.dp) return
    // Layers stack in creation order, so each modal that opens needs a new one above it.
    key(titleBar.modalGeneration) {
        Popup(popupPositionProvider = WindowOrigin, properties = PopupProperties(focusable = false)) {
            Box(Modifier.fillMaxWidth().height(titleBar.contentTop).windowDragArea(), content = content)
        }
    }
}

/**
 * Not Nucleus' `WindowControls`: leaving the composition, it would clear the native hit zones the title bar's own
 * buttons published at the same place, and with them the Snap Layouts flyout.
 */
@Composable
private fun NucleusDecoratedWindowScope.WindowsControls(onClose: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxHeight()) {
        val renderer = WindowControlsRenderer.Platform
        renderer.Control(WindowControlType.Minimize, state) { nucleusWindow.setMinimized(true) }
        if (state.isMaximized) {
            renderer.Control(WindowControlType.Restore, state) { nucleusWindow.setMaximized(false) }
        } else {
            renderer.Control(WindowControlType.Maximize, state) { nucleusWindow.setMaximized(true) }
        }
        renderer.Control(WindowControlType.Close, state, onClose)
    }
}
