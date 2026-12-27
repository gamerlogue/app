package it.maicol07.gamerlogue.ui.views.list

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.ai__filter
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import it.maicol07.gamerlogue.services.ai.AiException
import it.maicol07.gamerlogue.ui.FakeLocalAi
import it.maicol07.gamerlogue.ui.WithTestKoin
import it.maicol07.gamerlogue.ui.aiPreferences
import it.maicol07.gamerlogue.ui.components.layout.AppSnackbar
import it.maicol07.gamerlogue.ui.components.layout.LocalAppSnackbar
import it.maicol07.gamerlogue.ui.string

@OptIn(ExperimentalTestApi::class)
class AiFilterTest : StringSpec({
    "an answer replaces the filters and keeps the search" {
        val before = GameListFilterState(searchQuery = "zelda", genreIds = setOf(999))
        val after = before.withAiFilters("""```json {"modes": ["co-operative", "Telepathy"], "maxHoursToBeat": 10} ```""")

        after shouldBe GameListFilterState(searchQuery = "zelda", gameModeIds = setOf(3), maxHoursToBeat = 10f)
    }

    "values out of range are brought back in it" {
        GameListFilterState().withAiFilters("""{"maxHoursToBeat": 100000, "minRating": 900}""") shouldBe
            GameListFilterState(minUserRating = MaxRating)
    }

    "an answer with no usable filter is an error" {
        listOf("", "I can't", "} {", "{", "{}", """{"genres": ["Nonsense"]}""", """{"genres": 3}""").forEach { answer ->
            shouldThrow<AiException> { GameListFilterState().withAiFilters(answer) }
        }
    }

    "inverted ranges and non-finite numbers are ignored" {
        listOf(
            """{"minHoursToBeat": 40, "maxHoursToBeat": 10}""",
            """{"minYear": 2024, "maxYear": 2010}""",
            """{"minRating": NaN}""",
            """{"minHoursToBeat": Infinity}""",
            """{"maxHoursToBeat": -Infinity}""",
        ).forEach { answer ->
            shouldThrow<AiException> { GameListFilterState().withAiFilters(answer, FilterSheetScope.GAMES) }
        }
        listOf(
            """{"minHoursPlayed": 50, "maxHoursPlayed": 10}""",
            """{"myMinRating": 90, "myMaxRating": 20}""",
            """{"myMinRating": NaN}""",
        ).forEach { answer ->
            shouldThrow<AiException> { GameListFilterState().withAiFilters(answer, FilterSheetScope.LIBRARY) }
        }
    }

    "filters outside the active scope are ignored" {
        shouldThrow<AiException> {
            GameListFilterState().withAiFilters("""{"maxHoursToBeat": 10}""", FilterSheetScope.LIBRARY)
        }
        shouldThrow<AiException> {
            GameListFilterState().withAiFilters("""{"minHoursPlayed": 5, "myMinRating": 80}""", FilterSheetScope.GAMES)
        }
        shouldThrow<AiException> {
            GameListFilterState().withAiFilters("""{"maxHoursToBeat": 10, "minHoursPlayed": 5}""", FilterSheetScope.CALENDAR)
        }
    }

    "a description in words sets the filters" {
        val preferences = aiPreferences()
        val ai = FakeLocalAi { """{"modes": ["Co-operative"]}""" }
        var filters = GameListFilterState()
        runComposeUiTest {
            setContent {
                WithTestKoin(preferences, ai) {
                    val scope = rememberCoroutineScope()
                    CompositionLocalProvider(LocalAppSnackbar provides remember { AppSnackbar(SnackbarHostState(), scope) }) {
                        AiFilterField(filters, FilterSheetScope.LIBRARY) { filters = it }
                    }
                }
            }
            waitUntil { onAllNodesWithContentDescription(string(Res.string.ai__filter)).fetchSemanticsNodes().isNotEmpty() }
            onNode(hasSetTextAction()).performTextInput("something for two")
            onNodeWithContentDescription(string(Res.string.ai__filter)).performClick()
            waitUntil { filters.gameModeIds == setOf(3) }
        }
        ai.prompts.single() shouldContain "something for two"
    }
})
