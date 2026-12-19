package it.maicol07.gamerlogue.ui.components.game

import androidx.compose.ui.graphics.vector.ImageVector
import at.released.igdbclient.model.Platform

/** A metadata badge on a [GameCoverCard]: [text], after [icon] and the logos of [platforms] when set. */
data class CoverBadge(val text: String, val icon: ImageVector? = null, val platforms: List<Platform> = emptyList())
