package it.maicol07.gamerlogue.services

import at.released.igdbclient.model.Game
import it.maicol07.gamerlogue.auth.AuthTokenProvider
import it.maicol07.gamerlogue.data.IgdbLookup
import it.maicol07.gamerlogue.data.LibraryEntry
import it.maicol07.gamerlogue.extensions.allPages
import it.maicol07.gamerlogue.extensions.currentUserEntries
import it.maicol07.gamerlogue.extensions.igdb.isReleased
import it.maicol07.gamerlogue.ui.views.library.GameLibraryStatus
import org.koin.core.annotation.Single

/**
 * The games the home screen widgets list, from the signed-in user's library. Null when signed out; failures (backend,
 * IGDB, network) are thrown, for the widget to keep what it shows.
 */
@Single
class WidgetGames(private val auth: AuthTokenProvider, private val igdb: IgdbLookup) {
    /** The games the user is playing, by name. */
    suspend fun playing(): List<Game>? = library(GameLibraryStatus.PLAYING)?.sortedBy { it.name }

    /** The backlog games with a release date still ahead, soonest first; a TBA one has no date to list. */
    suspend fun upcoming(): List<Game>? = library(GameLibraryStatus.BACKLOG)
        ?.filter { it.first_release_date != null && !it.isReleased() }
        ?.sortedBy { it.first_release_date?.getEpochSecond() }

    private suspend fun library(status: GameLibraryStatus): List<Game>? {
        if (!auth.session.value.isAuthenticated) return null
        val ids = allPages { LibraryEntry.currentUserEntries(status) }.map { it.gameId }.distinct()
        return igdb.games(ids).values.toList()
    }
}
