package it.maicol07.gamerlogue.ui.views.game.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import at.released.igdbclient.model.Game
import at.released.igdbclient.model.GameTimeToBeat
import com.github.panpf.sketch.SubcomposeAsyncImage
import com.github.panpf.sketch.cache.CachePolicy
import com.github.panpf.sketch.request.ComposableImageRequest
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.common_loading
import gamerlogue.sharedui.generated.resources.game__age_ratings_title
import gamerlogue.sharedui.generated.resources.game__rating_description
import gamerlogue.sharedui.generated.resources.game__ratings_critics
import gamerlogue.sharedui.generated.resources.game__ratings_gamerlogue
import gamerlogue.sharedui.generated.resources.game__ratings_igdb_critics
import gamerlogue.sharedui.generated.resources.game__ratings_igdb_user
import gamerlogue.sharedui.generated.resources.game__ratings_open_reviews
import gamerlogue.sharedui.generated.resources.game__ratings_title
import gamerlogue.sharedui.generated.resources.game__ratings_users
import gamerlogue.sharedui.generated.resources.game__time_to_beat_completionist
import gamerlogue.sharedui.generated.resources.game__time_to_beat_hastly
import gamerlogue.sharedui.generated.resources.game__time_to_beat_main
import gamerlogue.sharedui.generated.resources.game__time_to_beat_main_extra
import gamerlogue.sharedui.generated.resources.game__time_to_beat_source_hltb
import gamerlogue.sharedui.generated.resources.game__time_to_beat_source_igdb
import gamerlogue.sharedui.generated.resources.game_time_to_beat
import gamerlogue.sharedui.generated.resources.settings__service_metacritic
import gamerlogue.sharedui.generated.resources.settings__service_opencritic
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.ArrowForwardW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.FamilyStarW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.InfoW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.OpenInNewW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.StarShineW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.TimerW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.icons.IgdbSimpleIcons
import it.maicol07.gamerlogue.core.AppPreferences
import it.maicol07.gamerlogue.data.ReviewSiteScores
import it.maicol07.gamerlogue.data.SiteTimesToBeat
import it.maicol07.gamerlogue.extensions.igdb.displayTitle
import it.maicol07.gamerlogue.extensions.igdb.formattedCoverUrl
import it.maicol07.gamerlogue.services.ExternalService
import it.maicol07.gamerlogue.ui.components.ConnectedButtonGroup
import it.maicol07.gamerlogue.ui.components.RemoteImage
import it.maicol07.gamerlogue.ui.components.currentRatingScale
import it.maicol07.gamerlogue.ui.theme.Dimens
import it.maicol07.gamerlogue.ui.views.game.ReviewStats
import it.maicol07.gamerlogue.ui.views.settings.categories.icon
import it.maicol07.gamerlogue.ui.views.settings.categories.logoUrl
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.Icons as SimpleIcons

private const val MaxIgdbRating = 100.0
private const val RatingTrackAlpha = 0.16f
private val RatingGaugeSize = 96.dp
private val RatingGaugeStroke = 6.dp
private val LinkIconSize = 16.dp
private val HeaderLoadingSize = 32.dp

private val ConnectedTileGap = 2.dp
private val ConnectedOuterCorner = 24.dp
private val ConnectedInnerCorner = 6.dp

/** Seconds above which a time-to-beat value is a duration rather than a plain hour count. */
private const val SecondsThreshold = 300
private const val SecondsPerHour = 3600
private const val SecondsPerMinute = 60

/**
 * A gauge's source, score (0-100) and count; [url] opens the source's page with the reviews, [onClick]
 * the app's own reviews screen.
 */
private data class Rating(
    val label: StringResource,
    val value: Double,
    val count: Int,
    val url: String? = null,
    val onClick: (() -> Unit)? = null,
)

/**
 * The scores in two groups: the critics' (IGDB, Metacritic, OpenCritic) and the players' (the mean of the
 * Gamerlogue reviews, IGDB, Metacritic). Every gauge opens its reviews: the external sources' their page,
 * Gamerlogue's [onGamerlogueClick]. While the review sites' scores load, each group ends with a placeholder.
 */
@Composable
internal fun GameRatings(
    game: Game,
    reviewStats: ReviewStats?,
    siteScores: ReviewSiteScores?,
    isLoadingSiteScores: Boolean,
    onGamerlogueClick: () -> Unit,
) {
    val igdbUrl = game.url.takeIf { it.isNotBlank() }
    val critics = remember(game, siteScores) {
        listOfNotNull(
            Rating(Res.string.game__ratings_igdb_critics, game.aggregated_rating, game.aggregated_rating_count, igdbUrl)
                .takeIf { game.aggregated_rating > 0.0 },
            siteScores?.metacritic?.critics?.toRating(Res.string.settings__service_metacritic),
            siteScores?.opencritic?.critics?.toRating(Res.string.settings__service_opencritic),
        )
    }
    val users = remember(game, reviewStats, siteScores, onGamerlogueClick) {
        listOfNotNull(
            reviewStats?.averageRating?.let {
                Rating(Res.string.game__ratings_gamerlogue, it, reviewStats.total, onClick = onGamerlogueClick)
            },
            Rating(Res.string.game__ratings_igdb_user, game.rating, game.rating_count, igdbUrl)
                .takeIf { game.rating > 0.0 },
            siteScores?.metacritic?.users?.toRating(Res.string.settings__service_metacritic),
        )
    }
    if (critics.isEmpty() && users.isEmpty() && !isLoadingSiteScores) return

    GameSection(stringResource(Res.string.game__ratings_title), Icons.StarShineW500Rounded) {
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.ItemGap)) {
            RatingGroup(stringResource(Res.string.game__ratings_critics), critics, isLoadingSiteScores)
            RatingGroup(stringResource(Res.string.game__ratings_users), users, isLoadingSiteScores)
        }
    }
}

private fun ReviewSiteScores.Score.toRating(label: StringResource) = Rating(label, score, count, url)

@Composable
private fun RatingGroup(title: String, ratings: List<Rating>, isLoading: Boolean) {
    if (ratings.isEmpty() && !isLoading) return
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            Modifier.padding(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            // Wraps: a phone fits about three gauges.
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                for (rating in ratings) {
                    RatingGauge(rating)
                }
                if (isLoading) LoadingGauge()
            }
        }
    }
}

/** A score (0-100) as a wavy ring around its value on the scale picked in the settings. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RatingGauge(rating: Rating) {
    val (labelRes, value, count, url, onClick) = rating
    val label = stringResource(labelRes)
    val uriHandler = LocalUriHandler.current
    val open = onClick ?: url?.let { { uriHandler.openUri(it) } }
    val scale = currentRatingScale()
    val score = scale.format(value)
    val description = stringResource(Res.string.game__rating_description, label, score, count, scale.max)
    val stroke = with(LocalDensity.current) { Stroke(width = RatingGaugeStroke.toPx(), cap = StrokeCap.Round) }
    val openLabel = stringResource(Res.string.game__ratings_open_reviews)
    // One announcement for the whole gauge; the ring's own progress semantics would read as a running task.
    // The click comes before clearAndSetSemantics, which only clears what follows it.
    Column(
        Modifier
            .clip(MaterialTheme.shapes.large)
            .then(
                if (open == null) Modifier else Modifier.clickable(onClickLabel = openLabel, onClick = open)
            )
            .clearAndSetSemantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(Modifier.size(RatingGaugeSize), contentAlignment = Alignment.Center) {
            CircularWavyProgressIndicator(
                progress = { (value / MaxIgdbRating).toFloat() },
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = RatingTrackAlpha),
                stroke = stroke,
                trackStroke = stroke,
                // A score is not a running task: keep the wave still.
                waveSpeed = 0.dp
            )
            Text(score, style = MaterialTheme.typography.headlineMediumEmphasized)
        }
        // What tells a tappable gauge apart: an arrow to the app's own reviews, the "open in new" to a site's.
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            val linkIcon = when {
                onClick != null -> Icons.ArrowForwardW500Rounded
                url != null -> Icons.OpenInNewW500Rounded
                else -> null
            }
            if (linkIcon != null) Icon(linkIcon, contentDescription = null, Modifier.size(LinkIconSize))
        }
        if (count > 0) {
            Text("($count)", style = MaterialTheme.typography.labelMedium)
        }
    }
}

/** Stands in for the review sites' gauges while they load: the same ring, turning. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LoadingGauge() {
    val loading = stringResource(Res.string.common_loading)
    val stroke = with(LocalDensity.current) { Stroke(width = RatingGaugeStroke.toPx(), cap = StrokeCap.Round) }
    CircularWavyProgressIndicator(
        modifier = Modifier.size(RatingGaugeSize).clearAndSetSemantics { contentDescription = loading },
        color = MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = RatingTrackAlpha),
        stroke = stroke,
        trackStroke = stroke,
    )
}

@Composable
internal fun GameAgeRatings(game: Game) {
    if (game.age_ratings.isEmpty()) return

    val validRatings = remember(game) {
        game.age_ratings.mapNotNull { ageRating ->
            val title = ageRating.displayTitle()
            val logoUrl = ageRating.formattedCoverUrl()
            if (title != null || logoUrl != null) {
                ageRating to title.orEmpty()
            } else {
                null
            }
        }.distinctBy { it.second.ifEmpty { it.first.id.toString() } }
    }
    if (validRatings.isEmpty()) return

    GameSection(stringResource(Res.string.game__age_ratings_title), Icons.FamilyStarW500Rounded) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Dimens.ItemGap),
            verticalArrangement = Arrangement.spacedBy(Dimens.ItemGap),
            modifier = Modifier.fillMaxWidth()
        ) {
            for ((ageRating, title) in validRatings) {
                val logoUrl = ageRating.formattedCoverUrl()
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = MaterialTheme.shapes.large
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        if (!logoUrl.isNullOrBlank()) {
                            RemoteImage(
                                url = logoUrl,
                                contentDescription = title,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(MaterialTheme.shapes.extraSmall)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.InfoW500Rounded,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        if (title.isNotBlank()) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

private enum class TimeToBeatSource(val label: StringResource, val icon: ImageVector, val logoUrl: String?) {
    IGDB(Res.string.game__time_to_beat_source_igdb, SimpleIcons.IgdbSimpleIcons, null),
    HLTB(
        Res.string.game__time_to_beat_source_hltb,
        ExternalService.HOWLONGTOBEAT.icon(),
        ExternalService.HOWLONGTOBEAT.logoUrl()
    ),
}

/** The source's brand logo, sized as a toggle button icon; the bundled glyph stands in while a remote one loads. */
@Composable
private fun TimeToBeatSourceLogo(source: TimeToBeatSource) {
    val glyph = @Composable {
        Icon(source.icon, contentDescription = null, modifier = Modifier.size(ToggleButtonDefaults.IconSize))
    }
    if (source.logoUrl == null) {
        glyph()
    } else {
        SubcomposeAsyncImage(
            ComposableImageRequest(source.logoUrl) {
                resultCachePolicy(CachePolicy.DISABLED) // Same workaround as RemoteImage (sketch issue 295)
            },
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(ToggleButtonDefaults.IconSize),
            loading = { glyph() },
            error = { glyph() },
        )
    }
}

/**
 * IGDB's and HowLongToBeat's times, with a toggle between them in the header when both have some. The last
 * picked source is remembered across games; a game without its times falls back to the other one. While
 * HowLongToBeat's times load, a loading indicator stands in for the toggle (or for the tiles, if IGDB has none).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun GameTimeToBeatSection(timeToBeat: GameTimeToBeat?, hltb: SiteTimesToBeat.Times?, isLoadingHltb: Boolean) {
    // Shortest to longest, so the connected tiles read as a progression.
    val sources = buildMap {
        timeToBeat?.let {
            put(
                TimeToBeatSource.IGDB,
                timeTiles(
                    Res.string.game__time_to_beat_hastly to it.hastily,
                    Res.string.game__time_to_beat_main to it.normally,
                    Res.string.game__time_to_beat_completionist to it.completely,
                )
            )
        }
        hltb?.let {
            put(
                TimeToBeatSource.HLTB,
                timeTiles(
                    Res.string.game__time_to_beat_main to it.main,
                    Res.string.game__time_to_beat_main_extra to it.mainExtra,
                    Res.string.game__time_to_beat_completionist to it.completionist,
                )
            )
        }
    }.filterValues { it.isNotEmpty() }
    if (sources.isEmpty() && !isLoadingHltb) return
    val preferences = koinInject<AppPreferences>()
    var preferred by rememberSaveable { mutableStateOf(preferences.timeToBeatSource) }
    val selected = sources.keys.find { it.name == preferred } ?: sources.keys.firstOrNull()
    val entries = selected?.let(sources::getValue).orEmpty()
    val loading = stringResource(Res.string.common_loading)

    GameSection(
        stringResource(Res.string.game_time_to_beat),
        Icons.TimerW500Rounded,
        headerTrailing = if (isLoadingHltb && sources.isNotEmpty()) {
            {
                LoadingIndicator(
                    Modifier.size(HeaderLoadingSize)
                        .clearAndSetSemantics { contentDescription = loading }
                )
            }
        } else if (sources.size > 1) {
            {
                ConnectedButtonGroup(
                    options = sources.keys.toList(),
                    checked = { it == selected },
                    onCheckedChange = { source, checked ->
                        if (checked) {
                            preferred = source.name
                            preferences.timeToBeatSource = source.name
                        }
                    },
                    toggleButtonText = { stringResource(it.label) },
                    toggleButtonLeading = { TimeToBeatSourceLogo(it) },
                )
            }
        } else {
            null
        },
    ) {
        if (entries.isEmpty()) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                LoadingIndicator(Modifier.clearAndSetSemantics { contentDescription = loading })
            }
            return@GameSection
        }
        Row(
            Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(ConnectedTileGap)
        ) {
            entries.forEachIndexed { index, (label, value) ->
                TimeToBeatTile(
                    label = stringResource(label),
                    value = value,
                    shape = connectedTileShape(first = index == 0, last = index == entries.lastIndex),
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
        }
    }
}

/** Rounded outer ends, tight inner joints: the connected-group look of expressive button groups. */
private fun connectedTileShape(first: Boolean, last: Boolean) = RoundedCornerShape(
    topStart = if (first) ConnectedOuterCorner else ConnectedInnerCorner,
    bottomStart = if (first) ConnectedOuterCorner else ConnectedInnerCorner,
    topEnd = if (last) ConnectedOuterCorner else ConnectedInnerCorner,
    bottomEnd = if (last) ConnectedOuterCorner else ConnectedInnerCorner,
)

@Composable
private fun TimeToBeatTile(label: String, value: String, shape: Shape, modifier: Modifier) = Surface(
    color = MaterialTheme.colorScheme.tertiaryContainer,
    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
    shape = shape,
    modifier = modifier
) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(value, style = MaterialTheme.typography.titleLargeEmphasized)
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

private fun timeTiles(vararg times: Pair<StringResource, Int?>) =
    times.mapNotNull { (label, seconds) -> formatTimeToBeat(seconds)?.let { label to it } }

private fun formatTimeToBeat(valNum: Int?): String? {
    if (valNum == null || valNum <= 0) return null
    return if (valNum > SecondsThreshold) {
        val hrs = valNum / SecondsPerHour
        val mins = (valNum % SecondsPerHour) / SecondsPerMinute
        when {
            hrs > 0 && mins > 0 -> "${hrs}h ${mins}m"
            hrs > 0 -> "${hrs}h"
            else -> "${mins}m"
        }
    } else {
        "${valNum}h"
    }
}
