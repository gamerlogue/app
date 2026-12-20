package it.maicol07.gamerlogue.ui.views.settings.categories

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.capitalize
import androidx.compose.ui.text.intl.Locale
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alorma.compose.settings.ui.expressive.SettingsButtonGroup
import com.alorma.compose.settings.ui.expressive.SettingsMenuLink
import com.alorma.compose.settings.ui.expressive.SettingsSwitch
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.settings__appearance
import gamerlogue.sharedui.generated.resources.settings__content_width
import gamerlogue.sharedui.generated.resources.settings__dynamic_colors
import gamerlogue.sharedui.generated.resources.settings__language
import gamerlogue.sharedui.generated.resources.settings__rating_scale
import gamerlogue.sharedui.generated.resources.settings__review_mode
import gamerlogue.sharedui.generated.resources.settings__reviews
import gamerlogue.sharedui.generated.resources.settings__theme
import io.github.fopwoc.nav3ksp.annotation.Branch
import io.github.kdroidfilter.platformtools.getPlatform
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.ContrastW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.DevicesW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.LanguageW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.OpenInNewW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.RateReviewW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.StarW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.WandStarsW500Rounded
import it.maicol07.gamerlogue.BuildConfig
import it.maicol07.gamerlogue.appLanguageSettingsOpener
import it.maicol07.gamerlogue.core.AppPreferences
import it.maicol07.gamerlogue.extensions.expressiveSegmentedColors
import it.maicol07.gamerlogue.extensions.getDisplayLanguage
import it.maicol07.gamerlogue.extensions.getFlag
import it.maicol07.gamerlogue.extensions.supportsDeviceColors
import it.maicol07.gamerlogue.extensions.supportsSystemAppLanguage
import it.maicol07.gamerlogue.ui.components.RatingScale
import it.maicol07.gamerlogue.ui.components.ReviewMode
import it.maicol07.gamerlogue.ui.components.SectionIcon
import it.maicol07.gamerlogue.ui.components.layout.ContentWidth
import it.maicol07.gamerlogue.ui.components.layout.ScreenScaffold
import it.maicol07.gamerlogue.ui.components.layout.SegmentedListLayout
import it.maicol07.gamerlogue.ui.components.layout.readableWidth
import it.maicol07.gamerlogue.ui.navigation.DetailPaneMetadata
import it.maicol07.gamerlogue.ui.navigation.RootTree
import it.maicol07.gamerlogue.ui.theme.AppTheme
import it.maicol07.gamerlogue.ui.theme.Dimens
import it.maicol07.gamerlogue.ui.views.settings.components.SettingsGroupHeader
import it.maicol07.gamerlogue.ui.views.settings.components.SingleChoiceAlertDialog
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/** Theme, device colors, content width and language rows. */
private const val SEGMENTS_WITH_DEVICE_COLORS = 4

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Branch(RootTree::class, metadata = DetailPaneMetadata::class)
@Composable
fun AppearanceView() = ScreenScaffold(title = Res.string.settings__appearance) {
    Column(
        Modifier
            .padding(horizontal = Dimens.ScreenPadding)
            .verticalScroll(rememberScrollState())
            .readableWidth()
            .navigationBarsPadding()
            .padding(bottom = Dimens.ScreenPadding)
    ) {
        AppearanceSettings()
        SettingsGroupHeader(stringResource(Res.string.settings__reviews))
        ReviewSettings()
    }
}

/** Theme, device colors and language, bound to [AppPreferences]; the onboarding shows them too. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun AppearanceSettings() = SegmentedListLayout {
    // Injected in the body: nav3ksp turns @Branch parameters into nav key properties.
    val preferences = koinInject<AppPreferences>()
    val theme by preferences.theme.collectAsStateWithLifecycle()
    val useDynamicColors by preferences.useDynamicColors.collectAsStateWithLifecycle()
    val language by preferences.language.collectAsStateWithLifecycle()
    val contentWidth by preferences.contentWidth.collectAsStateWithLifecycle()

    // The device colors row only exists on some platforms, so the segment count follows it.
    val showDynamicColors = getPlatform().supportsDeviceColors()
    val count = if (showDynamicColors) SEGMENTS_WITH_DEVICE_COLORS else SEGMENTS_WITH_DEVICE_COLORS - 1

    ThemeSection(
        theme = theme,
        onThemeSelect = preferences::setTheme,
        shapes = ListItemDefaults.segmentedShapes(0, count)
    )

    if (showDynamicColors) {
        DynamicColorsSwitch(
            useDynamicColors = useDynamicColors,
            onDynamicColorsToggle = preferences::setUseDynamicColors,
            shapes = ListItemDefaults.segmentedShapes(1, count)
        )
    }

    ContentWidthSection(
        contentWidth = contentWidth,
        onContentWidthSelect = preferences::setContentWidth,
        shapes = ListItemDefaults.segmentedShapes(count - 2, count)
    )

    LanguageSection(language, preferences::setLanguage, ListItemDefaults.segmentedShapes(count - 1, count))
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

/** Whether pages stay capped and centered on a wide window or fill it. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ContentWidthSection(
    contentWidth: ContentWidth,
    onContentWidthSelect: (ContentWidth) -> Unit,
    shapes: ListItemShapes
) {
    val labels = ContentWidth.entries.associateWith { stringResource(it.label) }

    SettingsButtonGroup(
        title = { Text(stringResource(Res.string.settings__content_width)) },
        items = ContentWidth.entries,
        selectedItem = contentWidth,
        onItemSelected = onContentWidthSelect,
        icon = {
            SectionIcon(
                Icons.DevicesW500Rounded,
                MaterialShapes.Cookie4Sided,
                MaterialTheme.colorScheme.primaryContainer,
                MaterialTheme.colorScheme.onPrimaryContainer
            )
        },
        itemTitleMap = { labels.getValue(it) },
        colors = ListItemDefaults.expressiveSegmentedColors(),
        shapes = shapes
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ThemeSection(theme: AppTheme, onThemeSelect: (AppTheme) -> Unit, shapes: ListItemShapes) {
    val themeStrings = AppTheme.entries.associateWith { stringResource(it.label) }

    SettingsButtonGroup(
        title = { Text(stringResource(Res.string.settings__theme)) },
        items = AppTheme.entries,
        selectedItem = theme,
        onItemSelected = onThemeSelect,
        icon = {
            SectionIcon(
                Icons.ContrastW500Rounded,
                MaterialShapes.Cookie4Sided,
                MaterialTheme.colorScheme.primaryContainer,
                MaterialTheme.colorScheme.onPrimaryContainer
            )
        },
        itemTitleMap = { themeStrings.getValue(it) },
        colors = ListItemDefaults.expressiveSegmentedColors(),
        shapes = shapes
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LanguageSection(selectedLanguage: String?, onLanguageSelect: (Locale?) -> Unit, shapes: ListItemShapes) {
    var languageDialogOpen by remember { mutableStateOf(false) }

    val supportsSystemAppLanguage = getPlatform().supportsSystemAppLanguage()

    val openAppLanguageSettings = appLanguageSettingsOpener()

    // The stored override wins; with none, whatever the platform resolved is what is shown.
    val currentLanguage = BuildConfig.AVAILABLE_LANGUAGES.getOrElse(
        selectedLanguage ?: LocalLocale.current.language
    ) { BuildConfig.AVAILABLE_LANGUAGES["en"] }

    SettingsMenuLink(
        title = { Text(stringResource(Res.string.settings__language)) },
        subtitle = currentLanguage?.let { { Text(it.displayName()) } },
        icon = {
            SectionIcon(
                Icons.LanguageW500Rounded,
                MaterialShapes.Clover4Leaf,
                MaterialTheme.colorScheme.tertiaryContainer,
                MaterialTheme.colorScheme.onTertiaryContainer
            )
        },
        action = if (supportsSystemAppLanguage) {
            { Icon(Icons.OpenInNewW500Rounded, null) }
        } else {
            null
        },
        onClick = {
            if (supportsSystemAppLanguage) openAppLanguageSettings() else languageDialogOpen = true
        },
        colors = ListItemDefaults.expressiveSegmentedColors(),
        shapes = shapes
    )

    if (languageDialogOpen) {
        SingleChoiceAlertDialog(
            dialogTitle = stringResource(Res.string.settings__language),
            items = BuildConfig.AVAILABLE_LANGUAGES.values.toList(),
            selectedItem = currentLanguage,
            onItemSelect = {
                onLanguageSelect(it)
                languageDialogOpen = false
            },
            // No language follows the system's.
            onClear = {
                onLanguageSelect(null)
                languageDialogOpen = false
            },
            onDismiss = { languageDialogOpen = false },
            itemIcon = { locale ->
                locale.getFlag()?.let {
                    Image(
                        it,
                        null,
                        Modifier.clip(MaterialTheme.shapes.small)
                    )
                }
            },
            itemTitle = { it.displayName() },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DynamicColorsSwitch(
    useDynamicColors: Boolean,
    onDynamicColorsToggle: (Boolean) -> Unit,
    shapes: ListItemShapes
) = SettingsSwitch(
    useDynamicColors,
    title = { Text(stringResource(Res.string.settings__dynamic_colors)) },
    icon = {
        SectionIcon(
            Icons.WandStarsW500Rounded,
            MaterialShapes.Sunny,
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer
        )
    },
    onCheckedChange = onDynamicColorsToggle,
    colors = ListItemDefaults.expressiveSegmentedColors(),
    shapes = shapes
)

@Composable
private fun Locale.displayName(): String {
    val current = LocalLocale.current
    return getDisplayLanguage(current)?.capitalize(current).orEmpty()
}
