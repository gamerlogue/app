package it.maicol07.gamerlogue.ui.views.bulk

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GameSelectionTest {
    @Test
    fun deselectingTheLastGameStopsSelecting() {
        val selection = GameSelection()
        // The bar's own button starts with nothing selected yet.
        selection.start()
        assertTrue(selection.active)

        selection.toggle(1)
        selection.toggle(2)
        selection.toggle(1)
        assertTrue(selection.active)

        selection.toggle(2)
        assertFalse(selection.active)
    }
}
