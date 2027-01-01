package it.maicol07.gamerlogue.ui.views.list

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.maps.shouldContainExactly
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.data.GameLibraryStatus
import it.maicol07.gamerlogue.data.LibraryEntry
import it.maicol07.gamerlogue.extensions.currentUserEntries
import it.maicol07.spraypaintkt.SortDirection as ApiSortDirection

class LibraryFilterStateTest : StringSpec({
    "only the sort goes to the backend" {
        val filter = LibraryFilterState(sortField = LibrarySortField.START_DATE, sortDirection = SortDirection.ASC, owned = false, minRating = 6f)

        val scope = LibraryEntry.currentUserEntries(GameLibraryStatus.PLAYING).applySort(filter)

        scope.filter shouldContainExactly mapOf("status" to "PLAYING")
        scope.sort shouldContainExactly mapOf("start_date" to ApiSortDirection.ASC)
        scope.params.keys.filter { it.startsWith("filter[") } shouldBe emptyList()
    }

    "a field of the game leaves the backend's own order" {
        val scope = LibraryEntry.currentUserEntries().applySort(LibraryFilterState(sortField = LibrarySortField.GAME_NAME))

        scope.sort shouldContainExactly mapOf("updated_at" to ApiSortDirection.DESC)
    }
})
