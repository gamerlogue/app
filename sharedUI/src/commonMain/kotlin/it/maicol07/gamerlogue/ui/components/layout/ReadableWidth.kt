package it.maicol07.gamerlogue.ui.components.layout

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The widest a column of text, forms and list rows grows before it is centered (the expanded breakpoint). */
val ReadableWidth = 840.dp

/**
 * Centers the content in a column at most [ReadableWidth] wide. Chain it after `verticalScroll`, so the whole
 * width still scrolls and the scrollbar stays at the edge.
 */
fun Modifier.readableWidth(): Modifier = fillMaxWidth().wrapContentWidth().widthIn(max = ReadableWidth)

/**
 * The widest a browsing page of artwork — carousels, a hero, a grid of covers — grows before it is
 * centered. Wider than [ReadableWidth]: these pages are scanned, not read line by line.
 */
val BrowseMaxWidth = 1600.dp

/**
 * For lazy lists, whose items only narrow through their content padding: [content] gets the side padding that
 * centers them in [max], zero on narrower containers. Its scope also carries the container's own width, for
 * content that lays itself out differently once there is room (see the game detail's two columns).
 */
@Composable
fun ReadableWidthLayout(
    modifier: Modifier = Modifier,
    max: Dp = ReadableWidth,
    content: @Composable BoxWithConstraintsScope.(sidePadding: Dp) -> Unit
) = BoxWithConstraints(modifier) {
    content(((maxWidth - max) / 2).coerceAtLeast(0.dp))
}
