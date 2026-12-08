package it.maicol07.gamerlogue.widgets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.navigation3.runtime.NavKey
import at.released.igdbclient.error.IgdbException
import at.released.igdbclient.model.Game
import at.released.igdbclient.model.IgdbImageSize
import at.released.igdbclient.util.igdbImageUrl
import co.touchlab.kermit.Logger
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.library__section_playing
import gamerlogue.sharedui.generated.resources.widget__failed
import gamerlogue.sharedui.generated.resources.widget__playing_empty
import gamerlogue.sharedui.generated.resources.widget__signed_out
import gamerlogue.sharedui.generated.resources.widget__upcoming_empty
import gamerlogue.sharedui.generated.resources.widget__upcoming_title
import it.maicol07.gamerlogue.core.appIntent
import it.maicol07.gamerlogue.extensions.igdb.detailNavKey
import it.maicol07.gamerlogue.extensions.igdb.releaseDayLabel
import it.maicol07.gamerlogue.services.WidgetGames
import it.maicol07.gamerlogue.ui.navigation.rootTree.RootNavTree
import it.maicol07.spraypaintkt.JsonApiException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.koin.mp.KoinPlatform
import java.io.IOException
import java.net.URI

// A widget's views travel to the launcher as one parcel, bitmaps included: a few covers keep it well under the limit.
private const val MAX_GAMES = 10

/** The games the user is playing; its title opens the library. */
class PlayingWidget : GameListWidget(Res.string.library__section_playing, Res.string.widget__playing_empty) {
    override val opens = RootNavTree.Library

    override suspend fun games(source: WidgetGames) = source.playing()
}

/** The backlog games still to come out, with their release day; its title opens the calendar. */
class UpcomingWidget : GameListWidget(Res.string.widget__upcoming_title, Res.string.widget__upcoming_empty) {
    override val opens = RootNavTree.Calendar

    override suspend fun games(source: WidgetGames) = source.upcoming()

    // Drawn outside any composition of the app's, so the locale cannot be observed through LocalLocale here.
    @Suppress("DEPRECATION")
    override fun detail(game: Game) = game.first_release_date?.let { releaseDayLabel(it.getEpochSecond(), Locale.current) }
}

class PlayingWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = PlayingWidget()
}

class UpcomingWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = UpcomingWidget()
}

/** Redraws every game widget: the system's own refresh is hours apart, so the app asks once the user leaves it. */
suspend fun updateGameWidgets(context: Context) {
    PlayingWidget().updateAll(context)
    UpcomingWidget().updateAll(context)
}

/** A home screen list of library games, each opening its page in the app. */
abstract class GameListWidget(private val title: StringResource, private val empty: StringResource) : GlanceAppWidget() {
    /** Where the title leads. */
    protected abstract val opens: NavKey

    /** The games to list; null when signed out. */
    protected abstract suspend fun games(source: WidgetGames): List<Game>?

    /** The line under a game's name. */
    protected open fun detail(game: Game): String? = null

    private class Entry(val target: RootNavTree.GameDetail, val name: String, val detail: String?, val cover: Bitmap?)

    private sealed interface Loaded {
        data object SignedOut : Loaded

        /** The backend, IGDB or the network failed. */
        data object Failed : Loaded

        class Games(val entries: List<Entry>) : Loaded
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val loaded = load()
        val message = when (loaded) {
            Loaded.SignedOut -> getString(Res.string.widget__signed_out)
            Loaded.Failed -> getString(Res.string.widget__failed)
            is Loaded.Games -> if (loaded.entries.isEmpty()) getString(empty) else null
        }
        val heading = getString(title)
        val entries = (loaded as? Loaded.Games)?.entries.orEmpty()
        provideContent { GlanceTheme { Content(context, heading, message, entries) } }
    }

    private suspend fun load(): Loaded = try {
        val games = games(KoinPlatform.getKoin().get())?.take(MAX_GAMES)
        if (games == null) {
            Loaded.SignedOut
        } else {
            coroutineScope {
                Loaded.Games(games.map { async { Entry(it.detailNavKey, it.name, detail(it), cover(it)) } }.awaitAll())
            }
        }
    } catch (e: IgdbException) {
        failed(e)
    } catch (e: JsonApiException) {
        failed(e)
    } catch (e: IOException) {
        failed(e)
    }

    private fun failed(error: Exception): Loaded {
        Logger.w(error) { "Widget not updated" }
        return Loaded.Failed
    }

    // A cover that does not load leaves its slot empty rather than failing the list.
    private suspend fun cover(game: Game): Bitmap? = game.cover?.image_id?.let { imageId ->
        withContext(Dispatchers.IO) {
            try {
                URI(igdbImageUrl(imageId, IgdbImageSize.COVER_SMALL)).toURL().openStream().use(BitmapFactory::decodeStream)
            } catch (_: IOException) {
                null
            }
        }
    }

    @Composable
    private fun Content(context: Context, heading: String, message: String?, entries: List<Entry>) {
        Column(
            GlanceModifier.fillMaxSize()
                .appWidgetBackground()
                .background(GlanceTheme.colors.widgetBackground)
                .cornerRadius(16.dp)
                .padding(12.dp)
        ) {
            Text(
                heading,
                style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 16.sp, color = GlanceTheme.colors.onSurface),
                modifier = GlanceModifier.fillMaxWidth().padding(bottom = 8.dp).opening(context, opens),
            )
            if (message != null) {
                Text(
                    message,
                    style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant),
                    modifier = GlanceModifier.opening(context, opens),
                )
            } else {
                LazyColumn {
                    items(entries, itemId = { it.target.gameId.toLong() }) { GameRow(context, it) }
                }
            }
        }
    }

    @Composable
    private fun GameRow(context: Context, entry: Entry) {
        Row(
            GlanceModifier.fillMaxWidth().padding(vertical = 4.dp).opening(context, entry.target),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val coverModifier = GlanceModifier.size(width = 36.dp, height = 48.dp).cornerRadius(4.dp)
            if (entry.cover != null) {
                Image(ImageProvider(entry.cover), null, coverModifier, contentScale = ContentScale.Crop)
            } else {
                Spacer(coverModifier.background(GlanceTheme.colors.surfaceVariant))
            }
            Spacer(GlanceModifier.width(12.dp))
            Column {
                Text(entry.name, style = TextStyle(color = GlanceTheme.colors.onSurface), maxLines = 2)
                entry.detail?.let {
                    Text(it, style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp))
                }
            }
        }
    }

    private fun GlanceModifier.opening(context: Context, target: NavKey): GlanceModifier =
        appIntent(context, target)?.let { clickable(actionStartActivity(it)) } ?: this
}
