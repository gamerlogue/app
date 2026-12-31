package it.maicol07.gamerlogue.ui.views.bulk

import androidx.lifecycle.viewModelScope
import at.released.igdbclient.model.Platform
import com.github.michaelbull.result.get
import it.maicol07.gamerlogue.core.StateViewModel
import it.maicol07.gamerlogue.data.GameLibraryStatus
import it.maicol07.gamerlogue.data.IgdbLookup
import it.maicol07.gamerlogue.data.UserListItem
import it.maicol07.gamerlogue.extensions.allPages
import it.maicol07.gamerlogue.services.BulkEdit
import it.maicol07.gamerlogue.services.BulkPlan
import it.maicol07.gamerlogue.services.BulkReport
import it.maicol07.gamerlogue.services.LibraryBulkEditor
import it.maicol07.gamerlogue.services.SyncCoordinator
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import org.koin.core.component.inject

/** Runs the actions on the games selected in a list, one at a time. */
@KoinViewModel
class BulkEditViewModel : StateViewModel<BulkEditViewModel.UiState>(UiState()) {
    data class UiState(
        val running: Boolean = false,
        /** An edit waiting for the user to agree to [Confirmation.reason]. */
        val confirmation: Confirmation? = null,
        /** The platforms the selected games run on, while the user picks some; null when not picking. */
        val platforms: List<Platform>? = null,
    )

    class Confirmation(val plan: BulkPlan, val reason: ConfirmationReason, val onDone: (BulkReport) -> Unit)

    enum class ConfirmationReason { REMOVES_REVIEWS, CLEARS_REVIEWS, FILLS_WISHLISTS }

    private val editor by inject<LibraryBulkEditor>()
    private val coordinator by inject<SyncCoordinator>()
    private val lookup by inject<IgdbLookup>()

    /** Edits the entries of [gameIds], after asking when that has consequences an undo doesn't cover. */
    fun edit(edit: BulkEdit, gameIds: List<Int>, onDone: (BulkReport) -> Unit) = whileRunning {
        val plan = editor.plan(edit, gameIds) ?: return@whileRunning
        val reason = confirmationReason(plan, pushesWishlist = { coordinator.pushesWishlist() })
        if (reason == null) onDone(editor.apply(plan)) else update { copy(confirmation = Confirmation(plan, reason, onDone)) }
    }

    fun confirm(confirmation: Confirmation) = whileRunning { confirmation.onDone(editor.apply(confirmation.plan)) }

    fun dismissConfirmation() = update { copy(confirmation = null) }

    fun pickPlatforms(gameIds: List<Int>) = whileRunning {
        val platforms = safeRequest {
            val ids = lookup.games(gameIds).values.flatMap { it.platforms }.map { it.id }.toSet()
            lookup.platforms().filter { it.id in ids }
        }.get() ?: return@whileRunning
        update { copy(platforms = platforms) }
    }

    fun dismissPlatforms() = update { copy(platforms = null) }

    /**
     * Appends [gameIds] to the list [listId], in order and without the ones it has already. [onDone] gets the items
     * added, and whether the list now has all the games.
     */
    fun addToList(listId: String, gameIds: List<Int>, onDone: (added: List<UserListItem>, complete: Boolean) -> Unit) = whileRunning {
        val present = safeRequest { UserListItem.where("list", listId).allPages() }.get()
            ?.map { it.gameId }?.toSet()
            ?: return@whileRunning
        val missing = gameIds.filterNot(present::contains)
        // One at a time: without a position the server puts each last.
        val added = missing.mapNotNull { gameId ->
            safeRequest {
                UserListItem().apply {
                    this.listId = listId.toInt()
                    this.gameId = gameId
                    save()
                }
            }.get()
        }
        onDone(added, added.size == missing.size)
    }

    private fun whileRunning(action: suspend () -> Unit) {
        if (state.running) return
        update { copy(running = true) }
        viewModelScope.launch {
            try {
                action()
            } finally {
                update { copy(running = false) }
            }
        }
    }
}

/** Below this many games, one added to a wishlist by mistake is easily removed by hand. */
private const val WISHLIST_CONFIRMATION_THRESHOLD = 10

internal suspend fun confirmationReason(
    plan: BulkPlan,
    pushesWishlist: suspend () -> Boolean,
): BulkEditViewModel.ConfirmationReason? = when {
    plan.losesReviews && plan.edit == BulkEdit.Remove -> BulkEditViewModel.ConfirmationReason.REMOVES_REVIEWS
    plan.losesReviews -> BulkEditViewModel.ConfirmationReason.CLEARS_REVIEWS
    plan.edit == BulkEdit.SetStatus(GameLibraryStatus.BACKLOG) &&
        plan.changes.size > WISHLIST_CONFIRMATION_THRESHOLD &&
        pushesWishlist() -> BulkEditViewModel.ConfirmationReason.FILLS_WISHLISTS
    else -> null
}
