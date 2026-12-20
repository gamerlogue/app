package it.maicol07.gamerlogue.ui.views.game

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingToolbarDefaults.floatingToolbarVerticalNestedScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.common_loading
import gamerlogue.sharedui.generated.resources.game__load_error
import gamerlogue.sharedui.generated.resources.game__not_found
import gamerlogue.sharedui.generated.resources.game__retry
import gamerlogue.sharedui.generated.resources.game__share
import io.github.fopwoc.nav3ksp.annotation.Branch
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.AndroidWifi3BarAlertW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.RefreshW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.SearchOffW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.ShareW500Rounded
import it.maicol07.gamerlogue.core.GameShortcutEffect
import it.maicol07.gamerlogue.core.appLink
import it.maicol07.gamerlogue.extensions.igdb.baseGameId
import it.maicol07.gamerlogue.extensions.igdb.detailNavKey
import it.maicol07.gamerlogue.extensions.igdb.isReleased
import it.maicol07.gamerlogue.ui.components.StatusMessage
import it.maicol07.gamerlogue.ui.components.game.GameTopBar
import it.maicol07.gamerlogue.ui.components.imageviewer.isShareSupported
import it.maicol07.gamerlogue.ui.components.imageviewer.rememberShareUrl
import it.maicol07.gamerlogue.ui.components.layout.AppVerticalScrollbar
import it.maicol07.gamerlogue.ui.components.layout.BrowseMaxWidth
import it.maicol07.gamerlogue.ui.components.layout.ReadableWidthLayout
import it.maicol07.gamerlogue.ui.navigation.DetailPaneMetadata
import it.maicol07.gamerlogue.ui.navigation.LocalNavigationState
import it.maicol07.gamerlogue.ui.navigation.RootTree
import it.maicol07.gamerlogue.ui.navigation.rootTree.RootNavTree
import it.maicol07.gamerlogue.ui.views.game.components.DetailTwoColumnWidth
import it.maicol07.gamerlogue.ui.views.game.components.GameDetailLoadingCover
import it.maicol07.gamerlogue.ui.views.game.components.GameIgdbMenu
import it.maicol07.gamerlogue.ui.views.game.components.GameLibrarySheets
import it.maicol07.gamerlogue.ui.views.game.components.GameToolbar
import it.maicol07.gamerlogue.ui.views.game.components.gameDetailContent
import it.maicol07.gamerlogue.ui.views.game.components.rememberGameLibraryActions
import it.maicol07.gamerlogue.ui.views.library.GameLibraryStatus
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Branch(RootTree::class, metadata = DetailPaneMetadata::class)
@Composable
fun GameDetailView(
    gameId: Int,
    coverImageId: String? = null,
    gameName: String? = null,
) {
    val navigationState = LocalNavigationState.current
    val viewModel = koinViewModel<GameDetailViewModel> { parametersOf(gameId) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val market = LocalLocale.current.region
    LaunchedEffect(market) { viewModel.loadSubscriptions(market) }
    val game = uiState.game
    game?.let { GameShortcutEffect(it.detailNavKey) }
    var titleVisible by remember { mutableStateOf(true) }

    val libraryActions = rememberGameLibraryActions(viewModel, onLogin = {})

    Box {
        // Overlay only above the banner: the status screens have none, and white icons would vanish on them.
        GameTopBar(
            game?.name,
            isOverlayMode = game != null && titleVisible,
            actions = {
                if (game != null && isShareSupported) {
                    val share = rememberShareUrl()
                    FilledTonalIconButton(
                        onClick = { appLink(RootNavTree.GameDetail(gameId, null, null))?.let(share) },
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(Icons.ShareW500Rounded, contentDescription = stringResource(Res.string.game__share))
                    }
                }
                game?.url?.takeIf { it.isNotBlank() }?.let { GameIgdbMenu(it) }
            }
        )
        when {
            game != null -> {
                var expanded by remember { mutableStateOf(true) }
                val listState = rememberLazyListState()
                // Browse-wide rather than readable-wide: the page is mostly artwork, a cover and carousels.
                // The prose sections cap themselves (see GameDescription).
                ReadableWidthLayout(max = BrowseMaxWidth) { side ->
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize()
                            .floatingToolbarVerticalNestedScroll(
                                expanded = expanded,
                                onExpand = { expanded = true },
                                onCollapse = { expanded = false },
                            ),
                        contentPadding = PaddingValues(horizontal = side),
                    ) {
                        gameDetailContent(
                            game,
                            editions = uiState.editions,
                            standaloneContent = uiState.standaloneContent,
                            timeToBeat = uiState.timeToBeat,
                            hltbTimes = uiState.hltbTimes,
                            isLoadingHltb = uiState.isLoadingHltb,
                            reviews = uiState.reviews,
                            reviewStats = uiState.reviewStats,
                            siteScores = uiState.siteScores,
                            isLoadingSiteScores = uiState.isLoadingSiteScores,
                            subscriptions = uiState.subscriptions,
                            ownEntry = uiState.libraryEntry,
                            // Measured on the pane, not the window: beside a list the detail is narrower.
                            twoColumns = maxWidth >= DetailTwoColumnWidth,
                            onReviewClick = {
                                navigationState.backStack.add(RootNavTree.ReviewDetail(it.id.orEmpty(), it.userId))
                            },
                            onAllReviewsClick = { navigationState.backStack.add(RootNavTree.GameReviews(game.baseGameId)) },
                            onTitleVisibilityChange = { titleVisible = it },
                            onGameClick = { navigationState.backStack.add(it.detailNavKey) },
                            onPresetClick = {
                                navigationState.backStack.add(RootNavTree.GameList(null, null, null, it, null, null, null))
                            }
                        )
                    }
                }
                AppVerticalScrollbar(listState, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
                GameToolbar(
                    expanded = expanded,
                    gameName = game.name,
                    currentGameStatus = uiState.libraryEntry?.status,
                    released = game.isReleased(),
                    pendingStatus = uiState.pendingStatus,
                    onBacklogClick = { libraryActions.toggleStatus(GameLibraryStatus.BACKLOG) },
                    onPlayingClick = { libraryActions.toggleStatus(GameLibraryStatus.PLAYING) },
                    onAddClick = libraryActions::openEditor,
                    onAddToListClick = libraryActions::openLists,
                )
            }
            uiState.isLoading -> GameDetailLoading(gameId, coverImageId, gameName)
            uiState.isLoadError -> GameDetailError(onRetry = { viewModel.loadGameDetails() })
            else -> GameDetailNotFound()
        }
    }

    GameLibrarySheets(libraryActions, uiState)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun GameDetailLoading(gameId: Int, coverImageId: String?, gameName: String?) = Box(Modifier.fillMaxSize()) {
    val loadingDescription = stringResource(Res.string.common_loading)
    if (gameName != null) {
        GameDetailLoadingCover(gameId, coverImageId, gameName)
    }
    ContainedLoadingIndicator(
        Modifier.align(Alignment.Center).semantics {
            contentDescription = loadingDescription
        }
    )
}

@Composable
private fun GameDetailNotFound() =
    StatusMessage(Icons.SearchOffW500Rounded, stringResource(Res.string.game__not_found))

@Composable
private fun GameDetailError(onRetry: () -> Unit) =
    StatusMessage(Icons.AndroidWifi3BarAlertW500Rounded, stringResource(Res.string.game__load_error)) {
        Button(onClick = onRetry, shapes = ButtonDefaults.shapes()) {
            Icon(
                Icons.RefreshW500Rounded,
                contentDescription = null,
                modifier = Modifier.size(ButtonDefaults.IconSize)
            )
            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
            Text(stringResource(Res.string.game__retry))
        }
    }
