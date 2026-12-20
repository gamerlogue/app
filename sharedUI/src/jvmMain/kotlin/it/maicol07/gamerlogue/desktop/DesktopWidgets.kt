@file:OptIn(ExperimentalNucleusWidgetApi::class)

package it.maicol07.gamerlogue.desktop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import at.released.igdbclient.model.Game
import co.touchlab.kermit.Logger
import dev.nucleusframework.application.NucleusApplicationScope
import dev.nucleusframework.widget.Column
import dev.nucleusframework.widget.ExperimentalNucleusWidgetApi
import dev.nucleusframework.widget.FontWeight
import dev.nucleusframework.widget.NucleusWidget
import dev.nucleusframework.widget.Row
import dev.nucleusframework.widget.Spacing
import dev.nucleusframework.widget.Text
import dev.nucleusframework.widget.TextSize
import dev.nucleusframework.widget.TextStyle
import dev.nucleusframework.widget.WidgetColor
import dev.nucleusframework.widget.WidgetId
import dev.nucleusframework.widget.WidgetModifier
import dev.nucleusframework.widget.actionOpenUrl
import dev.nucleusframework.widget.clickable
import dev.nucleusframework.widget.fillMaxWidth
import dev.nucleusframework.widget.widgets
import it.maicol07.gamerlogue.core.LibraryChanges
import it.maicol07.gamerlogue.services.WidgetGames
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.toLocalDateTime
import org.koin.compose.koinInject
import org.koin.mp.KoinPlatform
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Instant

const val PLAYING_WIDGET_ID = "PlayingGames"
const val UPCOMING_WIDGET_ID = "UpcomingGames"

private const val MAX_WIDGET_GAMES = 5

/**
 * Registers Gamerlogue's desktop widgets (Windows 11 Widgets Board in AppX/MSIX, macOS WidgetKit).
 * Call at the top of `nucleusApplication` so widget-host launches connect immediately.
 */
fun NucleusApplicationScope.registerDesktopWidgets() {
    widgets {
        widget(PLAYING_WIDGET_ID) { PlayingGamesWidget() }
        widget(UPCOMING_WIDGET_ID) { UpcomingGamesWidget() }
    }
}

/** Triggers a desktop widget refresh whenever the signed-in user's library changes. */
@Composable
fun DesktopWidgetsRefreshEffect() {
    val libraryChanges = koinInject<LibraryChanges>()
    LaunchedEffect(libraryChanges) {
        libraryChanges.changes.collect {
            PlayingGamesWidget().updateAll()
            UpcomingGamesWidget().updateAll()
        }
    }
}

private sealed interface WidgetLoad {
    data object SignedOut : WidgetLoad
    data object Failed : WidgetLoad
    data class Loaded(val games: List<Game>) : WidgetLoad
}

private suspend fun loadGames(fetch: suspend WidgetGames.() -> List<Game>?): WidgetLoad {
    val widgetGames = KoinPlatform.getKoinOrNull()?.get<WidgetGames>() ?: return WidgetLoad.Failed
    return try {
        val games = widgetGames.fetch()
        if (games == null) WidgetLoad.SignedOut else WidgetLoad.Loaded(games.take(MAX_WIDGET_GAMES))
    } catch (e: CancellationException) {
        throw e
    } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
        Logger.w(e) { "Desktop widget load failed" }
        WidgetLoad.Failed
    }
}

class PlayingGamesWidget : NucleusWidget() {
    override suspend fun provideWidget(id: WidgetId) {
        val load = loadGames { playing() }
        provideContent {
            GameListWidgetContent(
                title = "Playing",
                emptyMessage = "No game in progress.",
                load = load,
                showReleaseDate = false,
            )
        }
    }
}

class UpcomingGamesWidget : NucleusWidget() {
    override suspend fun provideWidget(id: WidgetId) {
        val load = loadGames { upcoming() }
        provideContent {
            GameListWidgetContent(
                title = "Upcoming releases",
                emptyMessage = "No upcoming game in your backlog.",
                load = load,
                showReleaseDate = true,
            )
        }
    }
}

@Composable
private fun GameListWidgetContent(
    title: String,
    emptyMessage: String,
    load: WidgetLoad,
    showReleaseDate: Boolean,
) {
    Column(spacing = Spacing.Small) {
        Text(
            text = title,
            style = TextStyle(fontSize = TextSize.Medium, fontWeight = FontWeight.Bold, color = WidgetColor.Accent),
            maxLines = 1,
        )
        when (load) {
            WidgetLoad.SignedOut -> Text(
                text = "Sign in to Gamerlogue to see your library.",
                style = TextStyle(fontSize = TextSize.Small, color = WidgetColor.Subtle),
                maxLines = 2,
            )
            WidgetLoad.Failed -> Text(
                text = "Could not load your library. Open Gamerlogue.",
                style = TextStyle(fontSize = TextSize.Small, color = WidgetColor.Subtle),
                maxLines = 2,
            )
            is WidgetLoad.Loaded -> if (load.games.isEmpty()) {
                Text(
                    text = emptyMessage,
                    style = TextStyle(fontSize = TextSize.Small, color = WidgetColor.Subtle),
                    maxLines = 2,
                )
            } else {
                load.games.forEach { game ->
                    Row(
                        modifier = WidgetModifier.fillMaxWidth().clickable(actionOpenUrl("gamerlogue://game/${game.id}")),
                        spacing = Spacing.Small,
                    ) {
                        Text(
                            text = game.name,
                            style = TextStyle(fontSize = TextSize.Small, color = WidgetColor.Default),
                            maxLines = 1,
                        )
                        if (showReleaseDate) {
                            game.first_release_date?.let { ts ->
                                val date = Instant.fromEpochSeconds(ts.getEpochSecond())
                                    .toLocalDateTime(TimeZoneContext.System.currentTimeZone()).date
                                Text(
                                    text = date.toString(),
                                    style = TextStyle(fontSize = TextSize.Small, color = WidgetColor.Subtle),
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
