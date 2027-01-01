package it.maicol07.gamerlogue.ui.views.bulk

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

/** The games (IGDB ids) selected in a list to act on together, in the order they were selected. */
@Stable
class GameSelection(active: Boolean = false, ids: List<Int> = emptyList()) {
    /** Tapping a game selects it instead of opening it. */
    var active by mutableStateOf(active)
        private set
    var ids by mutableStateOf(ids)
        private set

    /** Starts selecting, from [gameId] if any. */
    fun start(gameId: Int? = null) {
        active = true
        if (gameId != null && gameId !in ids) ids = ids + gameId
    }

    /** Deselecting the last game stops selecting. */
    fun toggle(gameId: Int) {
        ids = if (gameId in ids) ids - gameId else ids + gameId
        active = ids.isNotEmpty()
    }

    fun selectAll(gameIds: List<Int>) {
        ids = (ids + gameIds).distinct()
    }

    fun clear() {
        active = false
        ids = emptyList()
    }

    companion object {
        /** The ids, after whether it is active. */
        val Saver = listSaver<GameSelection, Int>(
            save = { listOf(if (it.active) 1 else 0) + it.ids },
            restore = { GameSelection(active = it.first() == 1, ids = it.drop(1)) },
        )
    }
}

@Composable
fun rememberGameSelection(): GameSelection = rememberSaveable(saver = GameSelection.Saver) { GameSelection() }
