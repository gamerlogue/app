package it.maicol07.gamerlogue.ui.views.game.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.FloatingToolbarDefaults.ScreenOffset
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.library__add_to_library
import gamerlogue.sharedui.generated.resources.library__completed_edit
import gamerlogue.sharedui.generated.resources.library__edit_in_library
import gamerlogue.sharedui.generated.resources.library__mark_completed
import gamerlogue.sharedui.generated.resources.lists__add_to_list
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.AddW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.BookmarkW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.BookmarkW500RoundedFill
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.CheckCircleW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.CheckCircleW500RoundedFill
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.EditW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.Inventory2W500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.Inventory2W500RoundedFill
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.PlayCircleW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.PlayCircleW500RoundedFill
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.PlaylistAddW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.RateReviewW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.RateReviewW500RoundedFill
import it.maicol07.gamerlogue.data.GameLibraryStatus
import it.maicol07.gamerlogue.ui.components.TooltipBox
import it.maicol07.gamerlogue.ui.components.layout.snackbarObstacle
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Library actions for the game: the toggles of the unplayed statuses and of the played ones around a larger
 * add/edit button, so the primary action stands out by size rather than by color; adding to a list closes the row.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoxScope.GameToolbar(
    expanded: Boolean,
    gameName: String,
    currentGameStatus: GameLibraryStatus?,
    released: Boolean,
    pendingStatus: GameLibraryStatus?,
    hasReview: Boolean,
    onToggle: (GameLibraryStatus) -> Unit,
    onAddClick: () -> Unit,
    onReviewClick: () -> Unit,
    onAddToListClick: () -> Unit,
) = HorizontalFloatingToolbar(
    modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().offset(y = -ScreenOffset).snackbarObstacle(),
    expanded = expanded,
    leadingContent = {
        BacklogToggleButton(currentGameStatus, pendingStatus) { onToggle(GameLibraryStatus.BACKLOG) }
        CollectionToggleButton(currentGameStatus, released, pendingStatus) { onToggle(GameLibraryStatus.OWNED) }
    },
    trailingContent = {
        PlayingOrReviewButton(
            currentGameStatus,
            released,
            pendingStatus,
            hasReview,
            onPlay = { onToggle(GameLibraryStatus.PLAYING) },
            onReview = onReviewClick
        )
        CompletedButton(
            currentGameStatus,
            released,
            pendingStatus,
            onComplete = { onToggle(GameLibraryStatus.COMPLETED) },
            onEdit = onAddClick
        )
        AddToListButton(onAddToListClick)
    },
    content = {
        GameToolbarAddButton(gameName, inLibrary = currentGameStatus != null, onClick = onAddClick)
    },
)

@Composable
internal fun BacklogToggleButton(current: GameLibraryStatus?, pending: GameLibraryStatus?, onClick: () -> Unit) =
    GameToolbarToggleIconButton(
        backlogToggleText(current),
        Icons.BookmarkW500Rounded,
        Icons.BookmarkW500RoundedFill,
        current == GameLibraryStatus.BACKLOG,
        loading = pending == GameLibraryStatus.BACKLOG,
        enabled = pending == null && canToggleBacklog(current),
        onClick
    )

@Composable
internal fun CollectionToggleButton(
    current: GameLibraryStatus?,
    released: Boolean,
    pending: GameLibraryStatus?,
    onClick: () -> Unit,
) = GameToolbarToggleIconButton(
    collectionToggleText(current),
    Icons.Inventory2W500Rounded,
    Icons.Inventory2W500RoundedFill,
    current == GameLibraryStatus.OWNED,
    loading = pending == GameLibraryStatus.OWNED,
    enabled = pending == null && canToggleCollection(current, released),
    onClick
)

/** Completes the game; once completed it opens the editor instead of removing the entry, with its play time and dates. */
@Composable
internal fun CompletedButton(
    current: GameLibraryStatus?,
    released: Boolean,
    pending: GameLibraryStatus?,
    onComplete: () -> Unit,
    onEdit: () -> Unit,
) {
    val completed = current == GameLibraryStatus.COMPLETED
    GameToolbarToggleIconButton(
        if (completed) Res.string.library__completed_edit else Res.string.library__mark_completed,
        Icons.CheckCircleW500Rounded,
        Icons.CheckCircleW500RoundedFill,
        completed,
        loading = pending == GameLibraryStatus.COMPLETED,
        enabled = pending == null && (completed || canComplete(current, released)),
        onClick = if (completed) onEdit else onComplete
    )
}

@Composable
internal fun PlayingToggleButton(
    current: GameLibraryStatus?,
    released: Boolean,
    pending: GameLibraryStatus?,
    onClick: () -> Unit,
) = GameToolbarToggleIconButton(
    playingToggleText(current),
    Icons.PlayCircleW500Rounded,
    Icons.PlayCircleW500RoundedFill,
    current == GameLibraryStatus.PLAYING,
    loading = pending == GameLibraryStatus.PLAYING,
    enabled = pending == null && canTogglePlaying(current, released),
    onClick
)

/** A finished game can't be set as playing from here, so its review takes the toggle's place: a compact phone has no room for both. */
@Composable
internal fun PlayingOrReviewButton(
    current: GameLibraryStatus?,
    released: Boolean,
    pending: GameLibraryStatus?,
    hasReview: Boolean,
    onPlay: () -> Unit,
    onReview: () -> Unit,
) {
    if (canReview(current)) {
        GameToolbarToggleIconButton(
            reviewText(hasReview),
            Icons.RateReviewW500Rounded,
            Icons.RateReviewW500RoundedFill,
            checked = hasReview,
            onClick = onReview
        )
    } else {
        PlayingToggleButton(current, released, pending, onPlay)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AddToListButton(onClick: () -> Unit) =
    TooltipBox(tooltip = { PlainTooltip { Text(stringResource(Res.string.lists__add_to_list)) } }) {
        IconButton(onClick = onClick, shapes = IconButtonDefaults.shapes()) {
            Icon(Icons.PlaylistAddW500Rounded, contentDescription = stringResource(Res.string.lists__add_to_list))
        }
    }

/** The primary action, larger than the toggles; its icon and label switch between adding [gameName] and editing it. */
@Composable
internal fun GameToolbarAddButton(gameName: String, inLibrary: Boolean, onClick: () -> Unit) = FilledIconButton(
    onClick = onClick,
    shapes = IconButtonDefaults.shapes(),
    modifier = Modifier.size(
        IconButtonDefaults.mediumContainerSize(IconButtonDefaults.IconButtonWidthOption.Wide)
    )
) {
    val spatialSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    AnimatedContent(
        inLibrary,
        transitionSpec = {
            (scaleIn(spatialSpec) + fadeIn(effectsSpec)) togetherWith (scaleOut(spatialSpec) + fadeOut(effectsSpec))
        }
    ) { editing ->
        Icon(
            if (editing) Icons.EditW500Rounded else Icons.AddW500Rounded,
            contentDescription = if (editing) {
                stringResource(Res.string.library__edit_in_library)
            } else {
                stringResource(Res.string.library__add_to_library, gameName)
            },
            modifier = Modifier.size(IconButtonDefaults.mediumIconSize)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GameToolbarToggleIconButton(
    text: StringResource,
    icon: ImageVector,
    checkedIcon: ImageVector,
    checked: Boolean,
    loading: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) = TooltipBox(
    tooltip = {
        PlainTooltip {
            Text(stringResource(text))
        }
    }
) {
    FilledIconToggleButton(
        checked = checked,
        enabled = enabled && !loading,
        onCheckedChange = { onClick() },
        shapes = IconButtonDefaults.toggleableShapes(),
    ) {
        if (loading) {
            // Icon color and no track, to keep 3:1 contrast on the button container.
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                color = LocalContentColor.current,
                trackColor = Color.Transparent
            )
        } else {
            Icon(if (checked) checkedIcon else icon, contentDescription = stringResource(text))
        }
    }
}
