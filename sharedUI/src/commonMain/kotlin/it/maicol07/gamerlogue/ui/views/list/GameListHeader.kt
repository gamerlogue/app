package it.maicol07.gamerlogue.ui.views.list

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.events__logo
import gamerlogue.sharedui.generated.resources.game__show_less
import gamerlogue.sharedui.generated.resources.game__show_more
import it.maicol07.gamerlogue.extensions.openURL
import it.maicol07.gamerlogue.ui.components.ConnectedButtonGroup
import it.maicol07.gamerlogue.ui.components.RemoteImage
import it.maicol07.gamerlogue.ui.theme.Dimens
import org.jetbrains.compose.resources.stringResource

/** Logo aspect ratio, so the header scales with the pane instead of a fixed height. */
private const val LogoAspectRatio = 16f / 9f

/** Collapsed description length; IGDB descriptions run to several paragraphs. */
private const val DescriptionCollapsedLines = 4

/** One tappable link of a [GameListHeader]. */
internal data class HeaderLink(val url: String, val label: String, val icon: ImageVector)

/**
 * What the game list is scoped to (an event, a company, an engine, a collection, a platform), above its
 * [GameListResults]: logo, name, [subtitle], a collapsible description and the links, each only when there
 * is one. [trailing] sits beside the name.
 */
@Composable
internal fun GameListHeader(
    title: String,
    subtitle: String?,
    description: String,
    logoUrl: String?,
    links: List<HeaderLink>,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) = Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(Dimens.ItemGap)
) {
    val uriHandler = LocalUriHandler.current
    var descriptionExpanded by remember(title) { mutableStateOf(false) }
    var descriptionOverflows by remember(title) { mutableStateOf(false) }

    logoUrl?.let { url ->
        val imageModifier = Modifier
            .fillMaxWidth()
            .aspectRatio(LogoAspectRatio)
            .clip(MaterialTheme.shapes.large)
        RemoteImage(
            url = url,
            contentDescription = stringResource(Res.string.events__logo, title),
            contentScale = ContentScale.Fit,
            modifier = imageModifier,
            loadingModifier = imageModifier
        )
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        SelectionContainer(Modifier.weight(1f)) {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.ItemGap)) {
                Text(title, style = MaterialTheme.typography.headlineSmall)
                subtitle?.takeIf(String::isNotBlank)?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        trailing()
    }
    description.takeIf(String::isNotBlank)?.let {
        SelectionContainer(Modifier.animateContentSize()) {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = if (descriptionExpanded) Int.MAX_VALUE else DescriptionCollapsedLines,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { layout -> if (!descriptionExpanded) descriptionOverflows = layout.hasVisualOverflow },
            )
        }
        // A button rather than a click on the text, which selects it.
        if (descriptionOverflows) {
            TextButton(onClick = { descriptionExpanded = !descriptionExpanded }, shapes = ButtonDefaults.shapes()) {
                Text(stringResource(if (descriptionExpanded) Res.string.game__show_less else Res.string.game__show_more))
            }
        }
    }
    if (links.isNotEmpty()) {
        ConnectedButtonGroup(
            options = links,
            // Links are actions, not a selection, so no button ever stays checked.
            checked = { false },
            onCheckedChange = { link, _ -> uriHandler.openURL(link.url) },
            toggleButtonText = { it.label },
            toggleButtonIcon = { it.icon },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
