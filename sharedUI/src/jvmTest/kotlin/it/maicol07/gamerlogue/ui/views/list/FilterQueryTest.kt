package it.maicol07.gamerlogue.ui.views.list

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.data.LibraryEntry
import it.maicol07.gamerlogue.data.LibraryEntrySchema.CompletionStatus
import it.maicol07.gamerlogue.services.ExternalService
import kotlinx.datetime.LocalDate

private const val NO_ADDONS = "game_type != "

private fun entry(id: Int, set: LibraryEntry.() -> Unit = {}) = LibraryEntry().apply {
    gameId = id
    owned = false
    set()
}

private fun genres(operator: OptionOperator, vararg ids: Int) = GameOptions(GameOptionField.GENRE, operator, ids.toSet())

private fun query(vararg groups: List<FilterCondition>) = FilterQuery(groups.toList())

private fun LibraryCondition.pick(vararg entries: LibraryEntry) = entries.filter(::matches).map { it.gameId }

class FilterQueryTest : StringSpec({
    "each operator has its own syntax" {
        query(listOf(genres(OptionOperator.ANY, 1, 2))).gamesClause(hideAddons = false) shouldBe "genres = (1,2)"
        query(listOf(genres(OptionOperator.ALL, 1, 2))).gamesClause(hideAddons = false) shouldBe "genres = [1,2]"
        query(listOf(genres(OptionOperator.NONE, 1, 2))).gamesClause(hideAddons = false) shouldBe "genres != (1,2)"
        query(listOf(GameNotSet(GameNumberField.USER_RATING))).gamesClause(hideAddons = false) shouldBe "rating = null"
    }

    "the groups are alternatives, closed in parentheses so other clauses can follow" {
        query(
            listOf(genres(OptionOperator.ANY, 12), GameNumbers(GameNumberField.USER_RATING, 80, null)),
            listOf(genres(OptionOperator.ANY, 31)),
        ).gamesClause(hideAddons = false) shouldBe "((genres = (12) & rating >= 80) | (genres = (31)))"
    }

    "a group without conditions lets every game through" {
        query(listOf(genres(OptionOperator.ANY, 12)), emptyList()).gamesClause(hideAddons = false) shouldBe ""
        query().gamesClause(hideAddons = false) shouldBe ""
    }

    "add-ons stay hidden in the groups that don't ask for a category" {
        val category = GameOptions(GameOptionField.CATEGORY, OptionOperator.ANY, setOf(1))

        query().gamesClause(hideAddons = true).startsWith(NO_ADDONS) shouldBe true
        query(listOf(category)).gamesClause(hideAddons = true) shouldBe "game_type = (1)"
        query(listOf(category), listOf(genres(OptionOperator.ANY, 12))).gamesClause(hideAddons = true)
            .startsWith("((game_type = (1)) | (genres = (12) & $NO_ADDONS") shouldBe true
    }

    "a span includes its bounds and leaves out the entries without a value" {
        val entries = arrayOf(entry(1) { playedTime = 600 }, entry(2) { playedTime = 601 }, entry(3))

        LibraryNumbers(LibraryNumberField.PLAYED_TIME, 10.0, null).pick(*entries) shouldContainExactly listOf(1, 2)
        LibraryNumbers(LibraryNumberField.PLAYED_TIME, null, 10.0).pick(*entries) shouldContainExactly listOf(1)
        LibraryNumberNotSet(LibraryNumberField.PLAYED_TIME).pick(*entries) shouldContainExactly listOf(3)
    }

    "dates compare by the day the server wrote" {
        val day = LocalDate(2026, 1, 1)
        val entries = arrayOf(
            entry(1) { createdAt = "2026-01-01T00:30:00+01:00" },
            entry(2) {
                createdAt = "2026-01-01T12:00:00+01:00"
                addedAt = "2020-05-05T12:00:00+02:00"
            },
        )

        LibraryDates(LibraryDateField.ADDED_AT, DateSpan(day, day)).pick(*entries) shouldContainExactly listOf(1)
        LibraryDateNotSet(LibraryDateField.START_DATE).pick(*entries) shouldContainExactly listOf(1, 2)
    }

    "the stores an entry is owned on take every operator" {
        val entries = arrayOf(entry(1) { ownedOn = listOf("STEAM", "GOG") }, entry(2) { ownedOn = listOf("STEAM") }, entry(3))
        val stores = setOf("STEAM", "GOG")

        LibraryOwnedOn(OptionOperator.ANY, stores).pick(*entries) shouldContainExactly listOf(1, 2)
        LibraryOwnedOn(OptionOperator.ALL, stores).pick(*entries) shouldContainExactly listOf(1)
        LibraryOwnedOn(OptionOperator.NONE, stores).pick(*entries) shouldContainExactly listOf(3)
    }

    "a library query joins what the app, the games and the times to beat know" {
        val entries = listOf(entry(1) { rating = 90 }, entry(2) { rating = 90 }, entry(3) { rating = 10 }, entry(4))
        val asked = mutableListOf<Pair<List<Int>, String>>()

        val matching = query(
            listOf(LibraryNumbers(LibraryNumberField.RATING, 80.0, null), genres(OptionOperator.ANY, 12)),
            listOf(TimeToBeat(null, 10f)),
        ).matchingGameIds(
            entries,
            gamesMatching = { ids, clause ->
                asked += ids to clause
                setOf(2)
            },
            beatenWithin = { ids, _ -> ids.filter { it == 4 }.toSet() },
        )

        matching shouldBe setOf(2, 4)
        asked shouldContainExactly listOf(listOf(1, 2) to "genres = (12)")
    }

    "a failed request fails the query, and no filter asks nothing" {
        val entries = listOf(entry(1))

        query(listOf(genres(OptionOperator.ANY, 12))).matchingGameIds(entries, { _, _ -> null }, { _, _ -> null }) shouldBe null
        query().matchingGameIds(entries, { _, _ -> null }, { _, _ -> null }) shouldBe setOf(1)
    }

    "the filter sheet's library filters become conditions" {
        LibraryFilterState().let { GameListFilterState(library = it) }.toQuery().groups.shouldBeEmpty()

        val span = DateSpan(LocalDate(2025, 1, 1), null)
        val filter = LibraryFilterState(
            completionStatus = CompletionStatus.FULL_100,
            owned = false,
            ownedOn = ExternalService.STEAM,
            minRating = 6f,
            minPlayedTime = 10,
            maxPlayedTime = 40,
            startDate = span,
            endDate = span,
            addedAt = span,
            serviceUpdatedAt = span,
        )
        GameListFilterState(library = filter, minHoursToBeat = 5f).toQuery().groups.single() shouldContainExactly listOf(
            LibraryCompletion(setOf(CompletionStatus.FULL_100)),
            LibraryOwned(false),
            LibraryOwnedOn(OptionOperator.ANY, setOf("STEAM")),
            // A rating bound left at the end of the slider is none: it would drop unrated entries.
            LibraryNumbers(LibraryNumberField.RATING, 6.0, null),
            LibraryNumbers(LibraryNumberField.PLAYED_TIME, 10.0, 40.0),
            LibraryDates(LibraryDateField.START_DATE, span),
            LibraryDates(LibraryDateField.END_DATE, span),
            LibraryDates(LibraryDateField.ADDED_AT, span),
            LibraryDates(LibraryDateField.SERVICE_UPDATED_AT, span),
            TimeToBeat(5f, null),
        )
    }
})
