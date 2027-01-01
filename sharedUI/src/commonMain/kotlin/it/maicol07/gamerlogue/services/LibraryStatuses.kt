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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onSubscription
import kotlinx.coroutines.launch
import org.koin.core.annotation.Single

/** The signed-in user's status for each game of their library, by game id: every cover shows it, on any screen. */
@Single
class LibraryStatuses(auth: AuthTokenProvider, libraryChanges: LibraryChanges, private val exceptionReporter: ExceptionReporter) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val statuses: StateFlow<Map<Int, GameLibraryStatus>>
        field = MutableStateFlow(emptyMap())

    init {
        scope.launch {
            auth.session.map { it.userId }.distinctUntilChanged().collectLatest { userId ->
                statuses.value = emptyMap()
                if (userId == null) return@collectLatest
                // ponytail: re-reads the whole library at each change; patch the changed entry once changes carry
                // it and none can be dropped, if big libraries make the badges lag.
                libraryChanges.changes
                    .onSubscription { emit(LibraryChange.Other) }
                    .filter { it != LibraryChange.Reviewed }
                    .collect { load()?.let { loaded -> statuses.value = loaded } }
            }
        }
    }

    /** Null when the request fails: the statuses known so far stay. */
    private suspend fun load(): Map<Int, GameLibraryStatus>? =
        exceptionReporter.safeRequest { allPages { LibraryEntry.currentUserEntries() } }.get()
            ?.associate { it.gameId to it.status }
}
