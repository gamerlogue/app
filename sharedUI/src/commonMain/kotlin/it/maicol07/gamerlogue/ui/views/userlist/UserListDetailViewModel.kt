package it.maicol07.gamerlogue.ui.views.userlist

import androidx.lifecycle.viewModelScope
import at.released.igdbclient.model.Game
import com.github.michaelbull.result.get
import it.maicol07.gamerlogue.auth.AuthTokenProvider
import it.maicol07.gamerlogue.core.StateViewModel
import it.maicol07.gamerlogue.data.ApiErrorCodes
import it.maicol07.gamerlogue.data.IgdbLookup
import it.maicol07.gamerlogue.data.InteractionTarget
import it.maicol07.gamerlogue.data.LikeState
import it.maicol07.gamerlogue.data.ProfileApi
import it.maicol07.gamerlogue.data.UserList
import it.maicol07.gamerlogue.data.UserListItem
import it.maicol07.gamerlogue.extensions.allPages
import it.maicol07.gamerlogue.extensions.detachedCopy
import it.maicol07.gamerlogue.extensions.recreated
import kotlinx.coroutines.launch
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel
import org.koin.core.component.inject

/** A list with its games; its owner can edit, reorder, annotate and delete it. */
@KoinViewModel
@Suppress("TooManyFunctions") // One function per action on the list: splitting would only hide the count.
class UserListDetailViewModel(
    @InjectedParam private val listId: String,
) : StateViewModel<UserListDetailViewModel.UiState>(UiState()) {
    data class UiState(
        val list: UserList? = null,
        /** In list order. */
        val items: List<UserListItem> = emptyList(),
        /** The tier id of each item by item id, as on screen. */
        val itemTiers: Map<String, String?> = emptyMap(),
        val games: Map<Int, Game> = emptyMap(),
        val loading: Boolean = true,
        val isOwner: Boolean = false,
        val like: LikeState = LikeState(liked = false, count = 0),
        val reordering: Boolean = false,
        /** Requests the screen shows an indicator for. */
        val liking: Boolean = false,
        val addingGames: Boolean = false,
        val savingList: Boolean = false,
        val deletingList: Boolean = false,
        val editingItems: Boolean = false,
        /** Items by id whose removal or note is being saved. */
        val savingItems: Set<String> = emptySet(),
    ) {
        /** A change to the whole list is on its way. */
        val busy: Boolean get() = reordering || addingGames || savingList || deletingList || editingItems

        /** The rows of a tier list; null for a plain list. */
        val tierRows: List<TierRow>?
            get() = list?.tierList?.takeIf { it.isNotEmpty() }?.let { tierRows(it, items.mapNotNull { item -> item.id }, itemTiers) }
    }

    private val lookup by inject<IgdbLookup>()
    private val api by inject<ProfileApi>()
    private val authProvider by inject<AuthTokenProvider>()

    fun load() = viewModelScope.launch {
        val list = safeRequest(ApiErrorCodes.HIDDEN_CONTENT) { UserList.includes("user").find(listId).data }.get()
        val items = list?.let { safeRequest { UserListItem.where("list", listId).allPages() }.get() }.orEmpty()
            .sortedBy { it.position }
        val games = safeRequest { lookup.games(items.map { it.gameId }) }.get().orEmpty()
        update {
            copy(
                list = list,
                items = items,
                itemTiers = items.associate { it.id.orEmpty() to it.tier },
                games = games,
                loading = false,
                isOwner = list?.userId != null && list.userId == authProvider.session.value.userId,
                like = LikeState(list?.likedByMe == true, list?.likesCount ?: 0),
            )
        }
    }

    fun edit(form: UserListForm) = viewModelScope.launch {
        val list = state.list ?: return@launch
        val edited = UserList().apply {
            id = list.id
            isPersisted = true
            form.applyTo(this)
        }
        update { copy(savingList = true) }
        val saved = safeRequest { edited.save() }.isOk
        // The response carries the whole list, but not the included owner: keep it from the loaded one.
        val merged = if (saved) list.detachedCopy(::UserList).apply { attributes.putAll(edited.attributes) } else list
        update { copy(savingList = false, list = merged) }
        // The server moves the games of a removed tier back to unranked.
        if (saved && merged.tierList != list.tierList) load()
    }

    fun delete(onDeleted: () -> Unit) = viewModelScope.launch {
        val list = state.list ?: return@launch
        update { copy(deletingList = true) }
        val deleted = safeRequest { list.destroy() }.isOk
        update { copy(deletingList = false) }
        if (deleted) onDeleted()
    }

    fun toggleLike() = viewModelScope.launch {
        update { copy(liking = true) }
        val like = safeRequest { api.toggleLike(InteractionTarget.LIST, listId, state.like) }.get()
        update { copy(liking = false, like = like ?: this.like) }
    }

    /** Moves the item at [index] by [offset] places and saves the order: the accessibility path of a drag. */
    fun move(index: Int, offset: Int) {
        val target = index + offset
        if (target !in state.items.indices || state.reordering) return
        update { copy(items = items.toMutableList().apply { add(target, removeAt(index)) }) }
        saveOrder()
    }

    /** Moves item [fromId] where [toId] is while it is dragged, on screen only: [saveOrder] follows the drop. */
    fun reorder(fromId: String, toId: String) = update {
        val from = items.indexOfFirst { it.id == fromId }
        val to = items.indexOfFirst { it.id == toId }
        if (from < 0 || to < 0) this else copy(items = items.toMutableList().apply { add(to, removeAt(from)) })
    }

    /** Moves the item row [fromKey] where [toKey] is while it is dragged, on screen only: [saveOrder] follows the drop. */
    fun reorderTierRow(fromKey: String, toKey: String) {
        state.tierRows?.let { showTierRows(it.moved(fromKey, toKey)) }
    }

    /** Moves item [itemId] by [offset] rows, a tier header counting as one, and saves: the accessibility path of a drag. */
    fun moveTierRow(itemId: String, offset: Int) {
        val rows = state.tierRows ?: return
        if (state.reordering) return
        showTierRows(rows.movedBy(ItemKeyPrefix + itemId, offset))
        saveOrder()
    }

    private fun showTierRows(rows: List<TierRow>) = update {
        val byId = items.associateBy { it.id }
        val assignment = rows.assignment()
        copy(items = assignment.mapNotNull { (id, _) -> byId[id] }, itemTiers = assignment.toMap())
    }

    /** Saves the order on screen, with the tiers of a tier list; the backend takes the whole order at once. */
    fun saveOrder() = viewModelScope.launch {
        update { copy(reordering = true) }
        val ids = state.items.mapNotNull { it.id }
        val tiers = state.tierRows?.let { ids.map(state.itemTiers::get) }
        val result = safeRequest { api.reorderList(listId, ids, tiers) }
        // A failed reorder leaves the server order untouched: reload it rather than show a wrong one.
        update { copy(reordering = false) }
        if (result.isErr) load()
    }

    /** Appends the games not in the list yet, in the order given: without a position the server puts each last. */
    fun addGames(gameIds: List<Int>) = viewModelScope.launch {
        val listId = this@UserListDetailViewModel.listId.toInt()
        val present = state.items.map { it.gameId }.toSet()
        update { copy(addingGames = true) }
        gameIds.filterNot(present::contains).forEach { gameId ->
            safeRequest {
                UserListItem().apply {
                    this.listId = listId
                    this.gameId = gameId
                }.save()
            }
        }
        load().join()
        update { copy(addingGames = false) }
    }

    /** [onRemoved] runs only once the server deleted the item. */
    fun remove(item: UserListItem, onRemoved: () -> Unit) = viewModelScope.launch {
        val id = item.id ?: return@launch
        update { copy(savingItems = savingItems + id) }
        val removed = safeRequest { item.destroy() }.isOk
        update { copy(savingItems = savingItems - id, items = if (removed) items - item else items) }
        if (removed) onRemoved()
    }

    /**
     * Adds a removed [item] back, with its position and note. Suspending, so it runs in the caller's
     * scope: the snackbar offering it outlives this screen.
     */
    suspend fun restore(item: UserListItem) {
        if (safeRequest { item.recreated(::UserListItem, ServerManagedItemAttributes).save() }.isOk) load()
    }

    /** Removes the items of [gameIds]; [onRemove] gets the ones the server deleted, and the list as it was before. */
    fun removeAll(gameIds: List<Int>, onRemove: (removed: List<UserListItem>, before: ListArrangement) -> Unit) = viewModelScope.launch {
        val before = arrangement()
        val targets = state.items.filter { it.gameId in gameIds }
        update { copy(editingItems = true) }
        val removed = targets.filter { item -> safeRequest { item.destroy() }.isOk }
        update { copy(editingItems = false, items = items - removed.toSet()) }
        if (removed.isNotEmpty()) onRemove(removed, before)
    }

    /** Adds [removed] back where they were in [before], tiers included. Suspending, like [restore]. */
    suspend fun restoreAll(removed: List<UserListItem>, before: ListArrangement) {
        for (item in removed) safeRequest { item.recreated(::UserListItem, ServerManagedItemAttributes).save() }
        load().join()
        arrange(before)
    }

    /** Moves [gameIds] to the end of [tier] (null: unranked), in list order; returns the arrangement to go back to. */
    fun setTier(gameIds: List<Int>, tier: String?): ListArrangement {
        val before = arrangement()
        val (moved, others) = state.items.partition { it.gameId in gameIds }
        arrange(
            ListArrangement(
                gameIds = (others + moved).map { it.gameId },
                tiers = before.tiers + moved.associate { it.gameId to tier },
            )
        )
        return before
    }

    /** Puts the games in [arrangement]'s order and tiers, and saves; the ones it doesn't know keep theirs, at the end. */
    fun arrange(arrangement: ListArrangement) {
        val places = arrangement.gameIds.withIndex().associate { (index, gameId) -> gameId to index }
        update {
            copy(
                items = items.sortedBy { places[it.gameId] ?: Int.MAX_VALUE },
                itemTiers = items.associate { item ->
                    val id = item.id.orEmpty()
                    id to if (item.gameId in places) arrangement.tiers[item.gameId] else itemTiers[id]
                },
            )
        }
        // A tier list is saved in the order of its rows.
        state.tierRows?.let(::showTierRows)
        saveOrder()
    }

    private fun arrangement() = ListArrangement(
        gameIds = state.items.map { it.gameId },
        tiers = state.items.associate { it.gameId to state.itemTiers[it.id] },
    )

    fun editNote(item: UserListItem, note: String) = viewModelScope.launch {
        val edited = UserListItem().apply {
            id = item.id
            isPersisted = true
            this.note = note.trim().ifBlank { null }
        }
        val id = item.id ?: return@launch
        update { copy(savingItems = savingItems + id) }
        val saved = safeRequest { edited.save() }.isOk
        update {
            copy(
                savingItems = savingItems - id,
                items = if (saved) items.map { if (it.id == id) edited else it } else items,
            )
        }
    }
}

/** The order and tiers of a list's games, by game id: an item removed and added back has a new id of its own. */
data class ListArrangement(val gameIds: List<Int>, val tiers: Map<Int, String?>)

/** Attributes the server fills in on a list item, left out when it is created again. */
private val ServerManagedItemAttributes = setOf("created_at", "updated_at", "tier")
