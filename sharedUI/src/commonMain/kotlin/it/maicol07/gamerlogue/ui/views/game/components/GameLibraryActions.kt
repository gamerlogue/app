package it.maicol07.gamerlogue.ui.views.game.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import it.maicol07.gamerlogue.data.GameLibraryStatus
import it.maicol07.gamerlogue.ui.navigation.LocalNavigationState
import it.maicol07.gamerlogue.ui.navigation.rootTree.RootNavTree
import it.maicol07.gamerlogue.ui.views.game.GameDetailViewModel
import it.maicol07.gamerlogue.ui.views.library.components.GameAddEditLibrarySheet
import it.maicol07.gamerlogue.ui.views.library.components.RemoveReviewedEntryDialog
import it.maicol07.gamerlogue.ui.views.userlist.AddToListSheet

/**
 * The library actions on a game (status toggles, entry editor, lists) and which of their sheets is open,
 * shared by the detail screen and the quick look. Signed out, each action opens the login screen instead.
 */
@Stable
class GameLibraryActions internal constructor(
    internal val gameId: Int,
    private val uiState: () -> GameDetailViewModel.UiState,
    internal val applyToggle: (GameLibraryStatus) -> Unit,
    internal val reloadEntry: () -> Unit,
    private val openReviewEditor: (String) -> Unit,
    private val openLogin: () -> Unit,
) {
    var isEditorOpen by mutableStateOf(false)
    var isListsOpen by mutableStateOf(false)
    var confirmRemoval by mutableStateOf<GameLibraryStatus?>(null)

    val isAnyOpen: Boolean get() = isEditorOpen || isListsOpen || confirmRemoval != null

    /** Toggling the current status off deletes the entry: one with a review asks first. */
    fun toggleStatus(status: GameLibraryStatus) = requiringLogin {
        val entry = uiState().libraryEntry
        if (entry?.status == status && entry.hasReview) confirmRemoval = status else applyToggle(status)
    }

    fun openEditor() = requiringLogin { isEditorOpen = true }

    /** Opens the review editor on the saved entry; there is nothing to review without one. */
    fun openReview() = requiringLogin { uiState().libraryEntry?.id?.let(openReviewEditor) }

    fun openLists() = requiringLogin { isListsOpen = true }

    private inline fun requiringLogin(action: () -> Unit) {
        if (uiState().isAuthenticated) action() else openLogin()
    }
}

/** [GameLibraryActions] on [viewModel]; [onLogin] runs right before the login screen opens. */
@Composable
fun rememberGameLibraryActions(viewModel: GameDetailViewModel, onLogin: () -> Unit): GameLibraryActions {
    val navigationState = LocalNavigationState.current
    val currentOnLogin by rememberUpdatedState(onLogin)
    return remember(viewModel) {
        GameLibraryActions(
            gameId = viewModel.gameId,
            uiState = { viewModel.uiState.value },
            applyToggle = { viewModel.toggleStatus(it) },
            reloadEntry = { viewModel.loadLibraryEntry() },
            openReviewEditor = { navigationState.backStack.add(RootNavTree.ReviewEditor(it)) },
        ) {
            currentOnLogin()
            navigationState.backStack.add(RootNavTree.Login)
        }
    }
}

/** The sheets and dialog [actions] opens. */
@Composable
fun GameLibrarySheets(actions: GameLibraryActions, uiState: GameDetailViewModel.UiState) {
    val navigationState = LocalNavigationState.current
    // Signing out drops the library entry the sheets edit, so the sheets go with it.
    LaunchedEffect(uiState.isAuthenticated) {
        if (!uiState.isAuthenticated) {
            actions.isEditorOpen = false
            actions.isListsOpen = false
        }
    }

    if (actions.isListsOpen) AddToListSheet(actions.gameId, onDismiss = { actions.isListsOpen = false })

    actions.confirmRemoval?.let { status ->
        RemoveReviewedEntryDialog(
            onConfirm = { actions.applyToggle(status) },
            onDismiss = { actions.confirmRemoval = null }
        )
    }

    val game = uiState.game
    if (actions.isEditorOpen && game != null) {
        GameAddEditLibrarySheet(
            game = game,
            onDismiss = { actions.isEditorOpen = false },
            onWriteReview = { navigationState.backStack.add(RootNavTree.ReviewEditor(it)) },
            onSave = { actions.reloadEntry() },
            existingData = uiState.libraryEntry,
            onDelete = actions.reloadEntry,
        )
    }
}
