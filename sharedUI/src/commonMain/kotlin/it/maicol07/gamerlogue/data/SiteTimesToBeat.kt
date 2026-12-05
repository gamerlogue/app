package it.maicol07.gamerlogue.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** `games/{id}/time_to_beat`: the game's completion times on each site, null where it isn't found. */
@Serializable
data class SiteTimesToBeat(val howlongtobeat: Times? = null) {
    /** Average times in seconds; each is null when the site has none yet. */
    @Serializable
    data class Times(
        val main: Int? = null,
        @SerialName("main_extra") val mainExtra: Int? = null,
        val completionist: Int? = null,
    )
}
