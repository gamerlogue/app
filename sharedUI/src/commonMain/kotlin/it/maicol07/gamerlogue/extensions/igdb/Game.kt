package it.maicol07.gamerlogue.extensions.igdb

import at.released.igdbclient.model.Artwork
import at.released.igdbclient.model.Game
import at.released.igdbclient.model.GameCategoryEnum
import it.maicol07.gamerlogue.ui.navigation.rootTree.RootNavTree
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import net.sergeych.sprintf.sprintf
import kotlin.time.Clock
import kotlin.time.Instant

/** Artworks that picture the game, without its bare logos; needs [ARTWORKS_TYPE_FIELD] in the query. */
val Game.mediaArtworks: List<Artwork> get() = artworks.filterNot { it.isLogo }

/** Names and abbreviations used to match these IGDB platforms against a tracker's own catalog. */
val Game.platformNames: Map<Int, List<String>>
    get() = platforms.associate { platform ->
        platform.id.toInt() to listOf(platform.name, platform.abbreviation).filter(String::isNotBlank)
    }

/**
 * The detail destination for this game, carrying the cover and name so the target screen can draw
 * its header before the full game is fetched.
 */
val Game.detailNavKey: RootNavTree.GameDetail
    get() = RootNavTree.GameDetail(
        gameId = id.toInt(),
        coverImageId = cover?.image_id,
        gameName = name,
    )

/**
 * Whether the game is already out. Needs `first_release_date` among the fetched fields: a missing
 * date reads as unreleased (TBA), so a thinner field list would lock the game to the backlog.
 */
fun Game.isReleased(): Boolean =
    first_release_date?.let { it.getEpochSecond() <= Clock.System.now().epochSeconds } ?: false

/** The day of `first_release_date`, read in UTC: IGDB stores release days as UTC midnights. Null when TBA. */
val Game.releaseDay: LocalDate?
    get() = first_release_date?.let { Instant.fromEpochSeconds(it.getEpochSecond()).toLocalDateTime(TimeZone.UTC).date }

/**
 * The game a library entry is keyed by: the base game for an edition, the game itself otherwise.
 * Needs `version_parent.id` among the fetched fields, or an edition reads as a base game.
 */
val Game.baseGameId: Int
    get() = (version_parent ?: this).id.toInt()

/**
 * Bundles and minor add-ons (DLC, packs, updates): they belong on their game's page, not in a list of
 * games. Expansions stay, since they are played and tracked on their own.
 */
val BUNDLE_OR_ADDON_GAME_TYPES: List<GameCategoryEnum> =
    listOf(GameCategoryEnum.DLC_ADDON, GameCategoryEnum.BUNDLE, GameCategoryEnum.PACK, GameCategoryEnum.UPDATE)

/**
 * Whether the game belongs in a list of games: neither an edition nor one of the [BUNDLE_OR_ADDON_GAME_TYPES].
 * Needs `game_type` and `version_parent` among the fetched fields, or every game passes.
 */
val Game.isBaseGame: Boolean
    get() = version_parent == null && BUNDLE_OR_ADDON_GAME_TYPES.none { it.value.toLong() == game_type?.id }

/** Game types that are never a library entry: a bundle stands for several games, packs aren't played on their own.
 *  DLCs and the [STANDALONE_CONTENT_GAME_TYPES] can be, like on a game's page. */
val NON_LIBRARY_GAME_TYPES: List<GameCategoryEnum> =
    listOf(GameCategoryEnum.BUNDLE, GameCategoryEnum.PACK)

/**
 * Content tied to a base game (through `parent_game`) but played on its own. Unlike DLCs and expansions, IGDB has no
 * field on the base game listing them, so its page queries them by type.
 */
val STANDALONE_CONTENT_GAME_TYPES: List<GameCategoryEnum> =
    listOf(GameCategoryEnum.EPISODE, GameCategoryEnum.SEASON, GameCategoryEnum.UPDATE, GameCategoryEnum.MOD)

/** IGDB ratings are 0-100. */
private const val RATING_TO_SCORE = 10

/** Score (0-10) with one decimal, or null when the game has no rating. */
fun Game.ratingScore(): String? = rating.takeIf { it > 0.0 }?.let { "%.1f".sprintf(it / RATING_TO_SCORE) }

/** Star + score (0-10), or null when the game has no rating. */
fun Game.ratingLabel(): String? = ratingScore()?.let { "★ $it" }

/** These games in the order of [ids]: IGDB ignores the order of an `id = (...)` filter. */
fun List<Game>.sortedByIds(ids: List<Int>): List<Game> {
    val rank = ids.withIndex().associate { (index, id) -> id.toLong() to index }
    return sortedBy { rank.getValue(it.id) }
}
