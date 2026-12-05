package it.maicol07.gamerlogue.ui.views.list

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import at.released.igdbclient.model.Event
import at.released.igdbclient.model.IgdbImageSize
import at.released.igdbclient.util.igdbImageUrl
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.events__live_stream
import gamerlogue.sharedui.generated.resources.events__reminder_added
import gamerlogue.sharedui.generated.resources.events__reminder_off
import gamerlogue.sharedui.generated.resources.events__reminder_on
import gamerlogue.sharedui.generated.resources.events__reminder_removed
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.LanguageW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.NotificationAddW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.NotificationsActiveW500RoundedFill
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.OpenInNewW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.PlayCircleW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.icons.TwitchSimpleIcons
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.icons.XSimpleIcons
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.icons.YoutubeSimpleIcons
import it.maicol07.gamerlogue.extensions.igdb.dateTimeRangeLabel
import it.maicol07.gamerlogue.services.Reminders
import it.maicol07.gamerlogue.ui.components.layout.LocalSnackbarHostState
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.time.Clock
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.Icons as SimpleIcons

/**
 * Everything IGDB exposes about an event: logo, name, span, description and its links (live stream,
 * socials). Used as the [GameListResults] header when the list
 * is scoped to an event.
 */
@Composable
internal fun EventHeader(event: Event, modifier: Modifier = Modifier) = GameListHeader(
    title = event.name,
    // IGDB's own time zone label, next to the span rendered in the device's zone.
    subtitle = listOfNotNull(event.dateTimeRangeLabel(), event.time_zone.takeIf(String::isNotBlank)).joinToString(" · "),
    description = event.description,
    logoUrl = event.event_logo?.let { igdbImageUrl(it.image_id, IgdbImageSize.LOGO_MEDIUM) },
    links = eventLinks(event, stringResource(Res.string.events__live_stream)),
    modifier = modifier,
) { EventReminderToggle(event) }

/** Asks for a reminder before the event starts ([Reminders]); only where the app notifies, for events still to come. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun EventReminderToggle(event: Event) {
    val reminders = koinInject<Reminders>()
    val followedEvents by reminders.followedEvents.collectAsStateWithLifecycle()
    val startsAt = event.start_time?.getEpochSecond() ?: return
    if (!reminders.isSupported || startsAt <= Clock.System.now().epochSeconds) return
    val followed = event.id in followedEvents
    val snackbar = LocalSnackbarHostState.current
    val scope = rememberCoroutineScope()
    FilledTonalIconToggleButton(
        checked = followed,
        onCheckedChange = {
            reminders.setFollowed(event, it)
            snackbar.currentSnackbarData?.dismiss()
            scope.launch {
                snackbar.showSnackbar(
                    if (it) {
                        getString(Res.string.events__reminder_added, Reminders.EVENT_LEAD.inWholeMinutes)
                    } else {
                        getString(Res.string.events__reminder_removed)
                    }
                )
            }
        },
        shapes = IconButtonDefaults.toggleableShapes(),
    ) {
        Icon(
            if (followed) Icons.NotificationsActiveW500RoundedFill else Icons.NotificationAddW500Rounded,
            contentDescription = stringResource(
                if (followed) Res.string.events__reminder_on else Res.string.events__reminder_off,
            ),
        )
    }
}

/** The event's live stream and social links. */
private fun eventLinks(event: Event, liveStreamLabel: String): List<HeaderLink> = buildList {
    event.live_stream_url.takeIf(String::isNotBlank)?.let { url ->
        add(HeaderLink(url, liveStreamLabel, Icons.PlayCircleW500Rounded))
    }
    for (network in event.event_networks) {
        val url = network.url.ifBlank { continue }
        val type = network.network_type?.name
        add(HeaderLink(url, type ?: url, networkIcon(type)))
    }
}

/** IGDB only defines four network types; anything new falls back to a generic link glyph. */
private fun networkIcon(networkType: String?): ImageVector = when (networkType) {
    "Twitch" -> SimpleIcons.TwitchSimpleIcons
    "YouTube" -> SimpleIcons.YoutubeSimpleIcons
    "Twitter" -> SimpleIcons.XSimpleIcons
    "Official website" -> Icons.LanguageW500Rounded
    else -> Icons.OpenInNewW500Rounded
}
