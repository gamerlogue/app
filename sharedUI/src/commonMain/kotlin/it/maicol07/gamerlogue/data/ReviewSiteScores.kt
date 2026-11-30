package it.maicol07.gamerlogue.data

import kotlinx.serialization.Serializable

/** `games/{id}/review_scores`: the game's averages on each review site, null where it isn't found. */
@Serializable
data class ReviewSiteScores(
    val metacritic: Site? = null,
    val opencritic: Site? = null,
) {
    /** A site's critics' and players' averages; either is null when the site has none. */
    @Serializable
    data class Site(val critics: Score? = null, val users: Score? = null)

    /** An average (0–100), how many reviews or ratings make it, and the page listing them. */
    @Serializable
    data class Score(val score: Double, val count: Int = 0, val url: String)
}
