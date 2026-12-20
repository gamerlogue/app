package it.maicol07.gamerlogue.ui.views.settings.categories

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alorma.compose.settings.ui.expressive.SettingsButtonGroup
import com.alorma.compose.settings.ui.expressive.SettingsSwitch
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.review_weight__description
import gamerlogue.sharedui.generated.resources.review_weight__equal
import gamerlogue.sharedui.generated.resources.review_weight__title
import gamerlogue.sharedui.generated.resources.review_weight__value
import gamerlogue.sharedui.generated.resources.settings__rating_scale
import gamerlogue.sharedui.generated.resources.settings__review_mode
import gamerlogue.sharedui.generated.resources.settings__reviews
import io.github.fopwoc.nav3ksp.annotation.Branch
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.InfoW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.RateReviewW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.StarW500Rounded
import it.maicol07.gamerlogue.core.AppPreferences
import it.maicol07.gamerlogue.data.MAX_SECTION_WEIGHT
import it.maicol07.gamerlogue.data.ReviewAspect
import it.maicol07.gamerlogue.extensions.expressiveSegmentedColors
import it.maicol07.gamerlogue.ui.components.RatingScale
import it.maicol07.gamerlogue.ui.components.ReviewMode
import it.maicol07.gamerlogue.ui.components.SectionIcon
import it.maicol07.gamerlogue.ui.components.layout.ScreenScaffold
import it.maicol07.gamerlogue.ui.components.layout.SegmentedListLayout
import it.maicol07.gamerlogue.ui.components.layout.readableWidth
import it.maicol07.gamerlogue.ui.navigation.DetailPaneMetadata
import it.maicol07.gamerlogue.ui.navigation.RootTree
import it.maicol07.gamerlogue.ui.theme.Dimens
import it.maicol07.gamerlogue.ui.views.settings.components.SettingsGroupHeader
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Branch(RootTree::class, metadata = DetailPaneMetadata::class)
@Composable
fun ReviewSettingsView() = ScreenScaffold(title = Res.string.settings__reviews) {
    Column(
        Modifier
            .padding(horizontal = Dimens.ScreenPadding)
            .verticalScroll(rememberScrollState())
            .readableWidth()
            .navigationBarsPadding()
            .padding(bottom = Dimens.ScreenPadding)
    ) {
        ReviewSettings()
        SectionWeightSettings()
    }
}

/** Rating scale and review mode, bound to [AppPreferences]; the onboarding shows them too. */
@Composable
internal fun ReviewSettings() = SegmentedListLayout {
    val preferences = koinInject<AppPreferences>()
    val ratingScale by preferences.ratingScale.collectAsStateWithLifecycle()
    val reviewMode by preferences.reviewMode.collectAsStateWithLifecycle()
    ReviewsSection(ratingScale, preferences::setRatingScale, reviewMode, preferences::setReviewMode)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ReviewsSection(
    ratingScale: RatingScale,
    onRatingScaleSelect: (RatingScale) -> Unit,
    reviewMode: ReviewMode,
    onReviewModeSelect: (ReviewMode) -> Unit
) {
    SettingsButtonGroup(
        title = { Text(stringResource(Res.string.settings__rating_scale)) },
        items = RatingScale.entries,
        selectedItem = ratingScale,
        onItemSelected = onRatingScaleSelect,
        icon = {
            SectionIcon(
                Icons.StarW500Rounded,
                MaterialShapes.Cookie4Sided,
                MaterialTheme.colorScheme.primaryContainer,
                MaterialTheme.colorScheme.onPrimaryContainer
            )
        },
        itemTitleMap = { "1–${it.max}" },
        colors = ListItemDefaults.expressiveSegmentedColors(),
        shapes = ListItemDefaults.segmentedShapes(0, 2)
    )
    val modeStrings = ReviewMode.entries.associateWith { stringResource(it.label) }
    SettingsButtonGroup(
        title = { Text(stringResource(Res.string.settings__review_mode)) },
        items = ReviewMode.entries,
        selectedItem = reviewMode,
        onItemSelected = onReviewModeSelect,
        icon = {
            SectionIcon(
                Icons.RateReviewW500Rounded,
                MaterialShapes.Clover4Leaf,
                MaterialTheme.colorScheme.tertiaryContainer,
                MaterialTheme.colorScheme.onTertiaryContainer
            )
        },
        itemTitleMap = { modeStrings.getValue(it) },
        colors = ListItemDefaults.expressiveSegmentedColors(),
        shapes = ListItemDefaults.segmentedShapes(1, 2)
    )
}

/** The default weight of each predefined section, shown only while reviews are detailed. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SectionWeightSettings() {
    val preferences = koinInject<AppPreferences>()
    val reviewMode by preferences.reviewMode.collectAsStateWithLifecycle()
    val weights by preferences.sectionWeights.collectAsStateWithLifecycle()
    val equal by preferences.equalSectionWeights.collectAsStateWithLifecycle()
    if (reviewMode != ReviewMode.DETAILED) return

    SettingsGroupHeader(stringResource(Res.string.review_weight__title))
    SegmentedListLayout {
        val count = if (equal) 1 else ReviewAspect.entries.size + 1
        SettingsSwitch(
            equal,
            title = { Text(stringResource(Res.string.review_weight__equal)) },
            subtitle = { Text(stringResource(Res.string.review_weight__description)) },
            icon = {
                SectionIcon(
                    Icons.InfoW500Rounded,
                    MaterialShapes.Pill,
                    MaterialTheme.colorScheme.secondaryContainer,
                    MaterialTheme.colorScheme.onSecondaryContainer
                )
            },
            onCheckedChange = preferences::setEqualSectionWeights,
            colors = ListItemDefaults.expressiveSegmentedColors(),
            shapes = ListItemDefaults.segmentedShapes(0, count)
        )
        if (!equal) {
            ReviewAspect.entries.forEachIndexed { index, aspect ->
                val weight = weights.getValue(aspect)
                SegmentedListItem(
                    shapes = ListItemDefaults.segmentedShapes(index + 1, count),
                    colors = ListItemDefaults.expressiveSegmentedColors(),
                    supportingContent = {
                        WeightSlider(weight, onValueChange = { preferences.setSectionWeight(aspect, it) })
                    },
                    trailingContent = { Text(stringResource(Res.string.review_weight__value, weight)) }
                ) {
                    Text(stringResource(aspect.label))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WeightSlider(weight: Int, onValueChange: (Int) -> Unit) {
    val state = remember {
        SliderState(weight.toFloat(), steps = MAX_SECTION_WEIGHT / WEIGHT_STEP - 1, trackRange = 0f..MAX_SECTION_WEIGHT.toFloat())
    }
    Slider(
        state = state,
        onValueChange = {
            state.value = it
            onValueChange(it.roundToInt())
        }
    )
}

/** The settings' weight slider moves by this much, enough for a default. */
private const val WEIGHT_STEP = 5
