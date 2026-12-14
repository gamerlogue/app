package it.maicol07.gamerlogue.ui.components.game

import androidx.compose.ui.graphics.vector.ImageVector

/** A metadata badge on a [GameCoverCard]: [text], after [icon] when set. */
data class CoverBadge(val text: String, val icon: ImageVector? = null)
