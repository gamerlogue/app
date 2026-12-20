package it.maicol07.gamerlogue.ui.components.layout

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.settings__content_width_fixed
import gamerlogue.sharedui.generated.resources.settings__content_width_fluid
import org.jetbrains.compose.resources.StringResource

/** The widest a column of text, forms and list rows grows before it is centered (the expanded breakpoint). */
val ReadableWidth = 840.dp

/**
 * The widest a browsing page of artwork — carousels, a hero, a grid of covers — grows before it is
 * centered. Wider than [ReadableWidth]: these pages are scanned, not read line by line.
 */
val BrowseMaxWidth = 1600.dp

/** How far a page's content spreads on a window wider than its cap. */
enum class ContentWidth(val label: StringResource) {
    /** Capped and centered, so lines stay short and artwork keeps its proportions. */
    FIXED(Res.string.settings__content_width_fixed),

    /** Every page fills the window, caps ignored. */
    FLUID(Res.string.settings__content_width_fluid),
}

/** Set once from the stored preference, above the navigation host; defaults to [ContentWidth.FIXED]. */
val LocalContentWidth = compositionLocalOf { ContentWidth.FIXED }

/**
 * Caps the content at [ReadableWidth] and centers it, for text, forms and list rows. Chain it after
 * `verticalScroll`, so the whole width still scrolls and the scrollbar stays at the edge.
 */
@Composable
@ReadOnlyComposable
fun Modifier.readableWidth(): Modifier = cappedWidth(ReadableWidth)

/** Caps the content at [BrowseMaxWidth] and centers it, for pages of artwork. */
@Composable
@ReadOnlyComposable
fun Modifier.browseWidth(): Modifier = cappedWidth(BrowseMaxWidth)

@Composable
@ReadOnlyComposable
private fun Modifier.cappedWidth(max: Dp): Modifier =
    if (LocalContentWidth.current == ContentWidth.FLUID) {
        fillMaxWidth()
    } else {
        fillMaxWidth().wrapContentWidth().widthIn(max = max)
    }

/**
 * For lazy lists, whose items only narrow through their content padding: [content] gets the side padding that
 * centers them in [max], zero on narrower containers and under [ContentWidth.FLUID]. Its scope also carries
 * the container's own width, for content that lays itself out differently once there is room (see the game
 * detail's two columns).
 */
@Composable
fun ReadableWidthLayout(
    modifier: Modifier = Modifier,
    max: Dp = ReadableWidth,
    content: @Composable BoxWithConstraintsScope.(sidePadding: Dp) -> Unit
) {
    val fluid = LocalContentWidth.current == ContentWidth.FLUID
    BoxWithConstraints(modifier) {
        content(if (fluid) 0.dp else ((maxWidth - max) / 2).coerceAtLeast(0.dp))
    }
}
