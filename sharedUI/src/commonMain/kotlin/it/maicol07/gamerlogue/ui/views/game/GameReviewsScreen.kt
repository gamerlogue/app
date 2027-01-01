package it.maicol07.gamerlogue.ui.views.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.ai__reviews_summary
import gamerlogue.sharedui.generated.resources.ai__summarize_reviews
import gamerlogue.sharedui.generated.resources.game__reviews_average
import gamerlogue.sharedui.generated.resources.game__reviews_count
import gamerlogue.sharedui.generated.resources.game__reviews_empty
import gamerlogue.sharedui.generated.resources.game__reviews_title
import io.github.fopwoc.nav3ksp.annotation.Branch
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.RateReviewW500Rounded
import it.maicol07.gamerlogue.data.LibraryEntry
import it.maicol07.gamerlogue.data.reviewText
import it.maicol07.gamerlogue.extensions.navigationBarsSpacer
import it.maicol07.gamerlogue.ui.components.AiAnswerCard
import it.maicol07.gamerlogue.ui.components.AiButton
import it.maicol07.gamerlogue.ui.components.EmptyState
import it.maicol07.gamerlogue.ui.components.RatingBadge
import it.maicol07.gamerlogue.ui.components.layout.AppVerticalScrollbar
import it.maicol07.gamerlogue.ui.components.layout.BrowseMaxWidth
import it.maicol07.gamerlogue.ui.components.layout.LoadMoreEffect
import it.maicol07.gamerlogue.ui.components.layout.ReadableWidthLayout
import it.maicol07.gamerlogue.ui.components.layout.ScreenScaffold
import it.maicol07.gamerlogue.ui.components.layout.loadingItem
import it.maicol07.gamerlogue.ui.components.rememberAiTask
import it.maicol07.gamerlogue.ui.navigation.DetailPaneMetadata
import it.maicol07.gamerlogue.ui.navigation.LocalNavigationState
import it.maicol07.gamerlogue.ui.navigation.RootTree
import it.maicol07.gamerlogue.ui.navigation.rootTree.RootNavTree
import it.maicol07.gamerlogue.ui.theme.Dimens
import it.maicol07.gamerlogue.ui.views.auth.AuthenticatedContent
import it.maicol07.gamerlogue.ui.views.game.components.GameReviewItem
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

private val REVIEWS_TWO_COLUMN_WIDTH = 1000.dp
private val REVIEWS_SIDEBAR_WIDTH = 340.dp

@Branch(RootTree::class, metadata = DetailPaneMetadata::class)
@Composable
fun GameReviewsView(gameId: Int) = ScreenScaffold(title = Res.string.game__reviews_title) {
    AuthenticatedContent {
        val navigationState = LocalNavigationState.current
        val viewModel = koinViewModel<GameReviewsViewModel> { parametersOf(gameId) }
        val state by viewModel.reviews.state.collectAsStateWithLifecycle()
        val stats by viewModel.stats.collectAsStateWithLifecycle()
        val listState = rememberLazyListState()
        LaunchedEffect(Unit) { viewModel.reviews.ensureLoaded() }
        LoadMoreEffect(listState, viewModel.reviews::loadMore)
        val onReviewClick: (String, String?) -> Unit = { id, userId ->
            navigationState.backStack.add(RootNavTree.ReviewDetail(id, userId))
        }
        ReadableWidthLayout(Modifier.fillMaxSize(), max = BrowseMaxWidth) { browseSide ->
            val currentStats = stats
            if (maxWidth >= REVIEWS_TWO_COLUMN_WIDTH && currentStats != null) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = browseSide + Dimens.ScreenPadding),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.SectionGap),
                ) {
                    Column(Modifier.width(REVIEWS_SIDEBAR_WIDTH).padding(top = Dimens.ScreenPadding)) {
                        ReviewStatsCard(currentStats)
                        ReviewsSummary(state.items)
                    }
                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(vertical = Dimens.ScreenPadding),
                            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                        ) {
                            gameReviewItems(state.items, state.loading, state.isEmpty, onReviewClick)
                            navigationBarsSpacer()
                        }
                        AppVerticalScrollbar(listState, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
                    }
                }
            } else {
                ReadableWidthLayout(Modifier.fillMaxSize()) { side ->
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = Dimens.ScreenPadding + side, vertical = Dimens.ScreenPadding),
                        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                    ) {
                        currentStats?.let { item(key = "stats") { ReviewStatsCard(it) } }
                        item(key = "summary") { ReviewsSummary(state.items) }
                        gameReviewItems(state.items, state.loading, state.isEmpty, onReviewClick)
                        navigationBarsSpacer()
                    }
                    AppVerticalScrollbar(listState, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun LazyListScope.gameReviewItems(
    items: List<it.maicol07.gamerlogue.data.LibraryEntry>,
    loading: Boolean,
    isEmpty: Boolean,
    onReviewClick: (String, String?) -> Unit,
) {
    itemsIndexed(items, key = { _, entry -> "review-${entry.id}" }) { index, entry ->
        GameReviewItem(
            entry = entry,
            title = entry.user?.displayName.orEmpty(),
            shapes = ListItemDefaults.segmentedShapes(index, items.size),
            onClick = { onReviewClick(entry.id.orEmpty(), entry.userId) },
        )
    }
    loadingItem(loading)
    if (isEmpty) {
        item(key = "empty") {
            EmptyState(Icons.RateReviewW500Rounded, stringResource(Res.string.game__reviews_empty), hint = null)
        }
    }
}

/** What [reviews] agree on, on request; those marked as spoilers are left out. */
@Composable
private fun ReviewsSummary(reviews: List<LibraryEntry>) {
    val task = rememberAiTask() ?: return
    val texts = remember(reviews) { reviews.filterNot { it.reviewSpoiler }.map { it.reviewText }.filter(String::isNotBlank) }
    if (texts.size < MIN_REVIEWS_TO_SUMMARIZE) return
    var summary by rememberSaveable { mutableStateOf<String?>(null) }
    Box(Modifier.padding(bottom = Dimens.SectionGap)) {
        (summary ?: task.partial)?.let { AiAnswerCard(Res.string.ai__reviews_summary, it) }
            ?: AiButton(task, Res.string.ai__summarize_reviews) { summary = summarizeReviews(texts) { task.partial = it } }
    }
}

/** Fewer are quicker to read than to sum up. */
private const val MIN_REVIEWS_TO_SUMMARIZE = 3

/** How many reviews there are and their mean rating, as the screen's highlight. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ReviewStatsCard(stats: ReviewStats) = Surface(
    color = MaterialTheme.colorScheme.primaryContainer,
    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    shape = MaterialTheme.shapes.extraLarge,
    modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.SectionGap)
) {
    Row(
        Modifier.padding(Dimens.ScreenPadding),
        horizontalArrangement = Arrangement.spacedBy(Dimens.ScreenPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RatingBadge(
            rating = stats.averageRating,
            shape = MaterialShapes.Cookie9Sided,
            size = StatsBadgeSize,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            textStyle = MaterialTheme.typography.headlineSmallEmphasized
        )
        Column {
            Text(
                stringResource(Res.string.game__reviews_average),
                style = MaterialTheme.typography.titleMediumEmphasized
            )
            Text(
                pluralStringResource(Res.plurals.game__reviews_count, stats.total, stats.total),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

private val StatsBadgeSize = 80.dp
