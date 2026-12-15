package it.maicol07.gamerlogue.data

import kotlinx.serialization.Serializable

/**
 * One item of `games/{id}/subscriptions`: a subscription [service] whose catalog includes the game, and the
 * [tiers] that do. Both are kept as the server's ids, so services and tiers added later are read, not refused.
 */
@Serializable
data class GameSubscription(val service: String, val tiers: List<String>)
