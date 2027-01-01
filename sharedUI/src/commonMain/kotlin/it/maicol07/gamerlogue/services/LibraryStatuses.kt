package it.maicol07.gamerlogue.services

import com.github.michaelbull.result.get
import it.maicol07.gamerlogue.auth.AuthTokenProvider
import it.maicol07.gamerlogue.core.ExceptionReporter
import it.maicol07.gamerlogue.core.LibraryChange
import it.maicol07.gamerlogue.core.LibraryChanges
import it.maicol07.gamerlogue.core.safeRequest
import it.maicol07.gamerlogue.data.GameLibraryStatus
import it.maicol07.gamerlogue.data.LibraryEntry
import it.maicol07.gamerlogue.extensions.allPages
import it.maicol07.gamerlogue.extensions.currentUserEntries
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onSubscription
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.Single

/** The signed-in user's status for each game of their library, by game id (null once removed): every cover shows it, on any screen. */
@Single
class LibraryStatuses(auth: AuthTokenProvider, libraryChanges: LibraryChanges, private val exceptionReporter: ExceptionReporter) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val statuses: StateFlow<Map<Int, GameLibraryStatus?>>
        field = MutableStateFlow(emptyMap())

    init {
        scope.launch {
            auth.session.map { it.userId }.distinctUntilChanged().collectLatest { userId ->
                statuses.value = emptyMap()
                if (userId == null) return@collectLatest
                var isLoaded = false
                libraryChanges.changes
                    .onSubscription { emit(LibraryChange.Other) }
                    // Patches can't be skipped: the ones sent during a load wait for it.
                    .buffer(Channel.UNLIMITED)
                    .collect { change ->
                        val changed = change.statuses
                        if (isLoaded && changed != null) {
                            statuses.update { it + changed }
                        } else {
                            load()?.let {
                                statuses.value = it
                                isLoaded = true
                            }
                        }
                    }
            }
        }
    }

    /** Null when the request fails: the statuses known so far stay. */
    private suspend fun load(): Map<Int, GameLibraryStatus>? =
        exceptionReporter.safeRequest { allPages { LibraryEntry.currentUserEntries() } }.get()
            ?.associate { it.gameId to it.status }
}
