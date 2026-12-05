package it.maicol07.gamerlogue.ui.views.list

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GameListPresetTest {
    @Test
    fun fixedListPresetSetsItsFilterOnly() {
        val filter = GameListPreset(GameListPresetType.GENRE, 12, "RPG").applyTo(GameListFilterState())

        assertEquals(setOf(12), filter.genreIds)
        assertEquals(GameListFilterState().copy(genreIds = setOf(12)), filter)
    }

    @Test
    fun companyPresetCarriesItsRole() {
        val filter = GameListPreset(GameListPresetType.PUBLISHER, 7, "Nintendo").applyTo(GameListFilterState())

        assertEquals(setOf(7), filter.companyIds)
        assertEquals(mapOf(7 to setOf(CompanyRole.PUBLISHER)), filter.companyRoles)
    }

    @Test
    fun searchablePresetIsNamedInInitialState() {
        val preset = GameListPreset(GameListPresetType.ENGINE, 3, "Unreal Engine")

        assertTrue(GameListViewModel.UiState.from(preset).filterState.hasActiveFilters)
        assertEquals("Unreal Engine", preset.knownOptions[FilterSearchTarget.ENGINE]?.get(3)?.name)
    }

    @Test
    fun collectionPresetStartsInReleaseOrder() {
        val filter = GameListPreset(GameListPresetType.COLLECTION, 5, "Grand Theft Auto").initialFilter()

        assertEquals(setOf(5), filter.collectionIds)
        assertEquals(SortField.RELEASE_DATE, filter.sortField)
        assertEquals(SortDirection.ASC, filter.sortDirection)
    }

    @Test
    fun presetStaysAppliedUntilItsFilterIsRemoved() {
        val preset = GameListPreset(GameListPresetType.DEVELOPER, 7, "Nintendo")
        val filter = preset.applyTo(GameListFilterState())

        assertTrue(preset.isAppliedTo(filter.copy(sortField = SortField.NAME)))
        assertFalse(preset.isAppliedTo(filter.copy(companyIds = emptySet(), companyRoles = emptyMap())))
    }
}
