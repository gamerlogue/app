package it.maicol07.gamerlogue.ui.components.imageviewer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.CarouselItemScope
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import co.touchlab.kermit.Logger
import com.github.panpf.zoomimage.compose.zoom.rememberZoomableState
import com.github.panpf.zoomimage.compose.zoom.zoom
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.common__more_options
import gamerlogue.sharedui.generated.resources.common_close
import gamerlogue.sharedui.generated.resources.viewer__copy_link
import gamerlogue.sharedui.generated.resources.viewer__link_copied
import gamerlogue.sharedui.generated.resources.viewer__open_external
import gamerlogue.sharedui.generated.resources.viewer__page
import gamerlogue.sharedui.generated.resources.viewer__save
import gamerlogue.sharedui.generated.resources.viewer__save_failed
import gamerlogue.sharedui.generated.resources.viewer__saved
import gamerlogue.sharedui.generated.resources.viewer__share
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.CloseW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.DownloadW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.LinkW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.MoreVertW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.OpenInNewW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.ShareW500Rounded
import it.maicol07.gamerlogue.SystemBarsVisible
import it.maicol07.gamerlogue.clipEntryFor
import it.maicol07.gamerlogue.extensions.openURL
import it.maicol07.gamerlogue.ui.components.GroupedMenu
import it.maicol07.gamerlogue.ui.components.layout.readableWidth
import it.maicol07.gamerlogue.ui.views.game.components.Ratio169
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Fullscreen image viewer, reusable and content-agnostic.
 *
 * Each page zooms on its own (pinch, double tap); a tap toggles the chrome. The top bar shows the
 * position and a menu to open, copy, share (where supported) or save the current image. On a
 * keyboard, arrows change page and Escape closes.
 *
 * Contract:
 * - imagesCount: total number of pages
 * - imageUrl: full-size URL of a page, for the menu actions
 * - initialPage: page to open on
 * - onDismissRequest: called when user taps the close action
 * - imageContent: slot to render the large image for the given page (apply the incoming `modifier`)
 * - thumbnailContent: slot to render the thumbnail; highlight is provided via `selected`
 */
private const val TopScrimAlpha = 0.5f

/** Height of the thumbnail strip (16:9 thumbnails at 125dp wide plus their bottom padding), with a margin. */
private val ThumbnailStripClearance = 104.dp

private const val CHROME_ANIMATION_MILLIS = 200
private const val THUMBNAIL_ANIMATION_MILLIS = 250
private const val THUMBNAIL_SCRIM_MID_ALPHA = 0.4f
private const val GRADIENT_MID_STOP = 0.5f
private const val UNSELECTED_THUMBNAIL_SCALE = 0.85f
private const val UNSELECTED_THUMBNAIL_ALPHA = 0.6f

/** Holds an active fullscreen in-window overlay, rendered above the app shell by [FullscreenOverlayHost]. */
@Stable
class FullscreenOverlayState {
    internal var content by mutableStateOf<(@Composable () -> Unit)?>(null)
        private set

    fun show(overlay: @Composable () -> Unit) {
        content = overlay
    }

    fun clear(overlay: @Composable () -> Unit) {
        if (content === overlay) content = null
    }
}

val LocalFullscreenOverlay = staticCompositionLocalOf<FullscreenOverlayState?> { null }

/** Renders the active fullscreen overlay in its own restart scope so toggling it does not recompose `App()`. */
@Composable
fun FullscreenOverlayHost(state: FullscreenOverlayState) {
    state.content?.invoke()
}

@Composable
fun FullscreenImageViewer(
    imagesCount: Int,
    imageUrl: (page: Int) -> String,
    onDismissRequest: () -> Unit,
    imageContent: @Composable BoxScope.(page: Int, modifier: Modifier) -> Unit,
    initialPage: Int = 0,
    thumbnailContent: @Composable (page: Int, modifier: Modifier) -> Unit = { _, modifier ->
        // Default: simple dot
        Box(modifier.size(8.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.7f)))
    },
    showThumbnails: Boolean = imagesCount > 1,
    topOverlayHeight: Dp = 88.dp, // top gradient area height (status bar + actions)
    bottomScrimMaxAlpha: Float = 0.5f, // max bottom scrim opacity
) {
    if (imagesCount <= 0) return

    val safeInitial = initialPage.coerceIn(0, imagesCount - 1)
    val overlay = LocalFullscreenOverlay.current
    val content: @Composable () -> Unit = {
        FullscreenImageViewerContent(
            imagesCount = imagesCount,
            imageUrl = imageUrl,
            onDismissRequest = onDismissRequest,
            imageContent = imageContent,
            safeInitial = safeInitial,
            thumbnailContent = thumbnailContent,
            showThumbnails = showThumbnails,
            topOverlayHeight = topOverlayHeight,
            bottomScrimMaxAlpha = bottomScrimMaxAlpha,
        )
    }

    if (overlay != null) {
        val currentContent by rememberUpdatedState(content)
        val currentOnDismiss by rememberUpdatedState(onDismissRequest)
        DisposableEffect(overlay) {
            val slot: @Composable () -> Unit = {
                NavigationBackHandler(
                    state = rememberNavigationEventState(NavigationEventInfo.None),
                    isBackEnabled = true,
                    onBackCompleted = currentOnDismiss,
                )
                currentContent()
            }
            overlay.show(slot)
            onDispose { overlay.clear(slot) }
        }
    } else {
        Dialog(
            onDismissRequest = onDismissRequest,
            properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
        ) {
            content()
        }
    }
}

@Composable
private fun FullscreenImageViewerContent(
    imagesCount: Int,
    imageUrl: (page: Int) -> String,
    onDismissRequest: () -> Unit,
    imageContent: @Composable BoxScope.(page: Int, modifier: Modifier) -> Unit,
    safeInitial: Int,
    thumbnailContent: @Composable (page: Int, modifier: Modifier) -> Unit,
    showThumbnails: Boolean,
    topOverlayHeight: Dp,
    bottomScrimMaxAlpha: Float,
) = Surface(Modifier.fillMaxSize(), color = Color.Black) {
    val pagerState = rememberPagerState(initialPage = safeInitial, pageCount = { imagesCount })
    val pagerScope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    val snackbarHostState = remember { SnackbarHostState() }
    var chromeVisible by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Box(
        Modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val target = when (event.key) {
                    Key.DirectionLeft -> pagerState.currentPage - 1
                    Key.DirectionRight -> pagerState.currentPage + 1
                    Key.Escape -> {
                        onDismissRequest()
                        return@onPreviewKeyEvent true
                    }
                    else -> return@onPreviewKeyEvent false
                }
                pagerScope.launch { pagerState.animateScrollToPage(target.coerceIn(0, imagesCount - 1)) }
                true
            }
    ) {
        // Hide system bars when chrome is hidden
        SystemBarsVisible(chromeVisible)

        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            // One zoom state per page, so a zoomed image does not leave the next one zoomed.
            Box(
                Modifier.fillMaxSize().zoom(
                    rememberZoomableState(),
                    onTap = { chromeVisible = !chromeVisible }
                ),
                contentAlignment = Alignment.Center
            ) {
                imageContent(page, Modifier)
            }
        }

        AnimatedVisibility(
            visible = chromeVisible,
            enter = slideInVertically(tween(CHROME_ANIMATION_MILLIS)),
            exit = slideOutVertically(tween(CHROME_ANIMATION_MILLIS)),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            TopOverlay(
                page = pagerState.currentPage,
                imagesCount = imagesCount,
                imageUrl = imageUrl(pagerState.currentPage),
                snackbarHostState = snackbarHostState,
                onClose = onDismissRequest,
                height = topOverlayHeight,
            )
        }

        // Above the thumbnail strip while it shows, at the bottom edge otherwise.
        SnackbarHost(
            snackbarHostState,
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = if (showThumbnails && chromeVisible) ThumbnailStripClearance else 16.dp)
        )

        // Bottom carousel thumbnails
        AnimatedVisibility(
            visible = showThumbnails && chromeVisible,
            enter = slideInVertically(tween(CHROME_ANIMATION_MILLIS)),
            exit = slideOutVertically(tween(CHROME_ANIMATION_MILLIS)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            val carouselState = rememberCarouselState(initialItem = safeInitial) { imagesCount }

            // Sync after the main pager settles so carousel relayout/masking does not compete with pager frames.
            LaunchedEffect(pagerState.settledPage) {
                if (carouselState.currentItem != pagerState.settledPage) {
                    carouselState.animateScrollToItem(pagerState.settledPage)
                }
            }

            val scope = rememberCoroutineScope()
            val bottomScrim = remember(bottomScrimMaxAlpha) {
                Brush.verticalGradient(
                    0f to Color.Transparent,
                    GRADIENT_MID_STOP to Color.Black.copy(alpha = bottomScrimMaxAlpha * THUMBNAIL_SCRIM_MID_ALPHA),
                    1f to Color.Black.copy(alpha = bottomScrimMaxAlpha)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawWithContent {
                        drawContent()
                        drawRect(bottomScrim)
                    }
                    .navigationBarsPadding()
                    .padding(bottom = 12.dp, start = 8.dp, end = 8.dp),
                contentAlignment = Alignment.BottomCenter,
            ) {
                HorizontalMultiBrowseCarousel(
                    state = carouselState,
                    modifier = Modifier.readableWidth().wrapContentHeight(),
                    preferredItemWidth = 125.dp,
                    itemSpacing = 6.dp,
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) { i ->
                    ThumbnailItem(
                        page = i,
                        selected = pagerState.currentPage == i,
                        onSelect = { scope.launch { pagerState.animateScrollToPage(i) } },
                        thumbnailContent = thumbnailContent,
                    )
                }
            }
        }
    }
}

@Composable
private fun CarouselItemScope.ThumbnailItem(
    page: Int,
    selected: Boolean,
    onSelect: () -> Unit,
    thumbnailContent: @Composable (page: Int, modifier: Modifier) -> Unit,
) {
    val scale = animateFloatAsState(
        targetValue = if (selected) 1f else UNSELECTED_THUMBNAIL_SCALE,
        animationSpec = tween(THUMBNAIL_ANIMATION_MILLIS, easing = FastOutSlowInEasing),
    )
    val alpha = animateFloatAsState(
        targetValue = if (selected) 1f else UNSELECTED_THUMBNAIL_ALPHA,
        animationSpec = tween(THUMBNAIL_ANIMATION_MILLIS),
    )
    thumbnailContent(
        page,
        Modifier
            .aspectRatio(Ratio169)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                this.alpha = alpha.value
            }
            .clickable(onClick = onSelect)
            .fillMaxSize()
            .maskClip(MaterialTheme.shapes.large)
            .maskBorder(
                BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                ),
                shape = MaterialTheme.shapes.large,
            ),
    )
}

@Composable
private fun TopOverlay(
    page: Int,
    imagesCount: Int,
    imageUrl: String,
    snackbarHostState: SnackbarHostState,
    onClose: () -> Unit,
    height: Dp,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(height)
            .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = TopScrimAlpha), Color.Transparent)))
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        FilledTonalIconButton(onClick = onClose, shapes = IconButtonDefaults.shapes()) {
            Icon(Icons.CloseW500Rounded, contentDescription = stringResource(Res.string.common_close))
        }
        if (imagesCount > 1) {
            val position = stringResource(Res.string.viewer__page, page + 1, imagesCount)
            Text(
                "${page + 1} / $imagesCount",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                modifier = Modifier
                    .padding(top = 12.dp)
                    .clearAndSetSemantics { contentDescription = position }
            )
        }
        ImageMenu(imageUrl, snackbarHostState)
    }
}

/** Open, copy, share (where the platform has a share sheet) and save the current image. */
@Composable
private fun ImageMenu(imageUrl: String, snackbarHostState: SnackbarHostState) = Box {
    val uriHandler = LocalUriHandler.current
    val clipboard = LocalClipboard.current
    val share = rememberShareUrl()
    val saveImage = rememberSaveImage()
    val scope = rememberCoroutineScope()
    val linkCopied = stringResource(Res.string.viewer__link_copied)
    val saved = stringResource(Res.string.viewer__saved)
    val saveFailed = stringResource(Res.string.viewer__save_failed)
    var expanded by remember { mutableStateOf(false) }

    FilledTonalIconButton(onClick = { expanded = true }, shapes = IconButtonDefaults.shapes()) {
        Icon(Icons.MoreVertW500Rounded, contentDescription = stringResource(Res.string.common__more_options))
    }
    val count = if (isShareSupported) 4 else 3
    GroupedMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
        MenuItem(Res.string.viewer__open_external, Icons.OpenInNewW500Rounded, index = 0, count = count) {
            expanded = false
            uriHandler.openURL(imageUrl)
        }
        MenuItem(Res.string.viewer__copy_link, Icons.LinkW500Rounded, index = 1, count = count) {
            expanded = false
            scope.launch {
                clipboard.setClipEntry(clipEntryFor(imageUrl))
                snackbarHostState.showSnackbar(linkCopied)
            }
        }
        if (isShareSupported) {
            MenuItem(Res.string.viewer__share, Icons.ShareW500Rounded, index = 2, count = count) {
                expanded = false
                share(imageUrl)
            }
        }
        MenuItem(Res.string.viewer__save, Icons.DownloadW500Rounded, index = count - 1, count = count) {
            expanded = false
            scope.launch {
                // UI boundary: any failure (network, storage, browser) ends in the same message.
                val message = try {
                    if (saveImage(downloadImageBytes(imageUrl), imageFileName(imageUrl))) saved else null
                } catch (e: CancellationException) {
                    throw e
                } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
                    Logger.e(e) { "Saving image $imageUrl failed" }
                    saveFailed
                }
                message?.let { snackbarHostState.showSnackbar(it) }
            }
        }
    }
}

@Composable
private fun MenuItem(text: StringResource, icon: ImageVector, index: Int, count: Int, onClick: () -> Unit) =
    DropdownMenuItem(
        text = { Text(stringResource(text)) },
        shape = MenuDefaults.itemShape(index, count).shape,
        leadingIcon = { Icon(icon, contentDescription = null) },
        onClick = onClick
    )
