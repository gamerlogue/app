package it.maicol07.gamerlogue.ui.views.settings.categories

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alorma.compose.settings.ui.expressive.SettingsButtonGroup
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.settings__rating_scale
import gamerlogue.sharedui.generated.resources.settings__review_mode
import gamerlogue.sharedui.generated.resources.settings__reviews
import io.github.fopwoc.nav3ksp.annotation.Branch
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.RateReviewW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.StarW500Rounded
import it.maicol07.gamerlogue.core.AppPreferences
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
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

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
