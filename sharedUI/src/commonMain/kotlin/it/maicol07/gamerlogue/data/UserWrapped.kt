package it.maicol07.gamerlogue.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * `users/{id}/wrapped?year=`: a year in review. Unlike [UserStats], played times (minutes) count what
 * was played in the year; a game's time from before the server logged it is placed where its dates put it.
 */
@Serializable
data class UserWrapped(
    val year: Int,
    @SerialName("played_time") val playedTime: Int = 0,
    @SerialName("played_games_count") val playedGamesCount: Int = 0,
    /** Most played first, at most five. */
    @SerialName("top_games") val topGames: List<GameTime> = emptyList(),
    /** Twelve months, January first. */
    @SerialName("monthly_played_time") val monthlyPlayedTime: List<Int> = emptyList(),
    /** Most played first; a game on several platforms counts on each. */
    val platforms: List<PlatformTime> = emptyList(),
    @SerialName("added_count") val addedCount: Int = 0,
    @SerialName("started_count") val startedCount: Int = 0,
    /** In completion order. */
    val completed: List<Completion> = emptyList(),
    /** Best first, at most five; 0–100. */
    @SerialName("top_rated") val topRated: List<GameRating> = emptyList(),
    @SerialName("average_rating") val averageRating: Double? = null,
    @SerialName("reviews_count") val reviewsCount: Int = 0,
    /** Twelve months, January first. */
    @SerialName("monthly_activities") val monthlyActivities: List<Int> = emptyList(),
) {
    @Serializable
    data class GameTime(@SerialName("game_id") val gameId: Int, @SerialName("played_time") val playedTime: Int)

    @Serializable
    data class PlatformTime(@SerialName("platform_id") val platformId: Int, @SerialName("played_time") val playedTime: Int)

    @Serializable
    data class Completion(@SerialName("game_id") val gameId: Int, @SerialName("end_date") val endDate: String)

    @Serializable
    data class GameRating(@SerialName("game_id") val gameId: Int, val rating: Double)
}
