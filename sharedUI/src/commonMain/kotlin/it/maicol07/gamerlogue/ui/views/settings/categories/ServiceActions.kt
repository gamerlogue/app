package it.maicol07.gamerlogue.ui.views.settings.categories

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.unit.dp
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.settings__service_import_library
import gamerlogue.sharedui.generated.resources.settings__service_import_platform
import gamerlogue.sharedui.generated.resources.settings__service_import_reviews
import gamerlogue.sharedui.generated.resources.settings__service_platform_all
import gamerlogue.sharedui.generated.resources.settings__service_read_only
import gamerlogue.sharedui.generated.resources.settings__service_review_language
import gamerlogue.sharedui.generated.resources.settings__service_review_language_hint
import gamerlogue.sharedui.generated.resources.settings__service_review_language_none
import gamerlogue.sharedui.generated.resources.settings__service_sync_library
import gamerlogue.sharedui.generated.resources.settings__service_sync_now
import gamerlogue.sharedui.generated.resources.settings__service_sync_now_tooltip
import gamerlogue.sharedui.generated.resources.settings__service_sync_reviews
import gamerlogue.sharedui.generated.resources.settings__service_sync_wishlist
import gamerlogue.sharedui.generated.resources.settings__service_thumbs_up_from
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.BookmarkW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.DevicesW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.DownloadW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.KeyboardArrowRightW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.PlayCircleW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.RateReviewW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.SyncW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.ThumbUpW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.TranslateW500Rounded
import it.maicol07.gamerlogue.extensions.displayName
import it.maicol07.gamerlogue.extensions.expressiveSegmentedColors
import it.maicol07.gamerlogue.extensions.expressiveSegmentedShapes
import it.maicol07.gamerlogue.services.ExternalService
import it.maicol07.gamerlogue.services.PC_PLATFORM_NAMES
import it.maicol07.gamerlogue.services.ai.TranslationLanguage
import it.maicol07.gamerlogue.ui.components.currentRatingScale
import it.maicol07.gamerlogue.ui.components.layout.SegmentedListLayout
import it.maicol07.gamerlogue.ui.components.layout.rememberCollapsibleHeaderShapes
import it.maicol07.gamerlogue.ui.theme.Dimens
import it.maicol07.gamerlogue.ui.views.settings.components.SingleChoiceAlertDialog
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val NestedListIndent = 16.dp

/**
 * Services as one top-level segmented list. A connected service's actions are a nested list right below it,
 * so the list closes on that service and reopens, spaced, with the next one.
 */
@Composable
internal fun ServiceRuns(
    services: List<ExternalService>,
    connected: (ExternalService) -> Boolean,
    item: @Composable (ExternalService, ListItemShapes) -> Unit,
    actions: @Composable (ExternalService, Modifier) -> Unit,
) = SegmentedListLayout(Modifier.fillMaxWidth()) {
    services.chunkedAfter(connected).forEach { run ->
        run.forEachIndexed { index, service ->
            item(service, ListItemDefaults.expressiveSegmentedShapes(index, run.size))
        }
        val service = run.last()
        if (connected(service)) actions(service, Modifier.padding(start = NestedListIndent, bottom = Dimens.ItemGap))
    }
}

/**
 * Each service as its own segmented group: [item] is the header segment and, once the service is connected,
 * toggles its [actions] right below it. [item] gets a null expanded state while the service is disconnected.
 */
@Composable
internal fun CollapsibleServices(
    services: List<ExternalService>,
    connected: (ExternalService) -> Boolean,
    item: @Composable (ExternalService, ListItemShapes, expanded: Boolean?, onToggle: () -> Unit) -> Unit,
    actions: @Composable (ExternalService) -> Unit,
) = Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Dimens.ItemGap)) {
    services.forEach { service ->
        key(service) {
            var expanded by rememberSaveable { mutableStateOf(false) }
            val open = expanded && connected(service)
            SegmentedListLayout(Modifier.fillMaxWidth()) {
                val shapes = rememberCollapsibleHeaderShapes(open)
                item(service, shapes, expanded.takeIf { connected(service) }) { expanded = !expanded }
                AnimatedVisibility(open) { actions(service) }
            }
        }
    }
}

/**
 * Second-level list with a connected service's actions. The wishlist row is shown only for services with a
 * wishlist ([wishlistSync] non-null: its auto-sync flag). The library row syncs when the service's library does
 * ([librarySync] non-null: the auto-sync flag; only pulled when not [writesLibrary]), and is a plain import otherwise ([onImport] null: none, for
 * a review-only service). The review row is shown for services whose reads carry reviews ([reviewSync] non-null:
 * its auto-sync flag), as an import when they can't be written ([writesReviews] false). [platformChoices], when any,
 * adds the row setting the default platform of the imported games ([importPlatform], null: all). The rows are shaped
 * as segments after [segmentOffset] leading ones (e.g. a header segment above them in the same group).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ServiceActions(
    wishlistSync: Boolean?,
    onToggleWishlist: (Boolean) -> Unit,
    onWishlistSyncNow: () -> Unit,
    librarySync: Boolean?,
    writesLibrary: Boolean,
    onToggleLibrarySync: (Boolean) -> Unit,
    onLibrarySyncNow: () -> Unit,
    reviewSync: Boolean?,
    writesReviews: Boolean,
    onToggleReviewSync: (Boolean) -> Unit,
    onReviewSyncNow: () -> Unit,
    thumbsUpFrom: Int?,
    onThumbsUpFrom: (Int) -> Unit,
    reviewLanguage: ReviewLanguage?,
    onImport: (() -> Unit)?,
    platformChoices: List<Int>,
    importPlatform: Int?,
    onImportPlatform: (Int?) -> Unit,
    segmentOffset: Int,
    modifier: Modifier = Modifier,
) = SegmentedListLayout(modifier.fillMaxWidth()) {
    // The thumbs-up threshold belongs to the review sync, under its row.
    val thumbs = thumbsUpFrom.takeIf { reviewSync != null }
    val language = reviewLanguage.takeIf { reviewSync != null }
    val platform = if (platformChoices.isEmpty()) 0 else 1
    val after = listOfNotNull(reviewSync, language, thumbs).size + platform
    val library = if (librarySync != null || onImport != null) 1 else 0
    val count = segmentOffset + library + (if (wishlistSync != null) 1 else 0) + after
    val libraryIndex = count - 1 - after
    if (wishlistSync != null) {
        SyncToggleItem(
            enabled = wishlistSync,
            onToggle = onToggleWishlist,
            onSyncNow = onWishlistSyncNow,
            icon = Icons.BookmarkW500Rounded,
            label = Res.string.settings__service_sync_wishlist,
            supporting = null,
            shapes = ListItemDefaults.segmentedShapes(segmentOffset, count),
        )
    }
    if (librarySync != null) {
        SyncToggleItem(
            enabled = librarySync,
            onToggle = onToggleLibrarySync,
            onSyncNow = onLibrarySyncNow,
            icon = if (writesLibrary) Icons.SyncW500Rounded else Icons.DownloadW500Rounded,
            label = if (writesLibrary) Res.string.settings__service_sync_library else Res.string.settings__service_import_library,
            supporting = Res.string.settings__service_read_only.takeUnless { writesLibrary },
            shapes = ListItemDefaults.segmentedShapes(libraryIndex, count),
        )
    } else if (onImport != null) {
        SegmentedListItem(
            onClick = onImport,
            shapes = ListItemDefaults.segmentedShapes(libraryIndex, count),
            colors = ListItemDefaults.expressiveSegmentedColors(),
            leadingContent = { Icon(Icons.DownloadW500Rounded, contentDescription = null) },
            trailingContent = { Icon(Icons.KeyboardArrowRightW500Rounded, contentDescription = null) },
            supportingContent = { Text(stringResource(Res.string.settings__service_read_only)) },
        ) { Text(stringResource(Res.string.settings__service_import_library)) }
    }
    if (platformChoices.isNotEmpty()) {
        ImportPlatformItem(
            platformChoices,
            importPlatform,
            onImportPlatform,
            ListItemDefaults.segmentedShapes(count - after, count),
        )
    }
    if (reviewSync != null) {
        SyncToggleItem(
            enabled = reviewSync,
            onToggle = onToggleReviewSync,
            onSyncNow = onReviewSyncNow,
            icon = Icons.RateReviewW500Rounded,
            label = if (writesReviews) {
                Res.string.settings__service_sync_reviews
            } else {
                Res.string.settings__service_import_reviews
            },
            supporting = Res.string.settings__service_read_only.takeUnless { writesReviews },
            shapes = ListItemDefaults.segmentedShapes(count - after + platform, count),
        )
    }
    if (language != null) ReviewLanguageItem(language, ListItemDefaults.segmentedShapes(count - after + platform + 1, count))
    if (thumbs != null) ThumbsUpItem(thumbs, onThumbsUpFrom, ListItemDefaults.segmentedShapes(count - 1, count))
}

/** The platform the imported games are put on when they release there; all of the store's by default. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ImportPlatformItem(choices: List<Int>, selected: Int?, onChange: (Int?) -> Unit, shapes: ListItemShapes) {
    val options = listOf(null) + choices
    SegmentedListItem(
        onClick = {},
        shapes = shapes,
        colors = ListItemDefaults.expressiveSegmentedColors(),
        leadingContent = { Icon(Icons.DevicesW500Rounded, contentDescription = null) },
        supportingContent = {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                options.forEachIndexed { i, id ->
                    SegmentedButton(
                        selected = id == selected,
                        onClick = { onChange(id) },
                        shape = SegmentedButtonDefaults.itemShape(index = i, count = options.size),
                        icon = {},
                    ) {
                        Text(
                            id?.let(PC_PLATFORM_NAMES::get) ?: stringResource(Res.string.settings__service_platform_all),
                            maxLines = 1,
                        )
                    }
                }
            }
        },
    ) { Text(stringResource(Res.string.settings__service_import_platform)) }
}

/** The language a service gets the reviews in, null = as they are written. */
internal class ReviewLanguage(val selected: TranslationLanguage?, val onChange: (TranslationLanguage?) -> Unit)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ReviewLanguageItem(language: ReviewLanguage, shapes: ListItemShapes) {
    var choosing by remember { mutableStateOf(false) }
    SegmentedListItem(
        onClick = { choosing = true },
        shapes = shapes,
        colors = ListItemDefaults.expressiveSegmentedColors(),
        leadingContent = { Icon(Icons.TranslateW500Rounded, contentDescription = null) },
        supportingContent = {
            Text(
                language.selected?.let { stringResource(Res.string.settings__service_review_language_hint, Locale(it.code).displayName()) }
                    ?: stringResource(Res.string.settings__service_review_language_none)
            )
        },
    ) { Text(stringResource(Res.string.settings__service_review_language)) }
    if (choosing) {
        SingleChoiceAlertDialog(
            dialogTitle = stringResource(Res.string.settings__service_review_language),
            selectedItem = language.selected,
            items = TranslationLanguage.entries,
            onItemSelect = {
                language.onChange(it)
                choosing = false
            },
            onClear = {
                language.onChange(null)
                choosing = false
            },
            onDismiss = { choosing = false },
            itemTitle = { Locale(it.code).displayName() },
        )
    }
}

/** For a service with only thumbs, the rating from which a review is sent as a thumbs up. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ThumbsUpItem(from: Int, onChange: (Int) -> Unit, shapes: ListItemShapes) {
    val scale = currentRatingScale()
    SegmentedListItem(
        onClick = {},
        shapes = shapes,
        colors = ListItemDefaults.expressiveSegmentedColors(),
        leadingContent = { Icon(Icons.ThumbUpW500Rounded, contentDescription = null) },
        supportingContent = {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                THUMBS_UP_CHOICES.forEachIndexed { i, value ->
                    SegmentedButton(
                        selected = value == from,
                        onClick = { onChange(value) },
                        shape = SegmentedButtonDefaults.itemShape(index = i, count = THUMBS_UP_CHOICES.size),
                    ) { Text(scale.format(value)) }
                }
            }
        },
    ) { Text(stringResource(Res.string.settings__service_thumbs_up_from)) }
}

/** The thumbs-up thresholds offered, on the 0–100 scale. */
private val THUMBS_UP_CHOICES = listOf(50, 60, 70, 80)

/** A sync row: the whole row toggles auto-sync; the trailing play button runs a manual, reviewed sync. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SyncToggleItem(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    onSyncNow: () -> Unit,
    icon: ImageVector,
    label: StringResource,
    supporting: StringResource?,
    shapes: ListItemShapes,
) = SegmentedListItem(
    checked = enabled,
    onCheckedChange = onToggle,
    shapes = shapes,
    colors = ListItemDefaults.expressiveSegmentedColors(),
    leadingContent = { Icon(icon, contentDescription = null) },
    supportingContent = supporting?.let { { Text(stringResource(it)) } },
    trailingContent = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TooltipBox(
                TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                { PlainTooltip { Text(stringResource(Res.string.settings__service_sync_now_tooltip)) } },
                rememberTooltipState(),
            ) {
                IconButton(onClick = onSyncNow, shapes = IconButtonDefaults.shapes()) {
                    Icon(
                        Icons.PlayCircleW500Rounded,
                        contentDescription = stringResource(Res.string.settings__service_sync_now),
                    )
                }
            }
            Switch(checked = enabled, onCheckedChange = null)
        }
    },
) { Text(stringResource(label)) }
