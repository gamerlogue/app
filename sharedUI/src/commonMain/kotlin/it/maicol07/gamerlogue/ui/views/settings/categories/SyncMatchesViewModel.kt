package it.maicol07.gamerlogue.ui.views.settings.categories

import androidx.lifecycle.viewModelScope
import at.released.igdbclient.model.Game
import com.github.michaelbull.result.get
import it.maicol07.gamerlogue.core.BaseViewModel
import it.maicol07.gamerlogue.core.LibraryChange
import it.maicol07.gamerlogue.core.LibraryChanges
import it.maicol07.gamerlogue.data.LibraryEntry
import it.maicol07.gamerlogue.extensions.igdb.baseGameId
import it.maicol07.gamerlogue.services.ExternalService
import it.maicol07.gamerlogue.services.GameMatcher
import it.maicol07.gamerlogue.services.LibrarySync
import it.maicol07.gamerlogue.services.SyncCoordinator
import it.maicol07.gamerlogue.services.SyncHistory
import it.maicol07.gamerlogue.services.SyncKind
import it.maicol07.gamerlogue.services.TrackerSync
import it.maicol07.gamerlogue.services.isMatchable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel

enum class MatchSource { PICKED, SYNCED, IGNORED }

/**
 * What is stored about [uid], a service's game: the IGDB game [gameId] it is, or that it is ignored (null). [name] is
 * the IGDB one, or the service's for an ignored game; null when unknown.
 */
data class SavedMatch(
    val uid: String,
    val gameId: Int?,
    val source: MatchSource,
    val name: String? = null,
    val coverImageId: String? = null,
)

/** A library entry left by a match the user changed, which they may want deleted. */
data class OldMatch(val entry: LibraryEntry, val name: String)

/** The matches stored for a service: the user's picks, the games known from past syncs and the ignored ones. */
@Suppress("LongParameterList") // Injected by Koin.
@KoinViewModel
class SyncMatchesViewModel(
    @InjectedParam private val service: ExternalService,
    private val matcher: GameMatcher,
    private val trackerSync: TrackerSync,
    private val history: SyncHistory,
    private val librarySync: LibrarySync,
    private val libraryChanges: LibraryChanges,
    coordinator: SyncCoordinator,
) : BaseViewModel() {
    private val games = MutableStateFlow(emptyMap<Int, Game>())

    private val stored: Flow<List<SavedMatch>> = combine(
        matcher.memory.picksFlow(service),
        trackerSync.matches(service),
        history.ignored(service),
    ) { picks, synced, ignored ->
        // Synced last: a tracker's sync reads its own state before the picks.
        (picks + synced).map { (uid, id) ->
            SavedMatch(uid, id, if (picks[uid] == id) MatchSource.PICKED else MatchSource.SYNCED)
        } + ignored.filterKeys { it !in picks && it !in synced }
            .map { (uid, name) -> SavedMatch(uid, null, MatchSource.IGNORED, name.ifBlank { null }) }
    }

    /** The matches by name; null while they load. */
    val matches: StateFlow<List<SavedMatch>?> = combine(stored, games) { stored, games ->
        stored.map { match ->
            games[match.gameId]?.let { match.copy(name = it.name, coverImageId = it.cover?.image_id) } ?: match
        }.sortedBy { it.name?.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), null)

    /** A sync of the service would write the matches it read back over a change. */
    val syncing: StateFlow<Boolean> = coordinator.running.map { service in it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), false)

    /** The game of a changed match still in the library, to ask about; null when there is none. */
    val oldMatch: StateFlow<OldMatch?>
        field = MutableStateFlow(null)

    private var editing: SavedMatch? = null

    init {
        viewModelScope.launch {
            stored.collect { matches ->
                val missing = matches.mapNotNull { it.gameId } - games.value.keys
                if (missing.isEmpty()) return@collect
                val found = safeRequest { matcher.gamesByIds(missing) }.get().orEmpty()
                games.update { known -> known + found.associateBy { it.id.toInt() } }
            }
        }
    }

    /** [match] is the one the next [choose] is for. */
    fun startEdit(match: SavedMatch) {
        editing = match
    }

    /** The match being edited is the IGDB game [id]. */
    fun choose(id: Int) = viewModelScope.launch {
        val match = editing ?: return@launch
        editing = null
        // Same rule as the automatic matching: an edition is accepted through its base game.
        val game = safeRequest { matcher.gamesByIds(listOf(id)) }.get()
            ?.firstOrNull { it.id.toInt() == id && it.isMatchable } ?: return@launch
        if (id == match.gameId) return@launch
        matcher.memory.remember(service, mapOf(match.uid to id))
        trackerSync.unlink(service, match.uid)
        history.unignore(service, match.uid)
        history.settleMatch(service, match.uid, ignore = false)
        askAboutOld(match, newId = game.baseGameId)
    }

    /** Forgets [match]: the next sync matches the game again, or asks about it. */
    fun delete(match: SavedMatch) = viewModelScope.launch {
        if (match.source == MatchSource.IGNORED) {
            history.unignore(service, match.uid)
        } else {
            matcher.memory.forget(service, match.uid)
            trackerSync.unlink(service, match.uid)
            askAboutOld(match, newId = null)
        }
    }

    private suspend fun askAboutOld(match: SavedMatch, newId: Int?) {
        val old = match.gameId?.let { games.value[it]?.baseGameId ?: it } ?: return
        if (old == newId) return
        // ponytail: loads the whole library to find one entry, like the history's delete.
        val entry = safeRequest { librarySync.allEntries() }.get()?.firstOrNull { it.gameId == old } ?: return
        oldMatch.value = OldMatch(entry, match.name.orEmpty())
    }

    /** Leaves the old game in the library, and later runs don't ask about it. */
    fun keepOld() {
        val old = oldMatch.value ?: return
        oldMatch.value = null
        viewModelScope.launch { history.settleRemoved(service, SyncKind.LIBRARY, old.entry.gameId, keep = true) }
    }

    fun deleteOld() {
        val old = oldMatch.value ?: return
        oldMatch.value = null
        viewModelScope.launch {
            if (safeRequest { old.entry.destroy() }.isOk) {
                libraryChanges.notifyChanged(LibraryChange.Removed(old.entry.gameId, restorable = null))
            }
        }
    }
}
