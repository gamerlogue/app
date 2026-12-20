package it.maicol07.gamerlogue.ui.views.game.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import at.released.igdbclient.model.Game
import at.released.igdbclient.model.GameTimeToBeat
import it.maicol07.gamerlogue.data.GameSubscription
import it.maicol07.gamerlogue.data.LibraryEntry
import it.maicol07.gamerlogue.data.ReviewSiteScores
import it.maicol07.gamerlogue.data.SiteTimesToBeat
import it.maicol07.gamerlogue.ui.views.game.ReviewStats
import it.maicol07.gamerlogue.ui.views.list.GameListPreset

const val Ratio169 = 16f / 9f

private val ToolbarClearance = 96.dp

/** Width of the reference column beside the main one; the rest of the page is the main column. */
private val SidebarWidth = 480.dp

/** Below this the page is one column: a sidebar would squeeze both halves. */
val DetailTwoColumnWidth = 1200.dp

/**
 * Renders the scrollable content of the Game detail screen for a loaded [game].
 *
 * The sections themselves live next to this file, grouped by concern: `GameRatingSections.kt`,
 * `GameTaxonomySections.kt` and `GameMediaSections.kt`. Each one bails out on its own when the game
 * carries no data for it.
 *
 * With [twoColumns] the sections split into a main column and a reference sidebar instead of one
 * stack. They stay inside the single lazy item so the page keeps one scroll state (the toolbar, the
 * scrollbar and the title hook onto it), and a section that bails out leaves no hole in its column.
 */
@Suppress("LongParameterList")
internal fun LazyListScope.gameDetailContent(
    game: Game,
    editions: List<Game>,
    standaloneContent: List<Game>,
    timeToBeat: GameTimeToBeat?,
    hltbTimes: SiteTimesToBeat.Times?,
    isLoadingHltb: Boolean,
    reviews: List<LibraryEntry>,
    reviewStats: ReviewStats?,
    siteScores: ReviewSiteScores?,
    isLoadingSiteScores: Boolean,
    subscriptions: List<GameSubscription>,
    ownEntry: LibraryEntry?,
    twoColumns: Boolean,
    onReviewClick: (LibraryEntry) -> Unit,
    onAllReviewsClick: () -> Unit,
    onTitleVisibilityChange: (Boolean) -> Unit,
    onGameClick: (Game) -> Unit,
    onPresetClick: (GameListPreset) -> Unit
) {
    // Each section is written once here; the orders below arrange them for one or two columns.
    val ratings: @Composable () -> Unit =
        { GameRatings(game, reviewStats, siteScores, isLoadingSiteScores, onAllReviewsClick) }
    val awards: @Composable () -> Unit = { GameAwards(game) }
    val subscriptionsSection: @Composable () -> Unit = { GameSubscriptions(subscriptions) }
    val reviewsSection: @Composable () -> Unit =
        { GameReviewsSection(reviews, reviewStats, ownEntry, onReviewClick, onAllReviewsClick) }
    val description: @Composable () -> Unit = { GameDescription(game) }
    val media: @Composable () -> Unit = { GameMedia(game) }
    val genresAndThemes: @Composable () -> Unit = { GameGenresAndThemes(game, onPresetClick) }
    val timeToBeatSection: @Composable () -> Unit = { GameTimeToBeatSection(timeToBeat, hltbTimes, isLoadingHltb) }
    val multiplayer: @Composable () -> Unit = { GameMultiplayerDetails(game) }
    val family: @Composable () -> Unit = { GameFamily(game, editions, standaloneContent, onGameClick, onPresetClick) }
    val otherVersions: @Composable () -> Unit = { GameOtherVersions(game, onGameClick) }
    val detailsList: @Composable () -> Unit =
        { GameDetailsList(game, onGameClick = onGameClick, onPresetClick = onPresetClick) }
    val ageRatings: @Composable () -> Unit = { GameAgeRatings(game) }
    val keywords: @Composable () -> Unit = { GameKeywords(game, onPresetClick) }
    val websites: @Composable () -> Unit = { GameWebsites(game) }
    val similarGames: @Composable () -> Unit = { GameSimilarGames(game, onGameClick) }

    item { GameHeader(game, onTitleVisibilityChange, onPresetClick) }
    if (twoColumns) {
        // What the game is and what it looks like on the left; the reference data beside it.
        val main = listOf(awards, reviewsSection, description, media, family, otherVersions, similarGames)
        val sidebar = listOf(
            ratings, subscriptionsSection, timeToBeatSection, genresAndThemes,
            multiplayer, detailsList, ageRatings, keywords, websites,
        )
        item {
            Row(Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) { main.forEach { it() } }
                Column(Modifier.width(SidebarWidth)) { sidebar.forEach { it() } }
            }
        }
    } else {
        // Ordered by the questions a visitor asks: what it is and whether it is good (and what players
        // wrote about it), what it looks like,
        // how it plays, what else belongs to it, its other releases; then reference data, and similar
        // games last as the way out.
        val stacked = listOf(
            ratings, awards, subscriptionsSection, reviewsSection, description, media, genresAndThemes,
            timeToBeatSection, multiplayer, family, otherVersions, detailsList, ageRatings, keywords,
            websites, similarGames,
        )
        stacked.forEach { section -> item { section() } }
    }
    // Room for the floating toolbar, so the last section can scroll clear of it.
    item { Spacer(Modifier.navigationBarsPadding().height(ToolbarClearance)) }
}
