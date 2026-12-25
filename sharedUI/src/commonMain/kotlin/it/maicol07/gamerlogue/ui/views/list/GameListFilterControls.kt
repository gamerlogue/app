@file:Suppress("TooManyFunctions")

package it.maicol07.gamerlogue.ui.views.list

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.RangeSliderState
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import at.released.igdbclient.model.IgdbImageSize
import at.released.igdbclient.util.igdbImageUrl
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.gamelist__columns_auto
import gamerlogue.sharedui.generated.resources.gamelist__columns_count
import gamerlogue.sharedui.generated.resources.gamelist__filter_type_to_search
import gamerlogue.sharedui.generated.resources.gamelist__grid_columns
import gamerlogue.sharedui.generated.resources.gamelist__sort_dir_asc
import gamerlogue.sharedui.generated.resources.gamelist__sort_dir_desc
import gamerlogue.sharedui.generated.resources.gamelist__sort_disabled_search
import gamerlogue.sharedui.generated.resources.gamelist__sort_field
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.ArrowDownwardW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.ArrowUpwardW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.CloseW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.Grid4x4W500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.SearchW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.SortW500Rounded
import it.maicol07.gamerlogue.extensions.igdb.icon
import it.maicol07.gamerlogue.ui.components.ConnectedButtonGroup
import it.maicol07.gamerlogue.ui.components.RemoteImage
import it.maicol07.gamerlogue.ui.components.SectionIcon
import it.maicol07.gamerlogue.ui.components.SingleSelectConnectedButtonGroup
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val LogoSize = 18.dp
private val CardPadding = 16.dp
private val CardContentGap = 12.dp

/** Added to [CardGap] above a group title. */
private val GroupGap = 12.dp
private const val OptionsFadeInMillis = 200
private const val OptionsFadeOutMillis = 120

/** Incoming options slide up from a quarter of their own height. */
private const val SlideFraction = 4

/**
 * Grid column count, one slider stop per column from [MinColumns] to [MaxColumns], below them the automatic stop
 * (`null`), which fits as many columns as the width allows.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GridColumnsSection(columnCount: Int?, onColumnCountChange: (Int?) -> Unit) = FilterCard {
    FilterSectionHeader(icon = Icons.Grid4x4W500Rounded, title = Res.string.gamelist__grid_columns) {
        HeaderValue(
            if (columnCount == null) {
                stringResource(Res.string.gamelist__columns_auto)
            } else {
                pluralStringResource(Res.plurals.gamelist__columns_count, columnCount, columnCount)
            }
        )
    }
    val sliderValue = (columnCount ?: AutoColumnsStop).toFloat()
    val sliderState = remember {
        SliderState(
            sliderValue,
            steps = MaxColumns - AutoColumnsStop - 1,
            trackRange = AutoColumnsStop.toFloat()..MaxColumns.toFloat()
        )
    }
    // Follows external changes too, e.g. the reset button.
    LaunchedEffect(sliderValue) { sliderState.value = sliderValue }
    Slider(
        state = sliderState,
        onValueChange = {
            sliderState.value = it
            onColumnCountChange(it.toInt().takeIf { count -> count >= MinColumns })
        },
        modifier = Modifier.fillMaxWidth()
    )
}

private const val AutoColumnsStop = MinColumns - 1

internal fun Set<Int>.toggle(id: Int, isChecked: Boolean) = if (isChecked) this + id else this - id

/**
 * Sort field and direction. IGDB cannot sort a search, so the whole group is disabled while a
 * query is active rather than silently ignored.
 */
@Composable
internal fun SortSection(filterState: GameListFilterState, onFilterChange: (GameListFilterState) -> Unit) {
    val sortEnabled = filterState.searchQuery.isBlank()
    FilterCard {
        FilterSectionHeader(icon = Icons.SortW500Rounded, title = Res.string.gamelist__sort_field) {
            SortDirectionButton(
                direction = filterState.sortDirection,
                enabled = sortEnabled,
                onDirectionChange = { onFilterChange(filterState.copy(sortDirection = it)) }
            )
        }
        SingleSelectConnectedButtonGroup(
            options = SortField.entries,
            selected = filterState.sortField,
            onSelectedChange = { newField ->
                onFilterChange(filterState.copy(sortField = newField ?: SortField.POPULARITY))
            },
            toggleButtonText = { field -> stringResource(field.label) },
            toggleButtonEnabled = { sortEnabled },
            deselectable = false
        )
        if (!sortEnabled) {
            Text(
                text = stringResource(Res.string.gamelist__sort_disabled_search),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Heading of a group of filter cards, set off from the group above by extra space. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun FilterGroupTitle(title: StringResource) = Text(
    text = stringResource(title),
    style = MaterialTheme.typography.titleLargeEmphasized,
    color = MaterialTheme.colorScheme.primary,
    modifier = Modifier.padding(top = GroupGap).semantics { heading() }
)

/** Flips the sort [direction]; the arrow shows the current one. */
@Composable
internal fun SortDirectionButton(
    direction: SortDirection,
    enabled: Boolean,
    onDirectionChange: (SortDirection) -> Unit
) {
    val descending = direction == SortDirection.DESC
    IconButton(
        enabled = enabled,
        shapes = IconButtonDefaults.shapes(),
        onClick = { onDirectionChange(if (descending) SortDirection.ASC else SortDirection.DESC) }
    ) {
        Icon(
            imageVector = if (descending) Icons.ArrowDownwardW500Rounded else Icons.ArrowUpwardW500Rounded,
            contentDescription = stringResource(
                if (descending) Res.string.gamelist__sort_dir_desc else Res.string.gamelist__sort_dir_asc
            ),
            tint = MaterialTheme.colorScheme.primary
        )
    }
}

/**
 * A filter section over a fixed option set: header plus a multi-select button group.
 *
 * [idOf] maps an option to the id stored in [GameListFilterState] — IGDB enums are stored by ordinal,
 * entities by their own id.
 */
@Composable
internal fun <T> MultiSelectFilterSection(
    icon: ImageVector,
    title: StringResource,
    options: List<T>,
    idOf: (T) -> Int,
    selected: Set<Int>,
    onSelectedChange: (Set<Int>) -> Unit,
    label: @Composable (T) -> String,
    optionIcon: (T) -> ImageVector? = { null },
) {
    FilterCard {
        FilterSectionHeader(icon = icon, title = title)
        ConnectedButtonGroup(
            options = options,
            checked = { option -> selected.contains(idOf(option)) },
            onCheckedChange = { option, isChecked -> onSelectedChange(selected.toggle(idOf(option), isChecked)) },
            toggleButtonText = label,
            toggleButtonIcon = optionIcon,
            showChecks = true,
            multiple = true
        )
    }
}

/**
 * A filter section over a numeric range: header with the current span plus a range slider.
 *
 * The span is only applied on release: every change reloads the list, so applying each drag frame
 * would fire (and cancel) one IGDB request per frame and blank the grid meanwhile.
 */
@Composable
internal fun RangeFilterSection(
    icon: ImageVector,
    title: StringResource,
    trailingText: @Composable (ClosedFloatingPointRange<Float>) -> String,
    value: ClosedFloatingPointRange<Float>,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChangeFinished: (ClosedFloatingPointRange<Float>) -> Unit,
) {
    val state = remember(value, steps, valueRange) {
        RangeSliderState(value.start, value.endInclusive, steps, trackRange = valueRange)
    }
    FilterCard {
        FilterSectionHeader(icon = icon, title = title) {
            HeaderValue(trailingText(state.startValue..state.endValue))
        }
        RangeSlider(
            state = state,
            onValueChange = {
                state.startValue = it.start
                state.endValue = it.endInclusive
            },
            onValueChangeFinished = { onValueChangeFinished(state.startValue..state.endValue) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * A filter section whose options come from IGDB: a search field plus a button group listing the
 * matches (or a curated fallback when the field is empty).
 *
 * Already-selected options stay in the group even after the query changes, otherwise a selection
 * made from a search result would silently disappear from the UI while still filtering the list.
 * Their names come from [knownOptions], which the view model keeps even while the sheet is closed.
 */
@Composable
internal fun SearchableFilterSection(
    icon: ImageVector,
    title: StringResource,
    placeholder: String,
    target: FilterSearchTarget,
    defaultOptions: List<NamedSearchResult>,
    searchState: FilterSearchState,
    knownOptions: Map<Int, NamedSearchResult>,
    selected: Set<Int>,
    onFilterSearch: (FilterSearchTarget, String) -> Unit,
    onSelectedChange: (Set<Int>) -> Unit,
    showLogos: Boolean = false,
    extraContent: @Composable (selected: List<NamedSearchResult>) -> Unit = {},
) {
    val options = searchState.results.ifEmpty { defaultOptions }
    val selectedOptions = selected.mapNotNull { knownOptions[it] }
    val display = (selectedOptions + options).distinctBy { it.id }

    FilterCard {
        FilterSectionHeader(icon = icon, title = title)
        FilterSearchBar(
            query = searchState.query,
            onQueryChange = { onFilterSearch(target, it) },
            placeholder = placeholder,
            loading = searchState.loading
        )
        // Keyed on the option ids, so a new set of results animates in, but merely checking one
        // of the buttons already on screen does not re-run the transition.
        AnimatedContent(
            targetState = display,
            contentKey = { options -> options.map(NamedSearchResult::id) },
            transitionSpec = {
                (fadeIn(tween(OptionsFadeInMillis)) + slideInVertically { it / SlideFraction })
                    .togetherWith(fadeOut(tween(OptionsFadeOutMillis)))
            }
        ) { options ->
            if (options.isEmpty()) {
                Text(
                    text = stringResource(Res.string.gamelist__filter_type_to_search),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                ConnectedButtonGroup(
                    options = options,
                    checked = { option -> selected.contains(option.id) },
                    onCheckedChange = { option, isChecked -> onSelectedChange(selected.toggle(option.id, isChecked)) },
                    toggleButtonText = { option -> option.name },
                    toggleButtonLeading = if (showLogos) {
                        { option -> OptionLogo(option, icon) }
                    } else {
                        null
                    },
                    showChecks = true,
                    multiple = true
                )
            }
        }
        extraContent(selectedOptions)
    }
}

@Composable
private fun OptionLogo(option: NamedSearchResult, fallbackIcon: ImageVector) {
    val logoUrl = option.logoImageId?.let { igdbImageUrl(it, IgdbImageSize.LOGO_MEDIUM) }
    if (logoUrl != null) {
        RemoteImage(
            url = logoUrl,
            contentDescription = option.name,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(LogoSize)
        )
    } else {
        Icon(fallbackIcon, contentDescription = null, modifier = Modifier.size(LogoSize))
    }
}

/**
 * Plain search field for a filter section.
 *
 * Not a [androidx.compose.material3.DockedSearchBar]: that one hardcodes `width(SearchBarMinWidth)`
 * after the caller's modifier, so it cannot fill the sheet, and the trailing icon ends up short of
 * the edge. Nothing here ever expands, so a text field is the right component.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FilterSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(placeholder) },
        leadingIcon = { Icon(Icons.SearchW500Rounded, contentDescription = null) },
        trailingIcon = {
            if (loading) {
                LoadingIndicator(modifier = Modifier.size(LogoSize))
            } else if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }, shapes = IconButtonDefaults.shapes()) {
                    Icon(Icons.CloseW500Rounded, contentDescription = null)
                }
            }
        },
        singleLine = true,
        shape = MaterialTheme.shapes.large,
        modifier = modifier.fillMaxWidth()
    )
}

/** A tonal container for one filter section, set apart from the sheet surface behind it. */
@Composable
internal fun FilterCard(content: @Composable ColumnScope.() -> Unit) = Surface(
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    shape = MaterialTheme.shapes.large,
    modifier = Modifier.fillMaxWidth()
) {
    Column(
        modifier = Modifier.padding(CardPadding),
        verticalArrangement = Arrangement.spacedBy(CardContentGap),
        content = content
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun FilterSectionHeader(
    icon: ImageVector,
    title: StringResource,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(CardContentGap),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SectionIcon(
            icon = icon,
            shape = MaterialShapes.Cookie6Sided,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
        Text(
            text = stringResource(title),
            style = MaterialTheme.typography.titleMediumEmphasized,
            modifier = Modifier.weight(1f)
        )
        trailing()
    }
}

/** The current value shown at the end of a [FilterSectionHeader]. */
@Composable
internal fun HeaderValue(text: String) = Text(
    text = text,
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant
)
