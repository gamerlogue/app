package it.maicol07.gamerlogue.ui.components.layout

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.window.core.layout.WindowSizeClass

private val SideSheetCorner = 16.dp

/** What a side sheet at its widest leaves of the window, to tap outside it. */
private val SideSheetMargin = 56.dp

/** The state of a sheet that opens at its full height, with no partially expanded stop. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberExpandedSheetState(): SheetState = rememberBottomSheetState(
    SheetValue.Hidden,
    enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
)

/**
 * [padding] plus the navigation bar, as the `contentPadding` of a lazy list that reaches the bottom of an
 * [AdaptiveModalSheet].
 */
@Composable
fun sheetContentPadding(padding: PaddingValues): PaddingValues =
    padding + WindowInsets.navigationBars.only(WindowInsetsSides.Bottom).asPaddingValues()

/**
 * A [ModalBottomSheet] on compact windows, a modal side sheet at the end edge from the medium width up, where a
 * sheet rising from the bottom leaves most of the window empty.
 *
 * The side sheet does not attach [sheetState], so `sheetState.hide()` returns at once there: callers that hide
 * before dismissing keep working, without the exit animation.
 *
 * With [sideWidth] the user can resize the side sheet.
 *
 * [content] reaches the bottom edge, behind the navigation bar: it pads its end inside the scroll
 * (`navigationBarsPadding()` after `verticalScroll`, or [sheetContentPadding]), so what scrolls is not cut above it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdaptiveModalSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberBottomSheetState(SheetValue.Hidden),
    sideWidth: SidePanelWidth? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalOpenEffect()
    val wide = currentWindowAdaptiveInfoV2().windowSizeClass
        .isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    if (wide) {
        ModalSideSheet(onDismissRequest, modifier, sideWidth, content)
    } else {
        ModalBottomSheet(
            onDismissRequest = onDismissRequest,
            modifier = modifier,
            sheetState = sheetState,
            contentWindowInsets = {
                BottomSheetDefaults.modalWindowInsets.only(WindowInsetsSides.Top).union(WindowInsets.ime)
            },
        ) {
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModalSideSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier,
    width: SidePanelWidth?,
    content: @Composable ColumnScope.() -> Unit,
) {
    val currentOnDismiss by rememberUpdatedState(onDismissRequest)
    val visible = remember { MutableTransitionState(false).apply { targetState = true } }
    // Slides out before leaving: the dismissal is reported once the exit animation ends.
    LaunchedEffect(visible.isIdle, visible.currentState) {
        if (visible.isIdle && !visible.currentState && !visible.targetState) currentOnDismiss()
    }
    val dismiss = { visible.targetState = false }
    val top = LocalWindowTitleBar.current?.contentTop ?: 0.dp
    // The platform dialog draws the scrim; the transparent box behind the sheet takes the taps outside it.
    Dialog(onDismissRequest = dismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        BoxWithConstraints(modifier.fillMaxSize()) {
            val max = maxWidth - SideSheetMargin
            Box(Modifier.fillMaxSize().clickable(interactionSource = null, indication = null, onClick = dismiss))
            AnimatedVisibility(
                visibleState = visible,
                modifier = Modifier.align(Alignment.CenterEnd).padding(top = top),
                enter = slideInHorizontally { it },
                exit = slideOutHorizontally { it },
            ) {
                Surface(
                    modifier = Modifier.fillMaxHeight().width(width?.within(max) ?: SideSheetWidth),
                    shape = RoundedCornerShape(topStart = SideSheetCorner, bottomStart = SideSheetCorner),
                    color = BottomSheetDefaults.ContainerColor,
                ) {
                    Column(Modifier.padding(top = SideSheetCorner), content = content)
                    width?.let { SidePanelHandle(it, max, Modifier.wrapContentWidth(Alignment.Start)) }
                }
            }
        }
    }
}
