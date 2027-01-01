package it.maicol07.gamerlogue.core

import it.maicol07.gamerlogue.data.GameLibraryStatus
import it.maicol07.gamerlogue.data.LibraryEntry
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import org.koin.core.annotation.Single

/** What changed in the library, for the background sync to pick what to push. */
sealed interface LibraryChange {
    /** The status each changed game now has, by game id: null for one removed. Null as a whole when it isn't known. */
    val statuses: Map<Int, GameLibraryStatus?>?

    /** The user saved the entry of [gameId], now with [status]. */
    data class Saved(val gameId: Int, val status: GameLibraryStatus) : LibraryChange {
        override val statuses get() = mapOf(gameId to status)
    }

    /** The user saved a review: the review syncs push it. */
    data object Reviewed : LibraryChange {
        override val statuses get() = emptyMap<Int, GameLibraryStatus?>()
    }

    /**
     * The user removed the entry of [gameId]; never propagated to the services. [restorable] is the entry when
     * the user may take the removal back, null when they already confirmed it elsewhere.
     */
    data class Removed(val gameId: Int, val restorable: LibraryEntry?) : LibraryChange {
        override val statuses get() = mapOf(gameId to null)
    }

    /**
     * The user edited several entries at once; [toBacklog] when some went to the backlog. The screen they did it
     * from tells the outcome, with its own undo.
     */
    data class BulkEdited(override val statuses: Map<Int, GameLibraryStatus?>, val toBacklog: Boolean) : LibraryChange

    /** Writes the background sync pushes nothing for: a sync's own, or the undo of several edits. */
    data class Unpushed(override val statuses: Map<Int, GameLibraryStatus?>) : LibraryChange

    /** A change the background sync pushes nothing for either, of which only a new read tells the outcome. */
    data object Other : LibraryChange {
        override val statuses get() = null
    }
}

/**
 * Tells screens that keep library data alive (e.g. the calendar's backlog filter) that the user's
 * library entries changed, since they are not refetched when the screen shows again.
 */
@Single
class LibraryChanges {
    val changes: SharedFlow<LibraryChange>
        field = MutableSharedFlow<LibraryChange>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    /** Call after an entry is saved or deleted; a burst of changes collapses into one signal per collector. */
    fun notifyChanged(change: LibraryChange) {
        changes.tryEmit(change)
    }
}
