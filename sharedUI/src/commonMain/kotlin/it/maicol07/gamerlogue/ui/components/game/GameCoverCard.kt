package it.maicol07.gamerlogue.ui.components.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import at.released.igdbclient.model.Game
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.game__quick_look
import it.maicol07.gamerlogue.extensions.onContextMenuRequest
import it.maicol07.gamerlogue.ui.views.game.components.GameContextMenu
import it.maicol07.gamerlogue.ui.views.game.components.GameQuickLookSheet
import org.jetbrains.compose.resources.stringResource

/**
 * A game cover with an optional overlaid title and a metadata badge (rating, release date, …).
 * Scope-free so both the Discover carousel and the GameList grid render an identical card — the
 * caller supplies the clip via [modifier] (carousel: `maskClip`, grid: `clip`).
 *
 * A long press opens the game's quick look sheet and a right click its context menu, both with the
 * library actions. With [onSelect] both also offer to select the game, to act on several together.
 */
@Composable
fun GameCoverCard(
    game: Game,
    metadata: List<CoverBadge>,
    showTitle: Boolean,
    onClick: (Game) -> Unit,
    modifier: Modifier = Modifier,
    sizeModifier: Modifier = Modifier.width(CoverWidth).height(CoverHeight),
    interactionSource: MutableInteractionSource? = null,
    onSelect: (() -> Unit)? = null,
) {
    var quickLookOpen by remember { mutableStateOf(false) }
    var contextMenuOffset by remember { mutableStateOf<DpOffset?>(null) }
    Box(
        modifier = modifier
            .then(sizeModifier)
            .onContextMenuRequest { contextMenuOffset = it }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onLongClickLabel = stringResource(Res.string.game__quick_look),
                onLongClick = { quickLookOpen = true },
            ) { onClick(game) },
        contentAlignment = Alignment.BottomStart
    ) {
        if (quickLookOpen) GameQuickLookSheet(game, onSelect, onDismiss = { quickLookOpen = false })
        contextMenuOffset?.let { GameContextMenu(game, it, onSelect, onDismiss = { contextMenuOffset = null }) }

        val coverModifier = if (showTitle) Modifier.bottomScrim() else Modifier
        // The cover fills the card so the overlaid title is clipped to the card, not to 150.dp.
        game.CoverImage(coverModifier, sizeModifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            for (badge in metadata) {
                Surface(
                    color = Color.Black.copy(alpha = MetadataScrimAlpha),
                    contentColor = Color.White,
                    shape = MaterialTheme.shapes.small
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        badge.icon?.let { Icon(it, contentDescription = null, modifier = Modifier.size(12.dp)) }
                        for (platform in badge.platforms) {
                            platform.Image(Modifier.size(PlatformLogoSize), tint = LocalContentColor.current)
                        }
                        if (badge.text.isNotEmpty()) Text(text = badge.text, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showTitle,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = game.name,
                overflow = TextOverflow.Ellipsis,
                color = Color.White,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    shadow = Shadow(Color.Black.copy(alpha = TitleShadowAlpha), Offset(0f, 2f), blurRadius = 2f)
                ),
                modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
                maxLines = 1
            )
        }
    }
}

private const val MetadataScrimAlpha = 0.55f
private val PlatformLogoSize = 14.dp
private const val TitleShadowAlpha = 0.6f
private const val ScrimAlpha = 0.7f
private const val ScrimStart = 0.35f

/** Darkens the bottom of an image so white text overlaid on it stays legible. */
fun Modifier.bottomScrim() = drawWithContent {
    drawContent()
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, Color.Black.copy(alpha = ScrimAlpha)),
            startY = size.height * ScrimStart,
            endY = size.height
        )
    )
}
