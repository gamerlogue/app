package it.maicol07.gamerlogue.core

import it.maicol07.gamerlogue.data.GameLibraryStatus
import it.maicol07.gamerlogue.data.LibraryEntry
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import org.koin.core.annotation.Single

/** What changed in the library, for the background sync to pick what to push. */
sealed interface LibraryChange {
    /** The user saved an entry, now with [status]. */
    data class Saved(val status: GameLibraryStatus) : LibraryChange

    /** The user saved a review: the review syncs push it. */
    data object Reviewed : LibraryChange

    /**
     * The user removed an entry; never propagated to the services. [restorable] is the entry when
     * the user may take the removal back, null when they already confirmed it elsewhere.
     */
    data class Removed(val restorable: LibraryEntry?) : LibraryChange

    /**
     * The user edited several entries at once; [toBacklog] when some went to the backlog. The screen they did it
     * from tells the outcome, with its own undo.
     */
    data class BulkEdited(val toBacklog: Boolean) : LibraryChange

    /** A change the background sync pushes nothing for: a sync's own writes. */
    data object Other : LibraryChange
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
