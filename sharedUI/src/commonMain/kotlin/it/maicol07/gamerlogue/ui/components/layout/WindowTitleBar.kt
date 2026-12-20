package it.maicol07.gamerlogue.ui.components.layout

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.desktop__search_placeholder
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.CloseW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.SearchW500Rounded
import kotlinx.coroutines.flow.drop
import org.jetbrains.compose.resources.stringResource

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
    var placeholder by mutableStateOf<String?>(null)
    var trailingActions by mutableStateOf<(@Composable RowScope.() -> Unit)?>(null)
    internal var activeHandler by mutableStateOf<WindowSearchHandler?>(null)
    internal var lastEmitted by mutableStateOf("")

    val query: String get() = textFieldState.text.toString()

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
    val focusRequester = remember { FocusRequester() }
    val clickSource = remember { MutableInteractionSource() }
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
            .height(32.dp)
            .widthIn(min = 180.dp, max = 300.dp)
            .clickable(interactionSource = clickSource, indication = null) { focusRequester.requestFocus() },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(start = 12.dp, end = 4.dp),
        ) {
            Icon(
                Icons.SearchW500Rounded,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (state.textFieldState.text.isEmpty()) {
                    Text(
                        text = placeholderText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    state = state.textFieldState,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    textStyle = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    onKeyboardAction = { state.onSubmit(currentOnOpen) },
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                )
            }
            if (state.textFieldState.text.isNotEmpty()) {
                IconButton(
                    onClick = state::clear,
                    modifier = Modifier.size(24.dp),
                ) {
                    Icon(
                        Icons.CloseW500Rounded,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            state.trailingActions?.invoke(this)
        }
    }
}
