package it.maicol07.gamerlogue.ui.views.game.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import at.released.igdbclient.model.Collection
import at.released.igdbclient.model.Game
import at.released.igdbclient.model.GameCategoryEnum
import at.released.igdbclient.model.GameVideo
import at.released.igdbclient.model.IgdbImageSize
import at.released.igdbclient.model.ReleaseDate
import at.released.igdbclient.model.Website
import at.released.igdbclient.util.igdbImageUrl
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.game__bundles_title
import gamerlogue.sharedui.generated.resources.game__collections_title
import gamerlogue.sharedui.generated.resources.game__description_title
import gamerlogue.sharedui.generated.resources.game__dlcs_expansions_title
import gamerlogue.sharedui.generated.resources.game__editions_title
import gamerlogue.sharedui.generated.resources.game__episodes_title
import gamerlogue.sharedui.generated.resources.game__expanded_games_title
import gamerlogue.sharedui.generated.resources.game__mods_title
import gamerlogue.sharedui.generated.resources.game__no_description
import gamerlogue.sharedui.generated.resources.game__parent_games_title
import gamerlogue.sharedui.generated.resources.game__ports_title
import gamerlogue.sharedui.generated.resources.game__remakes_remasters_title
import gamerlogue.sharedui.generated.resources.game__seasons_title
import gamerlogue.sharedui.generated.resources.game__show_less
import gamerlogue.sharedui.generated.resources.game__show_more
import gamerlogue.sharedui.generated.resources.game__similar_games_title
import gamerlogue.sharedui.generated.resources.game__standalone_expansions_title
import gamerlogue.sharedui.generated.resources.game__stores_title
import gamerlogue.sharedui.generated.resources.game__storyline_title
import gamerlogue.sharedui.generated.resources.game__updates_title
import gamerlogue.sharedui.generated.resources.game__websites_title
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.Book4W500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.CalendarMonthW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.CategoryW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.CodeW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.DescriptionW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.DevicesW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.ExploreW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.Inventory2W500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.JoystickW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.LanguageW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.LayersW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.OpenInNewW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.PlayCircleW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.RefreshW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.StorefrontW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.StyleW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.SyncW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.icons.AndroidSimpleIcons
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.icons.AppleSimpleIcons
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.icons.DiscordSimpleIcons
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.icons.EpicgamesSimpleIcons
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.icons.FacebookSimpleIcons
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.icons.FandomSimpleIcons
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.icons.GogdotcomSimpleIcons
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.icons.InstagramSimpleIcons
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.icons.PlaystationSimpleIcons
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.icons.RedditSimpleIcons
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.icons.SteamSimpleIcons
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.icons.TwitchSimpleIcons
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.icons.WikipediaSimpleIcons
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.icons.XSimpleIcons
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.icons.YoutubeSimpleIcons
import io.github.kingsword09.symbolcraft.symbols.icons.svgl.icons.XboxSvgl
import it.maicol07.gamerlogue.extensions.igdb.STANDALONE_CONTENT_GAME_TYPES
import it.maicol07.gamerlogue.extensions.igdb.displayDate
import it.maicol07.gamerlogue.extensions.igdb.isBaseGame
import it.maicol07.gamerlogue.extensions.igdb.localizedName
import it.maicol07.gamerlogue.extensions.igdb.mediaArtworks
import it.maicol07.gamerlogue.ui.components.ConnectedActionButtonGroup
import it.maicol07.gamerlogue.ui.components.GameCoverCarousel
import it.maicol07.gamerlogue.ui.components.RemoteImage
import it.maicol07.gamerlogue.ui.components.game.CoverBadge
import it.maicol07.gamerlogue.ui.components.game.GameBannerImage
import it.maicol07.gamerlogue.ui.components.game.GameCoverCard
import it.maicol07.gamerlogue.ui.components.game.Ratio169
import it.maicol07.gamerlogue.ui.components.imageviewer.FullscreenImageViewer
import it.maicol07.gamerlogue.ui.components.social.TranslateButton
import it.maicol07.gamerlogue.ui.components.social.rememberTranslatable
import it.maicol07.gamerlogue.ui.theme.Dimens
import it.maicol07.gamerlogue.ui.views.discover.SeeAllButton
import it.maicol07.gamerlogue.ui.views.list.GameListPreset
import it.maicol07.gamerlogue.ui.views.list.GameListPresetType
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import io.github.kingsword09.symbolcraft.symbols.icons.`simple-icons`.Icons as SimpleIconsRoot
import io.github.kingsword09.symbolcraft.symbols.icons.svgl.Icons as SvglIconsRoot

private val MediaItemWidth = 200.dp
private val RelatedItemWidth = 120.dp
private val RelatedCarouselHeight = 180.dp
private const val CollapsedTextLines = 5

internal fun gameMediaImageIds(game: Game): List<String> =
    game.mediaArtworks.map { it.image_id } + game.screenshots.map { it.image_id }

/** Videos, artworks and screenshots in one carousel, with a fullscreen viewer for the images. */
@Composable
internal fun GameMedia(game: Game) {
    val images = remember(game) { gameMediaImageIds(game) }
    val videos = game.videos
    if (videos.isEmpty() && images.isEmpty()) return

    var showViewer by remember { mutableStateOf(false) }
    var initialViewerIndex by remember { mutableIntStateOf(0) }
    val uriHandler = LocalUriHandler.current

    GameCoverCarousel(
        itemCount = videos.size + images.size,
        preferredItemWidth = MediaItemWidth,
        modifier = Modifier.padding(top = SectionSpacing).wrapContentHeight()
    ) { i ->
        val itemModifier = Modifier
            .maskClip(MaterialTheme.shapes.extraLarge)
            .aspectRatio(Ratio169)

        if (i < videos.size) {
            VideoThumbnail(
                videos[i],
                game,
                onPlay = { videoId ->
                    val _ = runCatching { uriHandler.openUri("https://www.youtube.com/watch?v=$videoId") }
                },
                modifier = itemModifier,
            )
        } else {
            val imageIndex = i - videos.size
            GameBannerImage(
                images[imageIndex],
                itemModifier.clickable {
                    initialViewerIndex = imageIndex
                    showViewer = true
                }
            )
        }
    }

    if (showViewer) {
        FullscreenImageViewer(
            imagesCount = images.size,
            imageUrl = { page -> igdbImageUrl(images[page], IgdbImageSize.H1080P) },
            initialPage = initialViewerIndex,
            onDismissRequest = { showViewer = false },
            // 1080p: zooming in enlarges the decoded bitmap, so start from the largest IGDB size.
            imageContent = { page, modifier ->
                GameBannerImage(images[page], modifier.aspectRatio(Ratio169), size = IgdbImageSize.H1080P)
            },
            thumbnailContent = { page, modifier ->
                GameBannerImage(images[page], modifier.aspectRatio(Ratio169), size = IgdbImageSize.SCREENSHOT_MEDIUM)
            }
        )
    }
}

@Composable
private fun VideoThumbnail(
    video: GameVideo,
    game: Game,
    onPlay: (videoId: String) -> Unit,
    modifier: Modifier,
) {
    val videoId = video.video_id
    Box(
        modifier = modifier.clickable { if (videoId.isNotBlank()) onPlay(videoId) },
        contentAlignment = Alignment.Center
    ) {
        RemoteImage(
            url = "https://img.youtube.com/vi/$videoId/hqdefault.jpg",
            contentDescription = video.name.ifBlank { game.name },
            modifier = Modifier.fillMaxWidth().aspectRatio(Ratio169)
        )
        Surface(
            color = Color.Black.copy(alpha = 0.6f),
            shape = MaterialTheme.shapes.small
        ) {
            Icon(
                Icons.PlayCircleW500Rounded,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.padding(8.dp)
            )
        }
    }
}

@Composable
internal fun GameDescription(game: Game) {
    val summary = game.summary.takeIf { it.isNotBlank() }
    val storyline = game.storyline.takeIf { it.isNotBlank() }

    // The description section also carries the "no description" note when the game has no text at all.
    if (summary != null || storyline == null) {
        GameSection(stringResource(Res.string.game__description_title), Icons.DescriptionW500Rounded) {
            if (summary != null) {
                ExpandableText(summary)
            } else {
                Text(
                    stringResource(Res.string.game__no_description),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
    if (storyline != null) {
        GameSection(stringResource(Res.string.game__storyline_title), Icons.Book4W500Rounded) {
            ExpandableText(storyline)
        }
    }
}

/** Long text in a card, clamped to a few lines with a toggle when it does not fit. */
@Composable
private fun ExpandableText(text: String) = Surface(
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = MaterialTheme.shapes.extraLarge
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var overflows by remember { mutableStateOf(false) }
    val translatable = rememberTranslatable(remember(text) { listOf(text) })
    Column(
        Modifier
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec())
    ) {
        SelectionContainer {
            Text(
                translatable.texts.single(),
                style = MaterialTheme.typography.bodyLarge,
                maxLines = if (expanded) Int.MAX_VALUE else CollapsedTextLines,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { if (!expanded) overflows = it.hasVisualOverflow }
            )
        }
        FlowRow(Modifier.fillMaxWidth(), itemVerticalAlignment = Alignment.CenterVertically) {
            TranslateButton(translatable)
            Spacer(Modifier.weight(1f))
            if (overflows) {
                TextButton(onClick = { expanded = !expanded }, shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(if (expanded) Res.string.game__show_less else Res.string.game__show_more))
                }
            }
        }
    }
}

/** The game's links in two rows: where to buy it, then everything else. */
@Composable
internal fun GameWebsites(game: Game) {
    val (stores, resources) = remember(game.websites) {
        game.websites.filter { it.url.isNotBlank() }.partition { websiteInfo(it.url).isStore }
    }
    WebsitesSection(Res.string.game__stores_title, Icons.StorefrontW500Rounded, stores)
    WebsitesSection(Res.string.game__websites_title, Icons.LanguageW500Rounded, resources)
}

@Composable
private fun WebsitesSection(titleRes: StringResource, icon: ImageVector, websites: List<Website>) {
    if (websites.isEmpty()) return
    val uriHandler = LocalUriHandler.current
    GameSection(stringResource(titleRes), icon) {
        ConnectedActionButtonGroup(
            options = websites,
            onClick = { website ->
                val url = website.url
                val formattedUrl = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
                val _ = runCatching { uriHandler.openUri(formattedUrl) }
            },
            buttonText = { website -> websiteInfo(website.url).label },
            buttonIcon = { website -> websiteInfo(website.url).icon },
            trailingIcon = Icons.OpenInNewW500Rounded
        )
    }
}

internal class WebsiteInfo(val label: String, val icon: ImageVector, val isStore: Boolean = false)

/** Label and icon for a store/social/media URL; falls back to the bare domain. */
private val WEBSITE_INFO: List<Pair<List<String>, WebsiteInfo>> = listOf(
    listOf("steampowered.com", "steam.com") to WebsiteInfo("Steam", SimpleIconsRoot.SteamSimpleIcons, isStore = true),
    listOf("gog.com") to WebsiteInfo("GOG", SimpleIconsRoot.GogdotcomSimpleIcons, isStore = true),
    listOf("epicgames.com") to WebsiteInfo("Epic Games", SimpleIconsRoot.EpicgamesSimpleIcons, isStore = true),
    listOf("playstation.com") to WebsiteInfo("PlayStation", SimpleIconsRoot.PlaystationSimpleIcons, isStore = true),
    listOf("xbox.com", "microsoft.com") to WebsiteInfo("Xbox", SvglIconsRoot.XboxSvgl, isStore = true),
    listOf("nintendo.com") to WebsiteInfo("Nintendo", Icons.JoystickW500Rounded, isStore = true),
    listOf("apple.com") to WebsiteInfo("App Store", SimpleIconsRoot.AppleSimpleIcons, isStore = true),
    listOf("play.google.com") to WebsiteInfo("Google Play", SimpleIconsRoot.AndroidSimpleIcons, isStore = true),
    listOf("facebook.com", "fb.com") to WebsiteInfo("Facebook", SimpleIconsRoot.FacebookSimpleIcons),
    listOf("fandom.com", "wikia.com", "wikia.org") to WebsiteInfo("Fandom", SimpleIconsRoot.FandomSimpleIcons),
    listOf("instagram.com") to WebsiteInfo("Instagram", SimpleIconsRoot.InstagramSimpleIcons),
    listOf("x.com", "twitter.com") to WebsiteInfo("X", SimpleIconsRoot.XSimpleIcons),
    listOf("twitch.tv", "twitch.com") to WebsiteInfo("Twitch", SimpleIconsRoot.TwitchSimpleIcons),
    listOf("wikipedia.org") to WebsiteInfo("Wikipedia", SimpleIconsRoot.WikipediaSimpleIcons),
    listOf("reddit.com") to WebsiteInfo("Reddit", SimpleIconsRoot.RedditSimpleIcons),
    listOf("discord.gg", "discord.com") to WebsiteInfo("Discord", SimpleIconsRoot.DiscordSimpleIcons),
    listOf("youtube.com", "youtu.be") to WebsiteInfo("YouTube", SimpleIconsRoot.YoutubeSimpleIcons),
)

internal fun websiteInfo(url: String): WebsiteInfo {
    val lower = url.lowercase()
    return WEBSITE_INFO.firstOrNull { (domains, _) -> domains.any { it in lower } }?.second
        ?: WebsiteInfo(cleanDomain(url), Icons.LanguageW500Rounded)
}

private fun cleanDomain(url: String): String {
    val host = url.substringAfter("://").substringBefore("/")
    val domain = host.removePrefix("www.").removePrefix("m.")
    return if (domain.isNotBlank()) domain.replaceFirstChar { it.uppercase() } else "Website"
}

/** Title and icon of the carousel of each of the [STANDALONE_CONTENT_GAME_TYPES], in page order. */
private val STANDALONE_CONTENT_CAROUSELS: Map<GameCategoryEnum, Pair<StringResource, ImageVector>> = mapOf(
    GameCategoryEnum.EPISODE to (Res.string.game__episodes_title to Icons.PlayCircleW500Rounded),
    GameCategoryEnum.SEASON to (Res.string.game__seasons_title to Icons.CalendarMonthW500Rounded),
    GameCategoryEnum.UPDATE to (Res.string.game__updates_title to Icons.SyncW500Rounded),
    GameCategoryEnum.MOD to (Res.string.game__mods_title to Icons.CodeW500Rounded),
)

/** The game's own editions and add-ons, then the series it belongs to. */
@Composable
internal fun GameFamily(
    game: Game,
    editions: List<Game>,
    standaloneContent: List<Game>,
    onGameClick: (Game) -> Unit,
    onPresetClick: (GameListPreset) -> Unit,
) {
    val dlcsAndExpansions = remember(game) { (game.dlcs + game.expansions).distinctBy { it.id } }
    val contentByType = remember(standaloneContent) { standaloneContent.groupBy { it.game_type?.id } }
    // The rest of each series in release order; the game itself is the page being shown, undated games go last.
    val collections = remember(game) {
        game.collections
            .map { collection ->
                collection to collection.games
                    .filter { it.id != game.id && it.isBaseGame }
                    .sortedWith(compareBy(nullsLast()) { it.first_release_date?.getEpochSecond() })
            }
            .filter { (_, games) -> games.isNotEmpty() }
    }

    RelatedGameCarousel(Res.string.game__editions_title, Icons.StyleW500Rounded, editions, onGameClick)
    RelatedGameCarousel(
        Res.string.game__dlcs_expansions_title,
        Icons.Inventory2W500Rounded,
        dlcsAndExpansions,
        onGameClick
    )
    STANDALONE_CONTENT_CAROUSELS.forEach { (type, carousel) ->
        val (titleRes, icon) = carousel
        RelatedGameCarousel(titleRes, icon, contentByType[type.value.toLong()].orEmpty(), onGameClick)
    }
    GameCollections(collections, onGameClick, onPresetClick)
}

/** Other releases of the same game: remakes, ports, bigger or bundled versions, and its parents. */
@Composable
internal fun GameOtherVersions(game: Game, onGameClick: (Game) -> Unit) {
    val remakesAndRemasters = remember(game) { (game.remakes + game.remasters).distinctBy { it.id } }
    val ports = remember(game) { game.ports.distinctBy { it.id } }
    val standaloneExpansions = remember(game) { game.standalone_expansions.distinctBy { it.id } }
    val expandedVersions = remember(game) { game.expanded_games.distinctBy { it.id } }
    val bundles = remember(game) { game.bundles.distinctBy { it.id } }
    // A single parent game is already shown by the header, so it only earns a carousel when there are several.
    val parentGames = remember(game) {
        listOfNotNull(game.parent_game, game.version_parent).distinctBy { it.id }.takeIf { it.size > 1 }.orEmpty()
    }

    RelatedGameCarousel(
        Res.string.game__remakes_remasters_title,
        Icons.RefreshW500Rounded,
        remakesAndRemasters,
        onGameClick
    )
    RelatedGameCarousel(Res.string.game__ports_title, Icons.DevicesW500Rounded, ports, onGameClick)
    RelatedGameCarousel(
        Res.string.game__standalone_expansions_title,
        Icons.LayersW500Rounded,
        standaloneExpansions,
        onGameClick
    )
    RelatedGameCarousel(Res.string.game__expanded_games_title, Icons.CategoryW500Rounded, expandedVersions, onGameClick)
    RelatedGameCarousel(Res.string.game__bundles_title, Icons.Inventory2W500Rounded, bundles, onGameClick)
    RelatedGameCarousel(Res.string.game__parent_games_title, Icons.JoystickW500Rounded, parentGames, onGameClick)
}

/** Last on the page: the way out toward other games. */
@Composable
internal fun GameSimilarGames(game: Game, onGameClick: (Game) -> Unit) {
    val similarGames = remember(game) { game.similar_games.distinctBy { it.id } }
    RelatedGameCarousel(Res.string.game__similar_games_title, Icons.ExploreW500Rounded, similarGames, onGameClick)
}

@Composable
private fun RelatedGameCarousel(
    titleRes: StringResource,
    icon: ImageVector,
    gamesList: List<Game>,
    onGameClick: (Game) -> Unit
) {
    if (gamesList.isEmpty()) return
    Column(
        Modifier.padding(top = SectionSpacing),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionHeader(stringResource(titleRes), icon, Modifier.padding(horizontal = Dimens.ScreenPadding))
        RelatedGamesRow(gamesList, onGameClick)
    }
}

/**
 * Every series the game belongs to, each with its name, type, games and a way to list them all,
 * grouped in one tonal card like the events block on Discover.
 */
@Composable
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun GameCollections(
    collections: List<Pair<Collection, List<Game>>>,
    onGameClick: (Game) -> Unit,
    onPresetClick: (GameListPreset) -> Unit,
) {
    if (collections.isEmpty()) return
    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.fillMaxWidth().padding(start = Dimens.ItemGap, end = Dimens.ItemGap, top = SectionSpacing)
    ) {
        Column(
            modifier = Modifier.padding(vertical = Dimens.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(Dimens.SectionGap)
        ) {
            SectionHeader(
                stringResource(Res.string.game__collections_title),
                Icons.CategoryW500Rounded,
                Modifier.padding(horizontal = Dimens.ScreenPadding)
            )
            for ((collection, gamesList) in collections) {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.ItemGap)) {
                    Row(Modifier.padding(horizontal = Dimens.ScreenPadding), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(collection.name, style = MaterialTheme.typography.titleMediumEmphasized)
                            collection.type?.localizedName?.takeIf { it.isNotBlank() }?.let {
                                Text(it, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        SeeAllButton {
                            onPresetClick(GameListPreset(GameListPresetType.COLLECTION, collection.id.toInt(), collection.name))
                        }
                    }
                    RelatedGamesRow(gamesList, onGameClick)
                }
            }
        }
    }
}

@Composable
private fun RelatedGamesRow(gamesList: List<Game>, onGameClick: (Game) -> Unit) =
    GameCoverCarousel(
        itemCount = gamesList.size,
        preferredItemWidth = RelatedItemWidth,
        modifier = Modifier.height(RelatedCarouselHeight)
    ) { index ->
        val relatedGame = gamesList[index]
        val metadata = ReleaseDate(date = relatedGame.first_release_date).displayDate()
        GameCoverCard(
            game = relatedGame,
            metadata = listOf(CoverBadge(metadata)),
            showTitle = true,
            showStatus = true,
            modifier = Modifier.maskClip(MaterialTheme.shapes.extraLarge),
            onClick = onGameClick
        )
    }
