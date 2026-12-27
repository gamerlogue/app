package it.maicol07.gamerlogue.ui.views.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewModelScope
import at.released.igdbclient.model.Game
import com.github.michaelbull.result.get
import com.mohamedrejeb.richeditor.model.RichTextState
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.library__open_review
import gamerlogue.sharedui.generated.resources.library__overall_rating
import gamerlogue.sharedui.generated.resources.library__overall_review
import gamerlogue.sharedui.generated.resources.library__overall_review_description
import gamerlogue.sharedui.generated.resources.library__rating_average_description
import gamerlogue.sharedui.generated.resources.library__rating_description
import gamerlogue.sharedui.generated.resources.library__review
import gamerlogue.sharedui.generated.resources.library__review_add_section
import gamerlogue.sharedui.generated.resources.library__review_custom_section
import gamerlogue.sharedui.generated.resources.library__review_description
import gamerlogue.sharedui.generated.resources.library__review_remove_section
import gamerlogue.sharedui.generated.resources.library__review_sections
import gamerlogue.sharedui.generated.resources.library__review_sections_description
import gamerlogue.sharedui.generated.resources.library__review_spoiler
import gamerlogue.sharedui.generated.resources.library__save
import gamerlogue.sharedui.generated.resources.library__section_review
import gamerlogue.sharedui.generated.resources.review__not_available
import gamerlogue.sharedui.generated.resources.review_weight__description
import gamerlogue.sharedui.generated.resources.review_weight__equal
import gamerlogue.sharedui.generated.resources.review_weight__value
import io.github.fopwoc.nav3ksp.annotation.Branch
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.AddW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.BalanceW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.CheckW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.CloseW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.OpenInNewW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.RateReviewW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.VisibilityOffW500Rounded
import it.maicol07.gamerlogue.core.AppPreferences
import it.maicol07.gamerlogue.core.BaseViewModel
import it.maicol07.gamerlogue.core.LibraryChange
import it.maicol07.gamerlogue.core.LibraryChanges
import it.maicol07.gamerlogue.data.DEFAULT_SECTION_WEIGHT
import it.maicol07.gamerlogue.data.IgdbLookup
import it.maicol07.gamerlogue.data.LibraryEntry
import it.maicol07.gamerlogue.data.MAX_RATING
import it.maicol07.gamerlogue.data.ReviewAspect
import it.maicol07.gamerlogue.data.ReviewSection
import it.maicol07.gamerlogue.data.weightedRating
import it.maicol07.gamerlogue.extensions.expressiveSegmentedColors
import it.maicol07.gamerlogue.extensions.navigationBarsSpacer
import it.maicol07.gamerlogue.services.ApprovedTranslation
import it.maicol07.gamerlogue.services.PendingTranslation
import it.maicol07.gamerlogue.services.ReviewTranslations
import it.maicol07.gamerlogue.ui.components.EmptyState
import it.maicol07.gamerlogue.ui.components.RatingBadge
import it.maicol07.gamerlogue.ui.components.ReviewMode
import it.maicol07.gamerlogue.ui.components.RichTextField
import it.maicol07.gamerlogue.ui.components.TooltipBox
import it.maicol07.gamerlogue.ui.components.currentRatingScale
import it.maicol07.gamerlogue.ui.components.game.CoverImage
import it.maicol07.gamerlogue.ui.components.layout.AppVerticalScrollbar
import it.maicol07.gamerlogue.ui.components.layout.BrowseMaxWidth
import it.maicol07.gamerlogue.ui.components.layout.ReadableWidthLayout
import it.maicol07.gamerlogue.ui.components.layout.ScreenScaffold
import it.maicol07.gamerlogue.ui.components.layout.SegmentedListLayout
import it.maicol07.gamerlogue.ui.components.layout.snackbarObstacle
import it.maicol07.gamerlogue.ui.components.reviewSectionTitle
import it.maicol07.gamerlogue.ui.navigation.DetailPaneMetadata
import it.maicol07.gamerlogue.ui.navigation.LocalNavigationState
import it.maicol07.gamerlogue.ui.navigation.RootTree
import it.maicol07.gamerlogue.ui.navigation.rootTree.RootNavTree
import it.maicol07.gamerlogue.ui.theme.Dimens
import it.maicol07.gamerlogue.ui.views.auth.AuthenticatedContent
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel
import org.koin.core.component.inject
import org.koin.core.parameter.parametersOf
import kotlin.math.roundToInt

/** The rating, sections and text of one of the signed-in user's library entries. */
@KoinViewModel
class ReviewEditorViewModel(@InjectedParam private val entryId: String) : BaseViewModel() {
    private val lookup by inject<IgdbLookup>()
    private val libraryChanges by inject<LibraryChanges>()
    private val preferences by inject<AppPreferences>()
    private val translations by inject<ReviewTranslations>()

    /** Read once: switching the setting does not reshape an editor already open. */
    val detailedReview = preferences.reviewMode.value == ReviewMode.DETAILED

    var entry by mutableStateOf<LibraryEntry?>(null)
    var game by mutableStateOf<Game?>(null)
    var loading by mutableStateOf(true)
    var saveLoading by mutableStateOf(false)
    var settlingTranslation by mutableStateOf(false)
        private set

    /** The saved review's translations to approve before the linked services get it. */
    var pendingTranslations by mutableStateOf(emptyList<PendingTranslation>())
        private set

    var rating by mutableStateOf<Float?>(null)
    val review = RichTextState()
    var reviewSpoiler by mutableStateOf(false)
    val sections = mutableStateListOf<SectionDraft>()
    val customSectionTitle = TextFieldState()

    /** Starts as the setting; a review saved with sections then keeps its own choice. */
    var equalWeights by mutableStateOf(preferences.equalSectionWeights.value)
    private val defaultWeights = preferences.sectionWeights.value

    /** The sections' weighted mean in a detailed review that has them, the slider's value otherwise. */
    val overallRating: Float?
        get() = if (detailedReview) {
            weightedRating(sections.map { it.rating to if (equalWeights) 1f else it.weight }) ?: rating
        } else {
            rating
        }

    init {
        viewModelScope.launch {
            val loaded = safeRequest { LibraryEntry.find(entryId).data }.get()
            if (loaded != null) {
                rating = loaded.rating?.toFloat()
                review.setMarkdown(loaded.review.orEmpty())
                reviewSpoiler = loaded.reviewSpoiler
                val saved = loaded.reviewSections
                // Sections saved without weights were weighed the same, as before weights existed.
                if (saved.isNotEmpty()) equalWeights = saved.all { it.weight == null }
                saved.forEach { sections.add(SectionDraft(it, it.weight ?: defaultWeight(it.key))) }
                game = safeRequest { lookup.games(listOf(loaded.gameId)) }.get()?.get(loaded.gameId)
            }
            entry = loaded
            loading = false
        }
    }

    /** Adds a section unless [key] is blank or already there. */
    fun addSection(key: String) {
        if (key.isNotBlank() && sections.none { it.key == key }) {
            sections.add(SectionDraft(key, DEFAULT_SECTION_RATING, "", defaultWeight(key)))
        }
    }

    private fun defaultWeight(key: String): Int = ReviewAspect.of(key)?.let(defaultWeights::get) ?: DEFAULT_SECTION_WEIGHT

    fun addCustomSection() {
        addSection(customSectionTitle.text.toString().trim())
        customSectionTitle.clearText()
    }

    /** The overall text and the sections' ones, as they are now. */
    fun wholeReview(): String = (listOf(review) + sections.map { it.review }.filter { detailedReview })
        .map { it.toMarkdown() }.filter(String::isNotBlank).joinToString("\n\n")

    /** Settles the first of [pendingTranslations] with [approved], or leaves it for the next save (null). */
    fun settleTranslation(approved: String?, onAllSettled: () -> Unit) = viewModelScope.launch {
        if (settlingTranslation) return@launch
        val pending = pendingTranslations.firstOrNull() ?: return@launch
        settlingTranslation = true
        try {
            if (approved != null) {
                translations.approve(pending.gameId, pending.language, ApprovedTranslation(pending.text, approved))
                // The sync the save started may already have left this review out.
                libraryChanges.notifyChanged(LibraryChange.Reviewed)
            }
            pendingTranslations -= pending
            if (pendingTranslations.isEmpty()) onAllSettled()
        } finally {
            settlingTranslation = false
        }
    }

    /** [onSaved] runs only once the server accepted the review and there is no translation to approve. */
    fun save(onSaved: () -> Unit) = viewModelScope.launch {
        val entry = entry ?: return@launch
        saveLoading = true
        entry.rating = overallRating?.roundToInt()
        // A basic review leaves the sections of an earlier detailed one untouched.
        if (detailedReview) {
            // Equal weights are saved as none, the shape every review had before weights.
            entry.ratingDetails = sections.associate { it.key to it.toAttribute(withWeight = !equalWeights) }.ifEmpty { null }
        }
        entry.review = review.toMarkdown()
        entry.reviewSpoiler = reviewSpoiler && entry.hasReview
        val saved = safeRequest { entry.save() }.isOk
        saveLoading = false
        if (saved) {
            if (preferences.aiEnabled.value) pendingTranslations = translations.pending(entry)
            libraryChanges.notifyChanged(LibraryChange.Reviewed)
            if (pendingTranslations.isEmpty()) onSaved()
        }
    }

    private companion object {
        const val DEFAULT_SECTION_RATING = MAX_RATING / 2f
    }
}

/** A detailed review's section while it is edited. */
class SectionDraft(val key: String, rating: Float, review: String, weight: Int) {
    constructor(section: ReviewSection, weight: Int) :
        this(section.key, section.rating?.toFloat() ?: 0f, section.review, weight)

    var rating by mutableFloatStateOf(rating)
    var weight by mutableFloatStateOf(weight.toFloat())
    val review = RichTextState().setMarkdown(review)

    /** The `rating_details` value of this section; its text is Markdown, like the review's. */
    fun toAttribute(withWeight: Boolean): Map<String, Any> = buildMap {
        put("rating", rating.roundToInt())
        put("review", review.toMarkdown())
        if (withWeight) put("weight", weight.roundToInt())
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Branch(RootTree::class, metadata = DetailPaneMetadata::class)
@Composable
fun ReviewEditorView(entryId: String) {
    val navigationState = LocalNavigationState.current
    val viewModel = koinViewModel<ReviewEditorViewModel> { parametersOf(entryId) }
    ScreenScaffold(title = Res.string.library__review) {
        AuthenticatedContent {
            when {
                viewModel.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    ContainedLoadingIndicator()
                }
                viewModel.entry == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyState(
                        Icons.RateReviewW500Rounded,
                        stringResource(Res.string.review__not_available),
                        hint = null
                    )
                }
                else -> Box(Modifier.fillMaxSize()) {
                    ReviewEditorContent(viewModel)
                    EditorToolbar(
                        saving = viewModel.saveLoading,
                        // The detail shows what was saved: there is nothing to open before a first save.
                        canOpenReview = viewModel.entry?.hasReview == true,
                        onOpenReview = { navigationState.backStack.add(RootNavTree.ReviewDetail(entryId, null)) },
                        onSave = { viewModel.save { navigationState.backStack.removeLastOrNull() } }
                    )
                    viewModel.pendingTranslations.firstOrNull()?.let { pending ->
                        key(pending) {
                            ReviewTranslationDialog(pending, settling = viewModel.settlingTranslation) { approved ->
                                viewModel.settleTranslation(approved) { navigationState.backStack.removeLastOrNull() }
                            }
                        }
                    }
                }
            }
        }
    }
}

private val EDITOR_TWO_COLUMN_WIDTH = 1000.dp

/** A lazy list, so that sections slide in and out with [animateItem] as they are added and removed. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ReviewEditorContent(viewModel: ReviewEditorViewModel) {
    ReadableWidthLayout(Modifier.fillMaxSize(), max = BrowseMaxWidth) { browseSide ->
        if (maxWidth >= EDITOR_TWO_COLUMN_WIDTH) {
            Row(Modifier.fillMaxSize().imePadding().padding(horizontal = browseSide)) {
                val leftState = rememberLazyListState()
                val rightState = rememberLazyListState()
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    LazyColumn(
                        state = leftState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = Dimens.ScreenPadding,
                            top = Dimens.ScreenPadding,
                            end = Dimens.ScreenPadding,
                            bottom = ToolbarClearance,
                        ),
                        verticalArrangement = Arrangement.spacedBy(Dimens.SectionGap),
                    ) {
                        editorRatingAndSections(viewModel)
                        navigationBarsSpacer()
                    }
                    AppVerticalScrollbar(leftState, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
                }
                VerticalDivider()
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    LazyColumn(
                        state = rightState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = Dimens.ScreenPadding,
                            top = Dimens.ScreenPadding,
                            end = Dimens.ScreenPadding,
                            bottom = ToolbarClearance,
                        ),
                        verticalArrangement = Arrangement.spacedBy(Dimens.SectionGap),
                    ) {
                        item(key = "text") {
                            ReviewTextSection(
                                detailed = viewModel.detailedReview,
                                review = viewModel.review,
                                spoiler = viewModel.reviewSpoiler,
                                onSpoilerChange = { viewModel.reviewSpoiler = it },
                                wholeReview = viewModel::wholeReview,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        navigationBarsSpacer()
                    }
                    AppVerticalScrollbar(rightState, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
                }
            }
        } else {
            val motion = MaterialTheme.motionScheme
            val listState = rememberLazyListState()
            ReadableWidthLayout(Modifier.fillMaxSize()) { side ->
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().imePadding(),
                    // The floating toolbar sits over the end of the list.
                    contentPadding = PaddingValues(
                        start = Dimens.ScreenPadding + side,
                        top = Dimens.ScreenPadding,
                        end = Dimens.ScreenPadding + side,
                        bottom = ToolbarClearance,
                    ),
                    verticalArrangement = Arrangement.spacedBy(Dimens.SectionGap),
                ) {
                    editorRatingAndSections(viewModel)
                    item(key = "text") {
                        ReviewTextSection(
                            detailed = viewModel.detailedReview,
                            review = viewModel.review,
                            spoiler = viewModel.reviewSpoiler,
                            onSpoilerChange = { viewModel.reviewSpoiler = it },
                            wholeReview = viewModel::wholeReview,
                            modifier = Modifier.animateItem(placementSpec = motion.defaultSpatialSpec()),
                        )
                    }
                    navigationBarsSpacer()
                }
                AppVerticalScrollbar(listState, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun LazyListScope.editorRatingAndSections(viewModel: ReviewEditorViewModel) {
    viewModel.game?.let { game -> item(key = "header") { EditorHeader(game) } }
    item(key = "rating") {
        RatingCard(
            rating = viewModel.rating,
            overallRating = viewModel.overallRating,
            averaged = viewModel.detailedReview && viewModel.sections.isNotEmpty(),
            onRatingChange = { viewModel.rating = it },
        )
    }
    if (viewModel.detailedReview) {
        item(key = "sections-title") {
            SectionTitle(Res.string.library__review_sections, Res.string.library__review_sections_description)
        }
        item(key = "equal-weights") {
            EqualWeightsSwitch(viewModel.equalWeights, onCheckedChange = { viewModel.equalWeights = it })
        }
        items(viewModel.sections, key = { "section-${it.key}" }) { section ->
            val motion = MaterialTheme.motionScheme
            SectionCard(
                section = section,
                showWeight = !viewModel.equalWeights,
                onRemove = { viewModel.sections.remove(section) },
                modifier = Modifier.animateItem(
                    fadeInSpec = motion.defaultEffectsSpec(),
                    placementSpec = motion.defaultSpatialSpec(),
                    fadeOutSpec = motion.fastEffectsSpec(),
                ),
            )
        }
        item(key = "add-section") {
            val motion = MaterialTheme.motionScheme
            AddSectionCard(
                missingAspects = ReviewAspect.entries.filter { aspect -> viewModel.sections.none { it.key == aspect.key } },
                customTitle = viewModel.customSectionTitle,
                onAdd = viewModel::addSection,
                onAddCustom = viewModel::addCustomSection,
                modifier = Modifier.animateItem(placementSpec = motion.defaultSpatialSpec()),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun EditorHeader(game: Game) = Row(
    horizontalArrangement = Arrangement.spacedBy(Dimens.SectionGap),
    verticalAlignment = Alignment.CenterVertically
) {
    game.CoverImage(
        Modifier.clip(MaterialTheme.shapes.medium),
        sizeModifier = Modifier.width(HeaderCoverWidth).height(HeaderCoverHeight)
    )
    Text(game.name, style = MaterialTheme.typography.headlineSmallEmphasized, modifier = Modifier.weight(1f))
}

/**
 * The overall rating as the screen's highlight. With sections it is their mean, so the slider folds
 * away as soon as the first one is added.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RatingCard(rating: Float?, overallRating: Float?, averaged: Boolean, onRatingChange: (Float) -> Unit) = Surface(
    color = MaterialTheme.colorScheme.surfaceContainer,
    shape = MaterialTheme.shapes.extraLarge
) {
    val scale = currentRatingScale()
    Row(
        Modifier.padding(Dimens.ScreenPadding),
        horizontalArrangement = Arrangement.spacedBy(Dimens.ScreenPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RatingBadge(
            rating = overallRating,
            shape = MaterialShapes.Cookie9Sided,
            size = HeroBadgeSize,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            textStyle = MaterialTheme.typography.headlineSmallEmphasized
        )
        Column(Modifier.weight(1f).animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec())) {
            Text(
                stringResource(Res.string.library__overall_rating),
                style = MaterialTheme.typography.titleMediumEmphasized
            )
            Text(
                if (averaged) {
                    stringResource(Res.string.library__rating_average_description)
                } else {
                    stringResource(Res.string.library__rating_description, scale.max)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!averaged) {
                RatingSlider(rating ?: 0f, onValueChange = onRatingChange)
            }
        }
    }
}

@Composable
private fun SectionTitle(title: StringResource, description: StringResource) = Column(
    verticalArrangement = Arrangement.spacedBy(4.dp)
) {
    Text(
        stringResource(title),
        style = MaterialTheme.typography.titleMediumEmphasized,
        color = MaterialTheme.colorScheme.primary
    )
    Text(
        stringResource(description),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun EqualWeightsSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) = SegmentedListLayout {
    SegmentedListItem(
        checked = checked,
        onCheckedChange = onCheckedChange,
        shapes = ListItemDefaults.segmentedShapes(0, 1),
        colors = ListItemDefaults.expressiveSegmentedColors(),
        leadingContent = { Icon(Icons.BalanceW500Rounded, contentDescription = null) },
        supportingContent = { Text(stringResource(Res.string.review_weight__description)) },
        trailingContent = { Switch(checked = checked, onCheckedChange = onCheckedChange) }
    ) {
        Text(stringResource(Res.string.review_weight__equal))
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SectionCard(section: SectionDraft, showWeight: Boolean, onRemove: () -> Unit, modifier: Modifier) = Card(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
) {
    Column(Modifier.padding(Dimens.ScreenPadding), verticalArrangement = Arrangement.spacedBy(Dimens.ItemGap)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Dimens.SectionGap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RatingBadge(
                rating = section.rating,
                shape = MaterialShapes.Cookie6Sided,
                size = SectionBadgeSize,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                textStyle = MaterialTheme.typography.labelLargeEmphasized
            )
            Text(
                reviewSectionTitle(section.key),
                style = MaterialTheme.typography.titleMediumEmphasized,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onRemove, shapes = IconButtonDefaults.shapes()) {
                Icon(
                    Icons.CloseW500Rounded,
                    contentDescription = stringResource(Res.string.library__review_remove_section)
                )
            }
        }
        RatingSlider(section.rating, onValueChange = { section.rating = it })
        AnimatedVisibility(showWeight) {
            Column {
                Text(
                    stringResource(Res.string.review_weight__value, section.weight.roundToInt()),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                // ponytail: the weight shares the rating's 0–100 slider, MAX_SECTION_WEIGHT == MAX_RATING.
                RatingSlider(section.weight, onValueChange = { section.weight = it })
            }
        }
        RichTextField(
            state = section.review,
            label = stringResource(Res.string.library__section_review, reviewSectionTitle(section.key)),
            supportingText = null,
            minHeight = SectionFieldMinHeight,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** The predefined sections still missing, plus a field for a custom one. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AddSectionCard(
    missingAspects: List<ReviewAspect>,
    customTitle: TextFieldState,
    onAdd: (key: String) -> Unit,
    onAddCustom: () -> Unit,
    modifier: Modifier,
) = OutlinedCard(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.large
) {
    Column(Modifier.padding(Dimens.ScreenPadding), verticalArrangement = Arrangement.spacedBy(Dimens.ItemGap)) {
        Text(stringResource(Res.string.library__review_add_section), style = MaterialTheme.typography.titleSmall)
        FlowRow(
            modifier = Modifier.animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec()),
            horizontalArrangement = Arrangement.spacedBy(Dimens.ItemGap)
        ) {
            for (aspect in missingAspects) {
                AssistChip(
                    onClick = { onAdd(aspect.key) },
                    label = { Text(stringResource(aspect.label)) },
                    leadingIcon = { Icon(Icons.AddW500Rounded, contentDescription = null) }
                )
            }
        }
        TextField(
            state = customTitle,
            label = { Text(stringResource(Res.string.library__review_custom_section)) },
            trailingIcon = {
                IconButton(onClick = onAddCustom, shapes = IconButtonDefaults.shapes()) {
                    Icon(
                        Icons.AddW500Rounded,
                        contentDescription = stringResource(Res.string.library__review_add_section)
                    )
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            onKeyboardAction = { onAddCustom() },
            lineLimits = TextFieldLineLimits.SingleLine,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ReviewTextSection(
    detailed: Boolean,
    review: RichTextState,
    spoiler: Boolean,
    onSpoilerChange: (Boolean) -> Unit,
    wholeReview: () -> String,
    modifier: Modifier,
) = Column(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(Dimens.ItemGap)
) {
    // Next to the sections' texts, this one has to say it is about the whole game.
    if (detailed) {
        SectionTitle(Res.string.library__overall_review, Res.string.library__overall_review_description)
    }
    RichTextField(
        state = review,
        label = stringResource(
            if (detailed) Res.string.library__overall_review else Res.string.library__review
        ),
        supportingText = stringResource(Res.string.library__review_description),
        minHeight = ReviewFieldMinHeight,
        modifier = Modifier.fillMaxWidth()
    )
    ReviewAiActions(review, wholeReview, isMarkedAsSpoiler = spoiler, onMarkAsSpoiler = { onSpoilerChange(true) })
    SegmentedListLayout {
        SegmentedListItem(
            checked = spoiler,
            onCheckedChange = onSpoilerChange,
            shapes = ListItemDefaults.segmentedShapes(0, 1),
            colors = ListItemDefaults.expressiveSegmentedColors(),
            leadingContent = { Icon(Icons.VisibilityOffW500Rounded, contentDescription = null) },
            trailingContent = {
                Switch(checked = spoiler, onCheckedChange = onSpoilerChange)
            }
        ) {
            Text(stringResource(Res.string.library__review_spoiler))
        }
    }
}

/** Opening the saved review, and saving as the toolbar's main action. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BoxScope.EditorToolbar(
    saving: Boolean,
    canOpenReview: Boolean,
    onOpenReview: () -> Unit,
    onSave: () -> Unit
) = HorizontalFloatingToolbar(
    expanded = true,
    floatingActionButton = {
        TooltipBox(tooltip = { PlainTooltip { Text(stringResource(Res.string.library__save)) } }) {
            FloatingToolbarDefaults.VibrantFloatingActionButton(onClick = { if (!saving) onSave() }) {
                if (saving) {
                    LoadingIndicator(color = LocalContentColor.current)
                } else {
                    Icon(Icons.CheckW500Rounded, contentDescription = stringResource(Res.string.library__save))
                }
            }
        }
    },
    modifier = Modifier
        .align(Alignment.BottomEnd)
        .navigationBarsPadding()
        .imePadding()
        .offset(x = -FloatingToolbarDefaults.ScreenOffset, y = -FloatingToolbarDefaults.ScreenOffset)
        .snackbarObstacle()
) {
    TooltipBox(tooltip = { PlainTooltip { Text(stringResource(Res.string.library__open_review)) } }) {
        IconButton(onClick = onOpenReview, enabled = canOpenReview, shapes = IconButtonDefaults.shapes()) {
            Icon(Icons.OpenInNewW500Rounded, contentDescription = stringResource(Res.string.library__open_review))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RatingSlider(value: Float, onValueChange: (Float) -> Unit) {
    val state = remember { SliderState(value, steps = MAX_RATING - 1, trackRange = 0f..MAX_RATING.toFloat()) }
    // Follows external changes too, e.g. the entry's rating arriving after the editor opened.
    LaunchedEffect(value) { state.value = value }
    Slider(
        state = state,
        onValueChange = {
            state.value = it
            onValueChange(it)
        },
        modifier = Modifier.fillMaxWidth()
    )
}

private val HeaderCoverWidth = 64.dp
private val HeaderCoverHeight = 85.dp
private val HeroBadgeSize = 88.dp
private val SectionBadgeSize = 48.dp
private val ReviewFieldMinHeight = 200.dp
private val SectionFieldMinHeight = 96.dp

/** Room left under the list for the floating toolbar. */
private val ToolbarClearance = 112.dp
