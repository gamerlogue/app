package it.maicol07.gamerlogue.ui.views.profile

import androidx.lifecycle.viewModelScope
import at.released.igdbclient.model.Game
import at.released.igdbclient.model.Platform
import com.github.michaelbull.result.get
import it.maicol07.gamerlogue.core.StateViewModel
import it.maicol07.gamerlogue.data.ApiErrorCodes
import it.maicol07.gamerlogue.data.IgdbLookup
import it.maicol07.gamerlogue.data.ProfileApi
import it.maicol07.gamerlogue.data.UserWrapped
import kotlinx.coroutines.launch
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel
import org.koin.core.component.inject

/** A profile's year in review, with the IGDB games and platforms it names. */
@KoinViewModel
class WrappedViewModel(
    @InjectedParam private val userId: String,
    @InjectedParam private val year: Int,
) : StateViewModel<WrappedViewModel.UiState>(UiState()) {
    data class UiState(
        val wrapped: UserWrapped? = null,
        val games: Map<Int, Game> = emptyMap(),
        val platforms: Map<Int, Platform> = emptyMap(),
        val loading: Boolean = true,
        val failed: Boolean = false,
    )

    private val api by inject<ProfileApi>()
    private val lookup by inject<IgdbLookup>()

    init {
        viewModelScope.launch {
            val wrapped = safeRequest(ApiErrorCodes.HIDDEN_CONTENT) { api.wrapped(userId, year) }.get()
            val gameIds = wrapped?.run { topGames.map { it.gameId } + completed.map { it.gameId } + topRated.map { it.gameId } }
            val games = gameIds?.takeIf { it.isNotEmpty() }?.let { safeRequest { lookup.games(it) }.get() }.orEmpty()
            val platforms = wrapped?.platforms?.takeIf { it.isNotEmpty() }
                ?.let { safeRequest { lookup.platforms() }.get() }
                ?.associateBy { it.id.toInt() }
                .orEmpty()
            update { copy(wrapped = wrapped, games = games, platforms = platforms, loading = false, failed = wrapped == null) }
        }
    }
}
