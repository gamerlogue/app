package it.maicol07.gamerlogue.ui.views.settings.categories

import androidx.lifecycle.viewModelScope
import com.github.michaelbull.result.get
import it.maicol07.gamerlogue.core.AppPreferences
import it.maicol07.gamerlogue.core.AppRelease
import it.maicol07.gamerlogue.core.ExceptionReporter
import it.maicol07.gamerlogue.core.GitHubReleases
import it.maicol07.gamerlogue.core.StateViewModel
import it.maicol07.gamerlogue.core.safeRequest
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel

/** The published releases and their notes, of the channel the user follows. */
@KoinViewModel
class ChangelogViewModel(
    private val releases: GitHubReleases,
    private val preferences: AppPreferences,
    private val reporter: ExceptionReporter,
) : StateViewModel<ChangelogViewModel.UiState>(UiState()) {
    data class UiState(val releases: List<AppRelease> = emptyList(), val loading: Boolean = true)

    /** Pre-releases too when showing what changed [since] a version, as the update may have been to one. */
    fun load(since: String?) {
        viewModelScope.launch {
            update { copy(loading = true) }
            // A failure is already reported by safeRequest; the screen then shows its empty state.
            val loaded = reporter.safeRequest { releases.list(since != null || preferences.updatePrereleases.value) }.get()
            update { copy(releases = loaded.orEmpty(), loading = false) }
        }
    }
}
