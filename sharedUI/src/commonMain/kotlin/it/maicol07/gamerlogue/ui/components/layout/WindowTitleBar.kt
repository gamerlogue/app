package it.maicol07.gamerlogue.ui.components.layout

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.common_clear
import gamerlogue.sharedui.generated.resources.desktop__search_placeholder
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.CloseW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.SearchW500Rounded
import kotlinx.coroutines.flow.drop
import org.jetbrains.compose.resources.stringResource

/** Leaves a margin above and below in the desktop title bar. */
private val SearchFieldHeight = 36.dp

/**
 * Non-null when the desktop host renders a fused Material 3 window title bar with an editable
 * search field, global sync status, and error actions. Screens check this to bind their search
 * state to the title bar and omit duplicating in-app search bars or global top-bar actions.
 */
val LocalWindowTitleBar = staticCompositionLocalOf<WindowTitleBarState?> { null }

internal class WindowSearchHandler(
    val onQueryChange: (String) -> Unit,
    val onSearch: (String) -> Unit,
)

@Stable
class WindowTitleBarState {
    val textFieldState = TextFieldState()

    /** Distance from the top of the window to the app content, for window-wide layers that must stay below the bar. */
    var contentTop by mutableStateOf(0.dp)

    /** Modals open over the window, counted by [ModalOpenEffect]. */
    var openModals by mutableIntStateOf(0)
        private set

    /** Changes each time a modal opens. */
    var modalGeneration by mutableIntStateOf(0)
        private set
    var placeholder by mutableStateOf<String?>(null)
    var trailingActions by mutableStateOf<(@Composable RowScope.() -> Unit)?>(null)
    internal var activeHandler by mutableStateOf<WindowSearchHandler?>(null)
    internal var lastEmitted by mutableStateOf("")

    val query: String get() = textFieldState.text.toString()

    internal fun onModalOpen() {
        openModals++
        modalGeneration++
    }

    internal fun onModalClose() {
        openModals--
    }

    internal fun setExternalQuery(value: String) {
        lastEmitted = value
        if (textFieldState.text.toString() != value) {
            textFieldState.setTextAndPlaceCursorAtEnd(value)
        }
    }

    internal fun onTextChanged(value: String, onOpenGlobalSearch: () -> Unit) {
        if (value == lastEmitted) return
        lastEmitted = value
        val handler = activeHandler
        if (handler != null) {
            handler.onQueryChange(value)
        } else if (value.isNotEmpty()) {
            onOpenGlobalSearch()
        }
    }

    internal fun onSubmit(onOpenGlobalSearch: () -> Unit) {
        val current = query
        lastEmitted = current
        val handler = activeHandler
        if (handler != null) {
            handler.onSearch(current)
        } else {
            onOpenGlobalSearch()
        }
    }

    internal fun clear() {
        lastEmitted = ""
        textFieldState.clearText()
        activeHandler?.onSearch("")
    }
}

/**
 * To call beside every dialog: tells the desktop window that a modal covers its title bar, so that it keeps the window
 * movable and its buttons usable. Does nothing on the other platforms.
 */
@Composable
fun ModalOpenEffect() {
    val titleBar = LocalWindowTitleBar.current ?: return
    DisposableEffect(titleBar) {
        titleBar.onModalOpen()
        onDispose { titleBar.onModalClose() }
    }
}

/**
 * Binds an active search-capable screen (`GlobalSearch`, `GameListView`) to the desktop window
 * title bar search field, forwarding typed text and hoisting trailing actions (e.g. filters).
 */
@Composable
fun BindWindowTitleBarSearch(
    placeholder: String,
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    trailingActions: (@Composable RowScope.() -> Unit)? = null,
) {
    val titleBar = LocalWindowTitleBar.current ?: return
    val currentOnQueryChange by rememberUpdatedState(onQueryChange)
    val currentOnSearch by rememberUpdatedState(onSearch)
    val handler = remember {
        WindowSearchHandler(
            onQueryChange = { currentOnQueryChange(it) },
            onSearch = { currentOnSearch(it) },
        )
    }

    // Attach immediately and hand off any text already typed in the title bar before navigation.
    DisposableEffect(titleBar, handler) {
        titleBar.activeHandler = handler
        if (titleBar.query.isNotEmpty() && query.isEmpty()) {
            currentOnSearch(titleBar.query)
        } else {
            titleBar.setExternalQuery(query)
        }
        onDispose {
            if (titleBar.activeHandler === handler) {
                titleBar.activeHandler = null
                titleBar.placeholder = null
                titleBar.trailingActions = null
                titleBar.setExternalQuery("")
            }
        }
    }

    SideEffect {
        if (titleBar.activeHandler === handler) {
            titleBar.placeholder = placeholder
            titleBar.trailingActions = trailingActions
        }
    }

    // Mirror genuinely external query updates (e.g. "reset filters" or switching scope) without
    // overwriting characters typed while the ViewModel debounces.
    LaunchedEffect(query) {
        if (titleBar.activeHandler === handler && query != titleBar.lastEmitted && titleBar.query != query) {
            titleBar.setExternalQuery(query)
        }
    }
}

/** Editable Material 3 search field embedded directly in the desktop window title bar. */
@Composable
fun WindowTitleBarSearchField(
    state: WindowTitleBarState,
    onOpenGlobalSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnOpen by rememberUpdatedState(onOpenGlobalSearch)
    LaunchedEffect(state) {
        snapshotFlow { state.textFieldState.text.toString() }
            .drop(1)
            .collect { state.onTextChanged(it, currentOnOpen) }
    }

    val placeholderText = state.placeholder ?: stringResource(Res.string.desktop__search_placeholder)
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides SearchFieldHeight) {
        TextField(
            state = state.textFieldState,
            // The window title bar disables focus for its content on Windows and Linux; that reaches down to the
            // nearest focus target, so the group keeps it from the field.
            modifier = modifier.height(SearchFieldHeight).widthIn(max = 300.dp).fillMaxWidth().focusGroup(),
            textStyle = MaterialTheme.typography.bodyMedium,
            placeholder = {
                Text(
                    placeholderText,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingIcon = {
                Icon(Icons.SearchW500Rounded, contentDescription = null, modifier = Modifier.size(18.dp))
            },
            trailingIcon = {
                // Clear of the indicator line.
                Row(Modifier.padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (state.textFieldState.text.isNotEmpty()) {
                        IconButton(onClick = state::clear) {
                            Icon(
                                Icons.CloseW500Rounded,
                                contentDescription = stringResource(Res.string.common_clear),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    state.trailingActions?.invoke(this)
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            onKeyboardAction = { state.onSubmit(currentOnOpen) },
            lineLimits = TextFieldLineLimits.SingleLine,
            shape = CircleShape,
            // The default vertical padding is sized for a 56 dp field and would clip the text here.
            contentPadding = TextFieldDefaults.contentPaddingWithoutLabel(top = 0.dp, bottom = 0.dp),
        )
    }
}
