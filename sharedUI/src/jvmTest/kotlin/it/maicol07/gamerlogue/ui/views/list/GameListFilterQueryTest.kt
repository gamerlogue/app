package it.maicol07.gamerlogue.ui.views.list

import at.released.igdbclient.apicalypse.apicalypseQuery
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.extensions.ApicalypseQueryBuilderWhereBuilder

private fun clauses(filter: GameListFilterState) =
    ApicalypseQueryBuilderWhereBuilder().apply { applyFilters(filter, baseGamesOnly = false) }.build()

private fun sorted(filter: GameListFilterState) = apicalypseQuery { applySort(filter) }.toString()

class GameListFilterQueryTest : StringSpec({
    "the default filters add no clause" {
        clauses(GameListFilterState()) shouldBe ""
    }

    "ratings and years become ranges, their bounds included" {
        clauses(
            GameListFilterState(
                minUserRating = 50f,
                maxUserRating = 90f,
                minCriticsRating = 40f,
                maxCriticsRating = 80f,
                minReleaseYear = 2000,
                maxReleaseYear = 2001,
            )
        ) shouldBe "rating >= 50 & rating <= 90 & aggregated_rating >= 40 & aggregated_rating <= 80 & " +
            "first_release_date >= 946684800 & first_release_date <= 1009843199"
    }

    "every id set matches any of its ids, in the sheet's order" {
        clauses(
            GameListFilterState(
                platformIds = setOf(6, 48),
                playerPerspectiveIds = setOf(1),
                categoryIds = setOf(0),
                statusIds = setOf(4),
                genreIds = setOf(5),
                themeIds = setOf(17),
                gameModeIds = setOf(2),
                franchiseIds = setOf(3),
                gameEngineIds = setOf(7),
                keywordIds = setOf(8),
                collectionIds = setOf(9),
            )
        ) shouldBe "platforms = (6,48) & player_perspectives = (1) & game_type = (0) & status = (4) & genres = (5) & " +
            "themes = (17) & game_modes = (2) & franchises = (3) & game_engines = (7) & keywords = (8) & collections = (9)"
    }

    "a company's roles apply to that company alone" {
        clauses(
            GameListFilterState(
                companyIds = setOf(1, 2),
                companyRoles = mapOf(2 to setOf(CompanyRole.DEVELOPER, CompanyRole.PUBLISHER)),
            )
        ) shouldBe "(involved_companies.company = 1 | (involved_companies.company = 2 & " +
            "(involved_companies.developer = true | involved_companies.publisher = true)))"
    }

    "the sort follows the field and direction, but never a search" {
        sorted(GameListFilterState(sortField = SortField.NAME, sortDirection = SortDirection.ASC)) shouldBe "s name asc;"
        sorted(GameListFilterState()) shouldBe "s rating desc;"
        sorted(GameListFilterState(searchQuery = "zelda")) shouldBe ""
    }
})
