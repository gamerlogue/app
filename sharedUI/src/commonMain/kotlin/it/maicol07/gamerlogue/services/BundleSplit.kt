package it.maicol07.gamerlogue.services

import at.released.igdbclient.model.Game
import at.released.igdbclient.model.GameCategoryEnum
import kotlin.math.roundToInt

/** A pack of several games sold as one store app (Kingdom Hearts HD 1.5+2.5 ReMIX): never a library entry itself. */
internal val Game.isBundle: Boolean get() = game_type?.id == GameCategoryEnum.BUNDLE.value.toLong()

/**
 * The ref of each of the [games] of the bundle [ref], by IGDB id. The store knows the bundle only as a whole: its
 * [ExternalGameRef.playedMinutes] is shared out by [weights] (how long each game takes, by IGDB id; null = unknown,
 * so no play time is given), and its review isn't any single game's.
 */
internal fun splitBundle(ref: ExternalGameRef, games: List<Game>, weights: Map<Int, Int>?): Map<Int, ExternalGameRef> {
    val ids = games.map { it.id.toInt() }
    val minutes = ref.playedMinutes?.let { total -> weights?.let { splitMinutes(total, ids.map(it::get)) } }
    return ids.withIndex().associate { (i, id) ->
        id to ref.copy(
            uid = "${ref.uid}#$id",
            gameId = id,
            rating = null,
            review = null,
            playedMinutes = minutes?.get(i),
            bundleUid = ref.uid,
        )
    }
}

/** [total] shared out in proportion to [weights], adding up to it; an unknown weight counts as the average known one. */
internal fun splitMinutes(total: Int, weights: List<Int?>): List<Int> {
    val known = weights.filterNotNull().filter { it > 0 }
    val fallback = if (known.isEmpty()) 1.0 else known.average()
    val shares = weights.map { it?.takeIf { w -> w > 0 }?.toDouble() ?: fallback }
    val sum = shares.sum()
    // Differences of the rounded running totals, so the rounding never adds or loses a minute.
    return shares.runningFold(0.0, Double::plus).map { (total * it / sum).roundToInt() }.zipWithNext { from, to -> to - from }
}
