package it.maicol07.gamerlogue.ui.views.list

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RangeSliderState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.common_close
import gamerlogue.sharedui.generated.resources.gamelist__add_condition
import gamerlogue.sharedui.generated.resources.gamelist__add_group
import gamerlogue.sharedui.generated.resources.gamelist__advanced_only
import gamerlogue.sharedui.generated.resources.gamelist__advanced_only_description
import gamerlogue.sharedui.generated.resources.gamelist__at_least
import gamerlogue.sharedui.generated.resources.gamelist__at_most
import gamerlogue.sharedui.generated.resources.gamelist__builder_hint
import gamerlogue.sharedui.generated.resources.gamelist__duplicate_group
import gamerlogue.sharedui.generated.resources.gamelist__edit_in_advanced
import gamerlogue.sharedui.generated.resources.gamelist__fewer_filters
import gamerlogue.sharedui.generated.resources.gamelist__group_game
import gamerlogue.sharedui.generated.resources.gamelist__group_library
import gamerlogue.sharedui.generated.resources.gamelist__max_hours
import gamerlogue.sharedui.generated.resources.gamelist__min_hours
import gamerlogue.sharedui.generated.resources.gamelist__more_filters
import gamerlogue.sharedui.generated.resources.gamelist__not_set
import gamerlogue.sharedui.generated.resources.gamelist__operator_all
import gamerlogue.sharedui.generated.resources.gamelist__operator_any
import gamerlogue.sharedui.generated.resources.gamelist__operator_none
import gamerlogue.sharedui.generated.resources.gamelist__or
import gamerlogue.sharedui.generated.resources.gamelist__pick_field
import gamerlogue.sharedui.generated.resources.gamelist__remove_filter
import gamerlogue.sharedui.generated.resources.gamelist__remove_group
import gamerlogue.sharedui.generated.resources.gamelist__search_companies
import gamerlogue.sharedui.generated.resources.gamelist__search_fields
import gamerlogue.sharedui.generated.resources.gamelist__start_over
import gamerlogue.sharedui.generated.resources.gamelist__time_to_beat_alone
import gamerlogue.sharedui.generated.resources.gamelist__view_advanced
import gamerlogue.sharedui.generated.resources.gamelist__view_basic
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.AddW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.CloseW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.ContentCopyW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.DeleteW500Rounded
import it.maicol07.gamerlogue.core.AppPreferences
import it.maicol07.gamerlogue.data.LibraryEntrySchema.CompletionStatus
import it.maicol07.gamerlogue.ui.components.ConnectedButtonGroup
import it.maicol07.gamerlogue.ui.components.SingleSelectConnectedButtonGroup
import it.maicol07.gamerlogue.ui.components.currentRatingScale
import it.maicol07.gamerlogue.ui.components.labelRes
import it.maicol07.gamerlogue.ui.views.settings.categories.icon
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.math.roundToInt

private val Gap = 12.dp
private val SmallGap = 8.dp

/** The views slide by this part of their width while they fade. */
private const val SlideFraction = 8

private val OptionOperator.label
    get() = when (this) {
        OptionOperator.ANY -> Res.string.gamelist__operator_any
        OptionOperator.ALL -> Res.string.gamelist__operator_all
        OptionOperator.NONE -> Res.string.gamelist__operator_none
    }

/**
 * The same filters in two views: the basic one, a section per field, and the advanced one, where conditions with their
 * own operators combine in alternative groups. It opens in the last one chosen.
 */
@Composable
internal fun FilterViews(
    filterState: GameListFilterState,
    scope: FilterSheetScope,
    options: FilterOptions.State,
    onFilterSearch: (FilterSearchTarget, String) -> Unit,
    onFilterChange: (GameListFilterState) -> Unit,
) {
    val preferences = koinInject<AppPreferences>()
    // Basic was asked for, but the filters in force don't fit in it.
    var basicAsked by remember { mutableStateOf(false) }
    val currentOnFilterChange by rememberUpdatedState(onFilterChange)
    LaunchedEffect(Unit) {
        if (preferences.advancedFilters && filterState.advanced == null) currentOnFilterChange(filterState.toAdvanced())
    }

    fun showBasic(filter: GameListFilterState) {
        preferences.advancedFilters = false
        basicAsked = false
        onFilterChange(filter)
    }

    val query = filterState.advanced
    SingleSelectConnectedButtonGroup(
        options = listOf(false, true),
        selected = query != null && !basicAsked,
        onSelectedChange = { advanced ->
            if (advanced == true) {
                preferences.advancedFilters = true
                basicAsked = false
                if (query == null) onFilterChange(filterState.toAdvanced())
            } else {
                filterState.toBasic()?.let(::showBasic) ?: run { basicAsked = true }
            }
        },
        toggleButtonText = { stringResource(if (it) Res.string.gamelist__view_advanced else Res.string.gamelist__view_basic) },
        deselectable = false,
    )
    val motion = MaterialTheme.motionScheme
    // The view on its way out keeps the filters it was showing.
    AnimatedContent(
        targetState = filterState to basicAsked,
        contentKey = { (filter, asked) -> filterView(filter, asked) },
        transitionSpec = {
            val towards = if (targetState.let { (filter, asked) -> filterView(filter, asked) } == FilterView.BUILDER) 1 else -1
            val enter = slideInHorizontally(motion.defaultSpatialSpec()) { towards * it / SlideFraction } + fadeIn(motion.defaultEffectsSpec())
            val exit = slideOutHorizontally(motion.defaultSpatialSpec()) { -towards * it / SlideFraction } + fadeOut(motion.fastEffectsSpec())
            enter togetherWith exit using SizeTransform(clip = false) { _, _ -> motion.defaultSpatialSpec() }
        },
    ) { (filter, asked) ->
        when (filterView(filter, asked)) {
            FilterView.BASIC -> BasicFilters(filter, scope, options, onFilterSearch, onFilterChange)
            FilterView.ADVANCED_ONLY -> AdvancedOnlyCard(
                onEdit = { basicAsked = false },
                onStartOver = { showBasic(filter.cleared().copy(advanced = null, backlogOnly = filter.backlogOnly)) },
            )
            FilterView.BUILDER -> FilterBuilder(filter.advanced ?: FilterQuery(emptyList()), scope, options, onFilterSearch) {
                onFilterChange(filter.copy(advanced = it))
            }
        }
    }
}

private enum class FilterView { BASIC, ADVANCED_ONLY, BUILDER }

private fun filterView(filter: GameListFilterState, basicAsked: Boolean) = when {
    filter.advanced == null -> FilterView.BASIC
    basicAsked -> FilterView.ADVANCED_ONLY
    else -> FilterView.BUILDER
}

@Composable
private fun AdvancedOnlyCard(onEdit: () -> Unit, onStartOver: () -> Unit) = FilterCard {
    Text(stringResource(Res.string.gamelist__advanced_only), style = MaterialTheme.typography.titleMedium)
    Text(
        stringResource(Res.string.gamelist__advanced_only_description),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(SmallGap)) {
        FilledTonalButton(onClick = onEdit, shapes = ButtonDefaults.shapes()) {
            Text(stringResource(Res.string.gamelist__edit_in_advanced))
        }
        TextButton(onClick = onStartOver, shapes = ButtonDefaults.shapes()) { Text(stringResource(Res.string.gamelist__start_over)) }
    }
}

/** The most used filters, with the others behind a button; those are in view from the start when one of them is set. */
@Composable
private fun BasicFilters(
    filterState: GameListFilterState,
    scope: FilterSheetScope,
    options: FilterOptions.State,
    onFilterSearch: (FilterSearchTarget, String) -> Unit,
    onFilterChange: (GameListFilterState) -> Unit,
) = Column(verticalArrangement = Arrangement.spacedBy(Gap)) {
    var showMore by rememberSaveable { mutableStateOf(filterState.withoutMainFilters().hasActiveFilters) }
    MainFilterSections(filterState, scope, onFilterChange)
    TextButton(onClick = { showMore = !showMore }, shapes = ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(if (showMore) Res.string.gamelist__fewer_filters else Res.string.gamelist__more_filters))
    }
    AnimatedVisibility(showMore) {
        Column(verticalArrangement = Arrangement.spacedBy(Gap)) {
            MoreFilterSections(filterState, scope, options, onFilterSearch, onFilterChange)
        }
    }
}

/** Without the filters of [MainFilterSections] and the backlog toggle. */
private fun GameListFilterState.withoutMainFilters() = copy(
    genreIds = emptySet(),
    platformIds = emptySet(),
    minUserRating = 0f,
    maxUserRating = MaxRating,
    minReleaseYear = MinReleaseYear,
    maxReleaseYear = MaxReleaseYear,
    library = library.copy(completionStatus = null, minPlayedTime = null, maxPlayedTime = null),
    backlogOnly = false,
)

/** The groups of [query], each a card of conditions. One thing at a time is open: a condition, or the choice of a new one. */
@Composable
internal fun FilterBuilder(
    query: FilterQuery,
    scope: FilterSheetScope,
    options: FilterOptions.State,
    onFilterSearch: (FilterSearchTarget, String) -> Unit,
    onQueryChange: (FilterQuery) -> Unit,
) = Column(verticalArrangement = Arrangement.spacedBy(Gap)) {
    val groups = query.groups.ifEmpty { listOf(emptyList()) }
    // Group and condition; the position after the last condition is the choice of a new one, which then opens by itself.
    var open by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    // See FilterQuery: the time to beat cannot be an alternative outside the library.
    val timeToBeatAlone = scope != FilterSheetScope.LIBRARY && groups.any { group -> group.any { it is TimeToBeat } }
    val fields = conditionFields(scope).filterNot {
        it == ConditionField.TIME_TO_BEAT && scope != FilterSheetScope.LIBRARY && groups.size > 1
    }

    Text(
        stringResource(Res.string.gamelist__builder_hint),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    AnimatedItems(
        items = groups,
        onRemove = { index ->
            open = null
            onQueryChange(FilterQuery(groups.filterIndexed { i, _ -> i != index }))
        },
    ) { index, conditions, remove ->
        Column {
            if (index > 0) OrDivider(Modifier.padding(vertical = Gap))
            ConditionGroup(
                conditions = conditions,
                fields = fields,
                options = options,
                open = open?.takeIf { it.first == index }?.second,
                onOpen = { position -> open = position?.let { index to it } },
                onFilterSearch = onFilterSearch,
                onConditionsChange = { changed -> onQueryChange(FilterQuery(groups.mapIndexed { i, group -> if (i == index) changed else group })) },
                onDuplicate = if (timeToBeatAlone || conditions.isEmpty()) {
                    null
                } else {
                    {
                        open = null
                        onQueryChange(FilterQuery(groups.take(index + 1) + listOf(conditions) + groups.drop(index + 1)))
                    }
                },
                onRemove = remove.takeIf { groups.size > 1 },
            )
        }
    }
    FilledTonalButton(
        onClick = {
            open = groups.size to 0
            onQueryChange(FilterQuery(groups + listOf(emptyList())))
        },
        enabled = !timeToBeatAlone && groups.last().isNotEmpty(),
        shapes = ButtonDefaults.shapes(),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(stringResource(Res.string.gamelist__add_group))
    }
    if (timeToBeatAlone) {
        Text(
            stringResource(Res.string.gamelist__time_to_beat_alone),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun OrDivider(modifier: Modifier = Modifier) = Row(
    modifier = modifier,
    horizontalArrangement = Arrangement.spacedBy(Gap),
    verticalAlignment = Alignment.CenterVertically,
) {
    HorizontalDivider(Modifier.weight(1f))
    Text(
        stringResource(Res.string.gamelist__or),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
    )
    HorizontalDivider(Modifier.weight(1f))
}

/** [onDuplicate] and [onRemove] are null where the group cannot be duplicated or removed. */
@Composable
private fun ConditionGroup(
    conditions: List<FilterCondition>,
    fields: List<ConditionField>,
    options: FilterOptions.State,
    open: Int?,
    onOpen: (Int?) -> Unit,
    onFilterSearch: (FilterSearchTarget, String) -> Unit,
    onConditionsChange: (List<FilterCondition>) -> Unit,
    onDuplicate: (() -> Unit)?,
    onRemove: (() -> Unit)?,
) = FilterCard {
    val motion = MaterialTheme.motionScheme
    // No gap of the card between the two: it would show around a list of conditions still empty.
    Column {
        AnimatedItems(
            items = conditions,
            onRemove = { index ->
                onOpen(null)
                onConditionsChange(conditions.filterIndexed { i, _ -> i != index })
            },
        ) { index, condition, remove ->
            ConditionRow(
                condition = condition,
                options = options,
                expanded = open == index,
                onToggle = { onOpen(index.takeIf { open != index }) },
                onFilterSearch = onFilterSearch,
                onChange = { changed -> onConditionsChange(conditions.mapIndexed { i, other -> if (i == index) changed else other }) },
                onRemove = remove,
            )
        }
        AnimatedContent(
            targetState = open == conditions.size,
            transitionSpec = {
                fadeIn(motion.defaultEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec()) using
                    SizeTransform { _, _ -> motion.defaultSpatialSpec() }
            },
        ) { choosing ->
            if (choosing) {
                FieldPicker(fields, onClose = { onOpen(null) }) { onConditionsChange(conditions + it.blank) }
            } else {
                GroupActions(onAdd = { onOpen(conditions.size) }, onDuplicate, onRemove)
            }
        }
    }
}

@Composable
private fun GroupActions(onAdd: () -> Unit, onDuplicate: (() -> Unit)?, onRemove: (() -> Unit)?) = Row(
    verticalAlignment = Alignment.CenterVertically,
) {
    TextButton(onClick = onAdd, shapes = ButtonDefaults.shapes()) {
        Icon(Icons.AddW500Rounded, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
        Spacer(Modifier.size(ButtonDefaults.IconSpacing))
        Text(stringResource(Res.string.gamelist__add_condition))
    }
    Spacer(Modifier.weight(1f))
    onDuplicate?.let {
        IconButton(onClick = it, shapes = IconButtonDefaults.shapes()) {
            Icon(Icons.ContentCopyW500Rounded, contentDescription = stringResource(Res.string.gamelist__duplicate_group))
        }
    }
    onRemove?.let {
        IconButton(onClick = it, shapes = IconButtonDefaults.shapes()) {
            Icon(Icons.DeleteW500Rounded, contentDescription = stringResource(Res.string.gamelist__remove_group))
        }
    }
}

/** Takes the place of the button that opens it until a field is picked or [onClose]. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FieldPicker(fields: List<ConditionField>, onClose: () -> Unit, onPick: (ConditionField) -> Unit) {
    var search by remember { mutableStateOf("") }
    val found = fields.map { it to stringResource(it.label) }.filter { (_, label) -> label.contains(search.trim(), ignoreCase = true) }
    Column(verticalArrangement = Arrangement.spacedBy(SmallGap)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.gamelist__pick_field),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onClose, shapes = IconButtonDefaults.shapes()) {
                Icon(Icons.CloseW500Rounded, contentDescription = stringResource(Res.string.common_close))
            }
        }
        FilterSearchBar(query = search, onQueryChange = { search = it }, placeholder = stringResource(Res.string.gamelist__search_fields))
        found.groupBy { (field, _) -> field.inLibrary }.forEach { (inLibrary, group) ->
            // Only the library has both.
            if (fields.any { it.inLibrary }) {
                Text(
                    stringResource(if (inLibrary) Res.string.gamelist__group_library else Res.string.gamelist__group_game),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(SmallGap)) {
                group.forEach { (field, label) ->
                    AssistChip(
                        onClick = { onPick(field) },
                        label = { Text(label) },
                        leadingIcon = { Icon(field.icon, contentDescription = null, modifier = Modifier.size(AssistChipDefaults.IconSize)) },
                    )
                }
            }
        }
    }
}

/** The field and what is asked of it; tapping it opens its editor. */
@Composable
private fun ConditionRow(
    condition: FilterCondition,
    options: FilterOptions.State,
    expanded: Boolean,
    onToggle: () -> Unit,
    onFilterSearch: (FilterSearchTarget, String) -> Unit,
    onChange: (FilterCondition) -> Unit,
    onRemove: () -> Unit,
) = Column {
    val field = condition.conditionField
    val label = stringResource(field.label)
    Row(
        horizontalArrangement = Arrangement.spacedBy(Gap),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onToggle),
    ) {
        Icon(field.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column(Modifier.weight(1f).padding(vertical = SmallGap)) {
            Text(label, style = MaterialTheme.typography.titleSmall)
            Text(
                condition.summary(options.knownOptions, preset = null),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onRemove, shapes = IconButtonDefaults.shapes()) {
            Icon(Icons.CloseW500Rounded, contentDescription = stringResource(Res.string.gamelist__remove_filter, label))
        }
    }
    AnimatedVisibility(expanded) {
        Column(Modifier.padding(vertical = SmallGap), Arrangement.spacedBy(Gap)) {
            ConditionEditor(condition, options, onFilterSearch, onChange)
            field.notSet?.let { notSet ->
                FilterChip(
                    selected = condition == notSet,
                    onClick = { onChange(if (condition == notSet) field.blank else notSet) },
                    label = { Text(stringResource(Res.string.gamelist__not_set)) },
                )
            }
        }
    }
}

@Composable
@Suppress("CyclomaticComplexMethod")
private fun ConditionEditor(
    condition: FilterCondition,
    options: FilterOptions.State,
    onFilterSearch: (FilterSearchTarget, String) -> Unit,
    onChange: (FilterCondition) -> Unit,
) = when (condition) {
    is GameOptions -> GameOptionsEditor(condition, options, onFilterSearch, onChange)
    is GameCompanies -> CompaniesEditor(condition, options, onFilterSearch, onChange)
    is GameNumbers -> if (condition.field == GameNumberField.RELEASE_YEAR) {
        BoundFields(
            min = condition.min,
            max = condition.max,
            minLabel = stringResource(Res.string.gamelist__at_least),
            maxLabel = stringResource(Res.string.gamelist__at_most),
        ) { min, max ->
            onChange(condition.copy(min = min?.coerceIn(MinReleaseYear, MaxReleaseYear), max = max?.coerceIn(MinReleaseYear, MaxReleaseYear)))
        }
    } else {
        RatingSlider(condition.min?.toFloat(), condition.max?.toFloat(), RatingSteps, format = { it.roundToInt().toString() }) { min, max ->
            onChange(condition.copy(min = min?.roundToInt(), max = max?.roundToInt()))
        }
    }
    is GameReleased -> SingleSelectConnectedButtonGroup(
        options = listOf(ReleaseStatusFilter.RELEASED, ReleaseStatusFilter.UPCOMING),
        selected = if (condition.released) ReleaseStatusFilter.RELEASED else ReleaseStatusFilter.UPCOMING,
        onSelectedChange = { onChange(GameReleased(it == ReleaseStatusFilter.RELEASED)) },
        toggleButtonText = { stringResource(it.label) },
        deselectable = false,
    )
    is TimeToBeat -> HourFields(condition.minHours?.toInt(), condition.maxHours?.toInt()) { min, max ->
        onChange(TimeToBeat(min?.toFloat(), max?.toFloat()))
    }
    is LibraryNumbers -> when (condition.field) {
        LibraryNumberField.RATING -> RatingSlider(
            min = condition.min?.toFloat(),
            max = condition.max?.toFloat(),
            steps = EntryRatingSteps,
            format = currentRatingScale()::format,
        ) { min, max ->
            onChange(condition.copy(min = min?.roundToInt()?.toDouble(), max = max?.roundToInt()?.toDouble()))
        }
        LibraryNumberField.PLAYED_TIME -> HourFields(condition.min?.toInt(), condition.max?.toInt()) { min, max ->
            onChange(condition.copy(min = min?.toDouble(), max = max?.toDouble()))
        }
    }
    is LibraryDates -> DateSpanButton(condition.span.takeIf { condition.isComplete }) {
        onChange(condition.copy(span = it ?: DateSpan(null, null)))
    }
    is LibraryCompletion -> ConnectedButtonGroup(
        options = CompletionStatus.entries + null,
        checked = { it in condition.statuses },
        onCheckedChange = { status, isChecked ->
            onChange(LibraryCompletion(if (isChecked) condition.statuses + status else condition.statuses - status))
        },
        toggleButtonText = { stringResource(it?.displayName ?: Res.string.gamelist__not_set) },
        showChecks = true,
        multiple = true,
    )
    is LibraryOwned -> SingleSelectConnectedButtonGroup(
        options = listOf(true, false),
        selected = condition.owned,
        onSelectedChange = { onChange(LibraryOwned(it == true)) },
        toggleButtonText = { stringResource(it.ownedLabel) },
        deselectable = false,
    )
    is LibraryOwnedOn -> OwnedOnEditor(condition, onChange)
    // The chip below the editor says it all.
    is GameNotSet, is LibraryNumberNotSet, is LibraryDateNotSet -> Unit
}

@Composable
private fun OperatorButtons(selected: OptionOperator, operators: List<OptionOperator>, onSelect: (OptionOperator) -> Unit) =
    SingleSelectConnectedButtonGroup(
        options = operators,
        selected = selected,
        onSelectedChange = { it?.let(onSelect) },
        toggleButtonText = { stringResource(it.label) },
        deselectable = false,
    )

@Composable
private fun GameOptionsEditor(
    condition: GameOptions,
    options: FilterOptions.State,
    onFilterSearch: (FilterSearchTarget, String) -> Unit,
    onChange: (FilterCondition) -> Unit,
) = Column(verticalArrangement = Arrangement.spacedBy(Gap)) {
    OperatorButtons(
        selected = condition.operator,
        operators = OptionOperator.entries.filter { condition.field.multiple || it != OptionOperator.ALL },
    ) { onChange(condition.copy(operator = it)) }
    val target = condition.field.searchTarget
    if (target == null) {
        val fixed = condition.field.fixedOptions()
        // An option the list was opened on may not be among the ones offered.
        val others = condition.ids - fixed.mapTo(mutableSetOf()) { it.id }
        val names = condition.field.names(others, options.knownOptions, preset = null)
        ConnectedButtonGroup(
            options = fixed + others.map { FixedOption(it, names.getValue(it)) },
            checked = { it.id in condition.ids },
            onCheckedChange = { option, isChecked -> onChange(condition.copy(ids = condition.ids.toggle(option.id, isChecked))) },
            toggleButtonText = { it.name },
            toggleButtonIcon = { it.icon },
            showChecks = true,
            multiple = true,
        )
    } else {
        SearchableOptions(
            icon = condition.conditionField.icon,
            placeholder = target.placeholder?.let { stringResource(it) }.orEmpty(),
            target = target,
            defaultOptions = options.defaultOptions[target].orEmpty(),
            searchState = options.filterSearches[target] ?: FilterSearchState(),
            knownOptions = options.knownOptions[target].orEmpty(),
            selected = condition.ids,
            onFilterSearch = onFilterSearch,
            onSelectedChange = { onChange(condition.copy(ids = it)) },
            showLogos = target == FilterSearchTarget.ENGINE,
        )
    }
}

@Composable
private fun CompaniesEditor(
    condition: GameCompanies,
    options: FilterOptions.State,
    onFilterSearch: (FilterSearchTarget, String) -> Unit,
    onChange: (FilterCondition) -> Unit,
) = Column(verticalArrangement = Arrangement.spacedBy(Gap)) {
    val target = FilterSearchTarget.COMPANY
    val known = options.knownOptions[target].orEmpty()
    SearchableOptions(
        icon = ConditionField.COMPANY.icon,
        placeholder = stringResource(Res.string.gamelist__search_companies),
        target = target,
        defaultOptions = options.defaultOptions[target].orEmpty(),
        searchState = options.filterSearches[target] ?: FilterSearchState(),
        knownOptions = known,
        selected = condition.ids,
        onFilterSearch = onFilterSearch,
        onSelectedChange = { ids -> onChange(GameCompanies(ids, condition.roles.filterKeys { it in ids })) },
        showLogos = true,
    )
    CompanyRoles(condition.ids.mapNotNull { known[it] }, condition.roles) { onChange(condition.copy(roles = it)) }
}

@Composable
private fun OwnedOnEditor(condition: LibraryOwnedOn, onChange: (FilterCondition) -> Unit) =
    Column(verticalArrangement = Arrangement.spacedBy(Gap)) {
        OperatorButtons(condition.operator, OptionOperator.entries) { onChange(condition.copy(operator = it)) }
        ConnectedButtonGroup(
            options = StoreServices,
            checked = { it.name in condition.services },
            onCheckedChange = { service, isChecked ->
                onChange(condition.copy(services = if (isChecked) condition.services + service.name else condition.services - service.name))
            },
            toggleButtonText = { stringResource(it.labelRes()) },
            toggleButtonIcon = { it.icon() },
            showChecks = true,
            multiple = true,
        )
    }

/** A rating span on 0..[MaxRating]; a bound left at its end of the slider is none. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RatingSlider(min: Float?, max: Float?, steps: Int, format: (Float) -> String, onChange: (Float?, Float?) -> Unit) = Column {
    val state = remember(min, max, steps) { RangeSliderState(min ?: 0f, max ?: MaxRating, steps, trackRange = 0f..MaxRating) }
    HeaderValue("★ ${format(state.startValue)} – ${format(state.endValue)}")
    FilterRangeSlider(state) { range -> onChange(range.start.takeIf { it > 0f }, range.endInclusive.takeIf { it < MaxRating }) }
}

@Composable
private fun HourFields(min: Int?, max: Int?, onChange: (Int?, Int?) -> Unit) = BoundFields(
    min = min,
    max = max,
    minLabel = stringResource(Res.string.gamelist__min_hours),
    maxLabel = stringResource(Res.string.gamelist__max_hours),
    onChange = onChange,
)

/** The bounds of a span as two fields; an empty one is open. */
@Composable
private fun BoundFields(min: Int?, max: Int?, minLabel: String, maxLabel: String, onChange: (Int?, Int?) -> Unit) =
    Row(horizontalArrangement = Arrangement.spacedBy(Gap)) {
        HoursField(label = minLabel, value = min, onValueChange = { onChange(it, max) }, modifier = Modifier.weight(1f))
        HoursField(label = maxLabel, value = max, onValueChange = { onChange(min, it) }, modifier = Modifier.weight(1f))
    }
