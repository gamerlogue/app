package it.maicol07.gamerlogue.ui.views.list

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.game__genres_title
import gamerlogue.sharedui.generated.resources.gamelist__add_condition
import gamerlogue.sharedui.generated.resources.gamelist__add_group
import gamerlogue.sharedui.generated.resources.gamelist__advanced_only
import gamerlogue.sharedui.generated.resources.gamelist__duplicate_group
import gamerlogue.sharedui.generated.resources.gamelist__filter_platforms
import gamerlogue.sharedui.generated.resources.gamelist__operator_none
import gamerlogue.sharedui.generated.resources.gamelist__remove_filter
import gamerlogue.sharedui.generated.resources.gamelist__remove_group
import gamerlogue.sharedui.generated.resources.gamelist__start_over
import gamerlogue.sharedui.generated.resources.gamelist__view_advanced
import gamerlogue.sharedui.generated.resources.gamelist__view_basic
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.core.AppPreferences
import it.maicol07.gamerlogue.data.LibraryEntrySchema.CompletionStatus
import it.maicol07.gamerlogue.services.ExternalService
import it.maicol07.gamerlogue.ui.WithTestKoin
import it.maicol07.gamerlogue.ui.defaultPreferences
import it.maicol07.gamerlogue.ui.string
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource

private val Rpg = GameOptions(GameOptionField.GENRE, OptionOperator.ANY, setOf(12))
private val NoSwitch = GameOptions(GameOptionField.PLATFORM, OptionOperator.NONE, setOf(130))

private fun advanced(vararg groups: List<FilterCondition>) = GameListFilterState(advanced = FilterQuery(groups.toList()))

/** The two views over a filter they can change. */
@OptIn(ExperimentalTestApi::class)
private class Views(private val test: ComposeUiTest, initial: GameListFilterState, val preferences: AppPreferences, scope: FilterSheetScope) {
    var filter by mutableStateOf(initial)

    init {
        test.setContent {
            WithTestKoin(preferences) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    FilterViews(filter, scope, FilterOptions.State(), { _, _ -> }, { filter = it })
                }
            }
        }
    }

    fun tap(label: StringResource) = tap(string(label))
    fun tap(label: String) {
        test.onNodeWithText(label).performScrollTo().performClick()
        test.waitForIdle()
    }
}

@OptIn(ExperimentalTestApi::class)
private fun views(
    filter: GameListFilterState,
    preferences: AppPreferences = defaultPreferences(),
    scope: FilterSheetScope = FilterSheetScope.GAMES,
    block: ComposeUiTest.(Views) -> Unit,
) = runComposeUiTest { block(Views(this, filter, preferences, scope)) }

@OptIn(ExperimentalTestApi::class)
class FilterViewsTest : StringSpec({
    "every basic filter survives the advanced view and back" {
        val span = DateSpan(LocalDate(2025, 1, 1), null)
        val filter = GameListFilterState(
            searchQuery = "zelda",
            sortField = SortField.NAME,
            minUserRating = 50f,
            maxUserRating = 95f,
            maxCriticsRating = 80f,
            minReleaseYear = 2000,
            releaseStatus = ReleaseStatusFilter.RELEASED,
            platformIds = setOf(6),
            playerPerspectiveIds = setOf(1),
            categoryIds = setOf(0),
            statusIds = setOf(4),
            genreIds = setOf(12, 31),
            themeIds = setOf(17),
            gameModeIds = setOf(2),
            companyIds = setOf(1, 2),
            companyRoles = mapOf(2 to setOf(CompanyRole.DEVELOPER)),
            franchiseIds = setOf(3),
            gameEngineIds = setOf(7),
            keywordIds = setOf(8),
            collectionIds = setOf(9),
            maxHoursToBeat = 20f,
            library = LibraryFilterState(
                sortField = LibrarySortField.RATING,
                completionStatus = CompletionStatus.MAIN_STORY,
                owned = true,
                ownedOn = ExternalService.STEAM,
                maxRating = 70f,
                minPlayedTime = 3,
                startDate = span,
                endDate = span,
                addedAt = span,
                serviceUpdatedAt = span,
            ),
            backlogOnly = true,
        )

        filter.toAdvanced().toBasic() shouldBe filter
        filter.toAdvanced().sameListAs(filter) shouldBe true
        GameListFilterState().toAdvanced().isActive shouldBe false
    }

    "what the basic view cannot hold stays advanced" {
        advanced(listOf(Rpg)).toBasic() shouldBe GameListFilterState(genreIds = setOf(12))
        advanced(listOf(NoSwitch)).toBasic() shouldBe null
        advanced(listOf(Rpg), listOf(NoSwitch)).toBasic() shouldBe null
        advanced(listOf(Rpg, Rpg.copy(ids = setOf(31)))).toBasic() shouldBe null
        advanced(listOf(GameNotSet(GameNumberField.USER_RATING))).toBasic() shouldBe null
        advanced(listOf(LibraryCompletion(setOf(null)))).toBasic() shouldBe null
        advanced(listOf(TimeToBeat(null, 300f))).toBasic() shouldBe null
    }

    "a condition without a value, or its group, filters nothing" {
        val waiting = advanced(listOf(Rpg), listOf(Rpg.copy(ids = emptySet())), emptyList())

        waiting.sameListAs(advanced(listOf(Rpg))) shouldBe true
        advanced(emptyList()).hasActiveFilters shouldBe false
    }

    "clearing keeps the sort and the view" {
        advanced(listOf(Rpg)).copy(sortField = SortField.NAME).cleared() shouldBe
            GameListFilterState(sortField = SortField.NAME, advanced = FilterQuery(emptyList()))
    }

    "a preset is still applied after switching view" {
        val preset = GameListPreset(GameListPresetType.GENRE, 12, "RPG")

        preset.isAppliedTo(advanced(listOf(Rpg))) shouldBe true
        preset.isAppliedTo(advanced(listOf(NoSwitch))) shouldBe false
    }

    "every condition belongs to one field" {
        ConditionField.entries.forEach { field ->
            field.blank.conditionField shouldBe field
            field.notSet?.conditionField shouldBe (if (field.notSet == null) null else field)
        }
    }

    "the switch converts the filters and is remembered" {
        views(GameListFilterState(genreIds = setOf(12))) { views ->
            views.tap(Res.string.gamelist__view_advanced)
            views.filter shouldBe advanced(listOf(Rpg))
            views.preferences.advancedFilters shouldBe true

            views.tap(Res.string.gamelist__view_basic)
            views.filter shouldBe GameListFilterState(genreIds = setOf(12))
            views.preferences.advancedFilters shouldBe false
        }
    }

    "it opens in the last view used" {
        views(GameListFilterState(genreIds = setOf(12)), defaultPreferences { advancedFilters = true }) { views ->
            waitForIdle()
            views.filter shouldBe advanced(listOf(Rpg))
        }
    }

    "filters that don't fit the basic view are only dropped on request" {
        val filter = advanced(listOf(NoSwitch))
        views(filter) { views ->
            views.tap(Res.string.gamelist__view_basic)
            onNodeWithText(string(Res.string.gamelist__advanced_only)).assertExists()
            views.filter shouldBe filter

            views.tap(Res.string.gamelist__start_over)
            views.filter shouldBe GameListFilterState()
        }
    }

    "a condition is added, given an operator and a value" {
        views(advanced()) { views ->
            views.tap(Res.string.gamelist__add_condition)
            views.tap(Res.string.gamelist__filter_platforms)
            views.tap(Res.string.gamelist__operator_none)
            views.tap("Switch")

            views.filter shouldBe advanced(listOf(NoSwitch))
        }
    }

    "a group is duplicated as an alternative" {
        views(advanced(listOf(Rpg))) { views ->
            onNodeWithContentDescription(string(Res.string.gamelist__duplicate_group)).performScrollTo().performClick()
            waitForIdle()

            views.filter shouldBe advanced(listOf(Rpg), listOf(Rpg))
        }
    }

    "a removed condition or group leaves the others as they were" {
        views(advanced(listOf(Rpg, NoSwitch), listOf(Rpg))) { views ->
            val removeGenre = string(Res.string.gamelist__remove_filter, string(Res.string.game__genres_title))
            onAllNodesWithContentDescription(removeGenre)[0].performScrollTo().performClick()
            waitForIdle()
            views.filter shouldBe advanced(listOf(NoSwitch), listOf(Rpg))
            onNodeWithText(string(Res.string.gamelist__filter_platforms)).assertExists()

            onAllNodesWithContentDescription(string(Res.string.gamelist__remove_group))[0].performScrollTo().performClick()
            waitForIdle()
            views.filter shouldBe advanced(listOf(Rpg))
            onNodeWithText(string(Res.string.game__genres_title)).assertExists()
        }
    }

    "the time to beat allows no alternative outside the library" {
        views(advanced(listOf(TimeToBeat(null, 10f)))) {
            onNodeWithText(string(Res.string.gamelist__add_group)).assertIsNotEnabled()
        }
        views(advanced(listOf(TimeToBeat(null, 10f))), scope = FilterSheetScope.LIBRARY) { views ->
            views.tap(Res.string.gamelist__add_group)
            views.filter.advanced?.groups?.size shouldBe 2
        }
    }
})
