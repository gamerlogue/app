package it.maicol07.gamerlogue.ui.views.list

import androidx.lifecycle.viewModelScope
import at.released.igdbclient.IgdbClient
import at.released.igdbclient.IgdbEndpoint
import at.released.igdbclient.apicalypse.SortOrder
import at.released.igdbclient.dsl.field.field
import at.released.igdbclient.getCollections
import at.released.igdbclient.getCompanies
import at.released.igdbclient.getEvents
import at.released.igdbclient.getGameEngines
import at.released.igdbclient.getGameTimeToBeat
import at.released.igdbclient.getGames
import at.released.igdbclient.getPlatforms
import at.released.igdbclient.model.Collection
import at.released.igdbclient.model.Company
import at.released.igdbclient.model.Event
import at.released.igdbclient.model.Game
import at.released.igdbclient.model.GameEngine
import at.released.igdbclient.model.GameTimeToBeat
import at.released.igdbclient.model.Platform
import at.released.igdbclient.model.PopularityPrimitive
import at.released.igdbclient.multiquery
import com.github.michaelbull.result.get
import com.github.michaelbull.result.unwrap
import it.maicol07.gamerlogue.auth.AuthTokenProvider
import it.maicol07.gamerlogue.core.LibraryChange
import it.maicol07.gamerlogue.core.LibraryChanges
import it.maicol07.gamerlogue.core.StateViewModel
import it.maicol07.gamerlogue.data.GameLibraryStatus
import it.maicol07.gamerlogue.data.LibraryEntry
import it.maicol07.gamerlogue.extensions.ApicalypseQueryBuilderWhereBuilder
import it.maicol07.gamerlogue.extensions.allPages
import it.maicol07.gamerlogue.extensions.currentUserEntries
import it.maicol07.gamerlogue.extensions.currentUserEntriesForGames
import it.maicol07.gamerlogue.extensions.igdb.sortedByIds
import it.maicol07.gamerlogue.extensions.multiqueryResults
import it.maicol07.gamerlogue.extensions.sort
import it.maicol07.gamerlogue.extensions.userEntries
import it.maicol07.gamerlogue.extensions.where
import it.maicol07.gamerlogue.services.BulkReport
import it.maicol07.gamerlogue.services.EventGamesStream
import it.maicol07.gamerlogue.ui.views.discover.DiscoverSection
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel
import org.koin.core.component.inject
import kotlin.time.Duration.Companion.milliseconds

/**
 * Backs the search bar's expanded pane: a paginated, filterable game grid.
 *
 * With no filter and a [section] set it replays that Discover carousel's query so "see all"
 * paginates exactly what the carousel previewed; as soon as any filter or query is applied, it
 * switches to a plain filtered games query. With an [eventId] the list is scoped to that IGDB
 * event's games, with a [libraryStatus] to the library entries in that status of [libraryUserId]
 * (the signed-in user when null).
 */
@KoinViewModel
@Suppress("TooManyFunctions")
class GameListViewModel(
    @InjectedParam private val section: DiscoverSection?,
    @InjectedParam private val eventId: Int?,
    @InjectedParam preset: GameListPreset?,
    @InjectedParam private val libraryStatus: GameLibraryStatus?,
    @InjectedParam private val libraryUserId: String?,
) : StateViewModel<GameListViewModel.UiState>(UiState.from(preset)) {
    /** Immutable state of the search results pane. */
    data class UiState(
        /** The scoped event with its full details, once loaded, backs the list header. */
        val event: Event? = null,
        /** The developer or publisher preset's company, once loaded, backs the list header. */
        val company: Company? = null,
        /** The engine preset's engine, once loaded, backs the list header. */
        val engine: GameEngine? = null,
        /** The collection preset's collection, once loaded, backs the list header. */
        val collection: Collection? = null,
        /** The platform preset's platform, once loaded, backs the list header. */
        val platform: Platform? = null,
        /**
         * The listed user's entry by game id, for the card badges: in library scope that status' entries,
         * elsewhere the signed-in user's entries among the listed games.
         */
        val libraryEntries: Map<Long, LibraryEntry> = emptyMap(),
        val games: List<Game> = emptyList(),
        val loading: Boolean = false,
        val endReached: Boolean = false,
        /** Fixed grid columns, or `null` to fit as many as the width allows. */
        val columnCount: Int? = null,
        val filterState: GameListFilterState = GameListFilterState(),
        val showFilterSheet: Boolean = false,
    ) {
        companion object {
            /** Initial state, pre-filtered on [preset] when the list was opened from a game's metadata. */
            fun from(preset: GameListPreset?): UiState =
                if (preset == null) UiState() else UiState(filterState = preset.initialFilter())
        }
    }

    private companion object {
        const val PAGE_SIZE = 50
        const val IGDB_MAX_LIMIT = 500
        const val PREFETCH_THRESHOLD = 6
        const val DEBOUNCE_MILLIS = 300L
        const val SECONDS_PER_HOUR = 3600
    }

    val filterOptions = FilterOptions(viewModelScope, preset?.knownOptions.orEmpty())

    private val igdb: IgdbClient by inject()
    private val eventGamesStream: EventGamesStream by inject()
    private val auth: AuthTokenProvider by inject()
    private val libraryChanges: LibraryChanges by inject()
    private var offset = 0
    private var loadJob: Job? = null
    private var searchJob: Job? = null

    /** The event's game ids, fetched once per event scope; see [eventGameIdPage]. */
    private var eventGameIds: List<Int>? = null

    /** The library status' game ids, fetched once per library scope; see [libraryGameIdPage]. */
    private var libraryGameIds: List<Int>? = null

    /** The library status' entries with the order they are in; see [fetchLibraryEntries]. */
    private var sortedEntries: Pair<Pair<LibrarySortField, SortDirection>, List<LibraryEntry>>? = null

    init {
        load(reset = true)
        preset?.let { viewModelScope.launch { fetchPresetDetails(it) } }
        eventId?.let { id ->
            viewModelScope.launch { eventGamesStream.gameIds(id).collect { onEventGamesChanged(id, it) } }
        }
        viewModelScope.launch {
            // The selection bar reports its own edits, see [onLibraryEdit].
            libraryChanges.changes.filter { it !is LibraryChange.BulkEdited }.collect { onLibraryChanged()?.join() }
        }
    }

    /**
     * Merges the event's new game list into the loaded one, in place, so the grid keeps its scroll:
     * the ids already paged in stay as many, games no longer in the event go, and only the ones new to
     * that range are fetched; the rest pages in as usual. A null [pushed] list (the stream reconnected)
     * is re-read from the event.
     *
     * It runs after any load in flight, which would otherwise page from the old list, and holds
     * `loading` meanwhile, so scrolling cannot start another; a filter change still cancels it.
     */
    private fun onEventGamesChanged(eventId: Int, pushed: List<Int>?) {
        val previous = loadJob
        update { copy(loading = true) }
        loadJob = viewModelScope.launch {
            previous?.join()
            val oldIds = eventGameIds.orEmpty()
            val ids = pushed ?: fetchEvent(eventId)
            if (ids == null) {
                update { copy(loading = false) }
                return@launch
            }
            eventGameIds = ids
            mergeGames(oldIds, ids)
        }
    }

    /** Turns the loaded games of [oldIds] into those of [ids], fetching only the ones new to the range paged in. */
    private suspend fun mergeGames(oldIds: List<Int>, ids: List<Int>) {
        // A partial last page leaves `offset` at its start: once the end is reached, all of it is loaded.
        offset = if (state.endReached) ids.size else offset
        val loadedIds = ids.take(offset)
        val newIds = loadedIds - oldIds.toSet()
        val fetched = if (newIds.isEmpty()) emptyList() else fetchGames(state.filterState, newIds, 0).orEmpty()
        val gamesById = (state.games + fetched).associateBy { it.id.toInt() }
        update { copy(games = loadedIds.mapNotNull(gamesById::get), loading = false, endReached = ids.size <= offset) }
    }

    /**
     * Shows the library as it is after an entry changed, here or on another screen: the games that left the section
     * leave the grid, which keeps its scroll. Null when the list shows someone else's entries.
     */
    private fun onLibraryChanged(): Job? {
        if (libraryStatus != null && !isOwnLibrary) return null
        if (libraryStatus == null) {
            return viewModelScope.launch { state.games.map(Game::id).chunked(PAGE_SIZE).forEach { fetchOwnEntries(it) } }
        }
        val previous = loadJob
        update { copy(loading = true) }
        return viewModelScope.launch {
            previous?.join()
            val oldIds = libraryGameIds.orEmpty()
            sortedEntries = null
            val ids = fetchLibraryGameIds(libraryStatus, state.filterState)
            if (ids == null) {
                update { copy(loading = false) }
                return@launch
            }
            libraryGameIds = ids
            mergeGames(oldIds, ids)
        }.also { loadJob = it }
    }

    /**
     * Loads what the list header shows about the preset; only companies, engines, collections and
     * platforms have a header.
     */
    private suspend fun fetchPresetDetails(preset: GameListPreset) {
        val id = preset.id.toString()
        when (preset.type) {
            GameListPresetType.DEVELOPER, GameListPresetType.PUBLISHER -> safeRequest {
                igdb.getCompanies {
                    fields(
                        Company.field.name,
                        Company.field.description,
                        Company.field.start_date,
                        Company.field.country,
                        Company.field.logo.image_id,
                        Company.field.parent.name,
                        Company.field.websites.url,
                    )
                    where { Company.field.id equalTo id }
                }
            }.get()?.companies?.firstOrNull()?.let { update { copy(company = it) } }

            GameListPresetType.ENGINE -> safeRequest {
                igdb.getGameEngines {
                    fields(
                        GameEngine.field.name,
                        GameEngine.field.description,
                        GameEngine.field.logo.image_id,
                        GameEngine.field.companies.name,
                    )
                    where { GameEngine.field.id equalTo id }
                }
            }.get()?.gameengines?.firstOrNull()?.let { update { copy(engine = it) } }

            GameListPresetType.COLLECTION -> safeRequest {
                igdb.getCollections {
                    fields(Collection.field.name, Collection.field.type.name)
                    where { Collection.field.id equalTo id }
                }
            }.get()?.collections?.firstOrNull()?.let { update { copy(collection = it) } }

            GameListPresetType.PLATFORM -> safeRequest {
                igdb.getPlatforms {
                    fields(
                        Platform.field.name,
                        Platform.field.abbreviation,
                        Platform.field.generation,
                        Platform.field.summary,
                        Platform.field.platform_logo.image_id,
                        Platform.field.platform_family.name,
                        Platform.field.websites.url,
                    )
                    where { Platform.field.id equalTo id }
                }
            }.get()?.platforms?.firstOrNull()?.let { update { copy(platform = it) } }

            else -> {}
        }
    }

    fun setColumnCount(count: Int?) {
        update { copy(columnCount = count?.coerceIn(MinColumns, MaxColumns)) }
    }

    fun toggleFilterSheet(show: Boolean) {
        update { copy(showFilterSheet = show) }
        if (show) filterOptions.loadDefaults()
    }

    /**
     * Applies the query typed in the search bar after [DEBOUNCE_MILLIS], so a burst of keystrokes
     * costs one IGDB request instead of one per character. Use [submitSearchQuery] to skip the wait.
     */
    fun setSearchQuery(query: String) {
        searchJob?.cancel()
        if (state.filterState.searchQuery == query) return
        searchJob = viewModelScope.launch {
            delay(DEBOUNCE_MILLIS.milliseconds)
            updateFilter(state.filterState.copy(searchQuery = query))
        }
    }

    /** Applies the query right away, for the deliberate gestures: the IME search action and clear. */
    fun submitSearchQuery(query: String) {
        searchJob?.cancel()
        if (state.filterState.searchQuery == query) return
        updateFilter(state.filterState.copy(searchQuery = query))
    }

    fun updateFilter(newFilterState: GameListFilterState) {
        val sameList = newFilterState.sameListAs(state.filterState)
        update { copy(filterState = newFilterState) }
        if (!sameList) load(reset = true)
    }

    /** Clears every filter but the query and the sort, which have their own affordances. */
    fun resetFilter() {
        update { copy(filterState = filterState.cleared()) }
        filterOptions.clearSearches()
        load(reset = true)
    }

    fun onLoadMore(lastVisibleIndex: Int) {
        if (state.loading || state.endReached) return
        if (lastVisibleIndex >= state.games.lastIndex - PREFETCH_THRESHOLD) {
            load(reset = false)
        }
    }

    /** The list is a section of the signed-in user's library, whose entries can be edited from it. */
    val isOwnLibrary: Boolean
        get() = libraryStatus != null && (libraryUserId == null || libraryUserId == auth.session.value.userId)

    /**
     * The games "select all" takes: the whole filtered library section, also past the loaded pages, unless a search,
     * which only IGDB applies, leaves some of it out. Elsewhere the loaded games.
     */
    fun selectableIds(): List<Int> =
        libraryGameIds?.takeIf { state.filterState.searchQuery.isBlank() } ?: state.games.map { it.id.toInt() }

    /** Shows the entries [report] changed; the games that left the library section leave the grid, which keeps its scroll. */
    fun onLibraryEdit(report: BulkReport) = viewModelScope.launch {
        // Another user's library shows their entries, not the ones edited.
        if (libraryStatus != null && !isOwnLibrary) return@launch
        sortedEntries = null
        // Any page in flight would be appended at the offset of before the removal.
        loadJob?.join()
        val entries = report.done.associate { it.gameId.toLong() to it.after }
        val saved = entries.mapNotNull { (id, entry) -> entry?.let { id to it } }
        update { copy(libraryEntries = libraryEntries - entries.keys + saved) }
        if (libraryStatus == null) return@launch
        val gone = entries.filterValues { it?.status != libraryStatus }.keys
        val ids = libraryGameIds.orEmpty()
        if (!state.endReached) offset -= ids.take(offset).count { it.toLong() in gone }
        libraryGameIds = ids.filterNot { it.toLong() in gone }
        update { copy(games = games.filterNot { it.id in gone }) }
        if (state.games.isEmpty() && !state.endReached) load(reset = false)
    }

    /** Shows the entries as they are again after [report] was undone. */
    fun onLibraryEditUndo(report: BulkReport) {
        if (libraryStatus != null) {
            sortedEntries = null
            if (isOwnLibrary) load(reset = true)
            return
        }
        val ids = report.done.map { it.gameId.toLong() }
        update { copy(libraryEntries = libraryEntries - ids.toSet()) }
        viewModelScope.launch { ids.chunked(PAGE_SIZE).forEach { fetchOwnEntries(it) } }
    }

    /**
     * Loads a page, replacing any load still in flight.
     *
     * Filters can change faster than IGDB answers, and a stale response would append games for the
     * previous filter and clobber [offset] and `endReached`, so the pending load is cancelled first.
     */
    private fun load(reset: Boolean) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch { loadPage(reset) }
    }

    private suspend fun loadPage(reset: Boolean) {
        if (reset) {
            offset = 0
            libraryGameIds = null
            update { copy(games = emptyList(), endReached = false) }
        }
        if (state.endReached) return

        update { copy(loading = true) }
        // A page the other filters empty entirely changes nothing on screen, so the grid would
        // never ask for the next one: keep going until something shows up or the source ends.
        var page: Page
        do {
            page = fetchPage(offset)
            if (page.sourceFull) offset += PAGE_SIZE
        } while (page.games.isEmpty() && page.sourceFull)
        update {
            copy(
                games = games + page.games,
                loading = false,
                endReached = !page.sourceFull,
            )
        }
    }

    /**
     * One page of results.
     *
     * [sourceFull] tracks whether the query that *drives pagination* returned a full page, which is
     * not the same as [games] being full: when an id-source endpoint (popularity or time to beat)
     * feeds the games query, the other filters shrink the page afterward. Deriving "end reached"
     * from [games] would stop pagination on the first partially filtered page.
     */
    private data class Page(val games: List<Game>, val sourceFull: Boolean)

    @Suppress("ReturnCount")
    private suspend fun fetchPage(offset: Int): Page {
        val filter = state.filterState
        val gameIds = fetchSourceGameIds(filter, offset)
        val sourceFull = gameIds?.let { it.size >= PAGE_SIZE }
        if (gameIds != null && gameIds.isEmpty()) return Page(emptyList(), sourceFull = false)
        // A failed request ends the list like an exhausted source, so the caller never retries it.
        val games = fetchGames(filter, gameIds, offset) ?: return Page(emptyList(), sourceFull = false)
        return Page(games, sourceFull = sourceFull ?: (games.size >= PAGE_SIZE))
    }

    /**
     * The games matching [filter]: among [gameIds] and in their order when given, otherwise the page
     * at [offset] of the section's or the filter's own query. Null when the request fails.
     */
    private suspend fun fetchGames(filter: GameListFilterState, gameIds: List<Int>?, offset: Int): List<Game>? {
        val isCustomFilterActive = filter.isActive
        val result = safeRequest {
            igdb.getGames {
                fields(
                    Game.field.name,
                    Game.field.cover.image_id,
                    Game.field.first_release_date,
                    Game.field.rating,
                    Game.field.aggregated_rating
                )

                if (filter.searchQuery.isNotBlank()) {
                    search(filter.searchQuery)
                }

                where {
                    if (gameIds != null) {
                        Game.field.id inAny gameIds.map(Int::toString)
                    }
                    // The library's ids already match the filters. It keeps editions, so an entry saved
                    // against an edition before entries moved to base games stays visible.
                    if (libraryStatus == null) applyFilters(filter, baseGamesOnly = true)
                }

                // With an id source the page is already chosen upstream: sorting and offsetting
                // here would reshuffle and skip within that page.
                if (gameIds == null) {
                    // The section's query only runs with no custom filter, when the clause above holds
                    // just the base-game exclusions: the library's `where` replaces instead of appending,
                    // so a section with its own `where` repeats them.
                    if (isCustomFilterActive) applySort(filter) else section?.baseQuery?.invoke(this)
                    offset(offset)
                }
                limit(gameIds?.size ?: PAGE_SIZE)
            }
        }
        val games = result.get()?.games ?: return null
        if (libraryStatus == null && games.isNotEmpty() && auth.session.value.isAuthenticated) {
            viewModelScope.launch { fetchOwnEntries(games.map(Game::id)) }
        }
        return gameIds?.let(games::sortedByIds) ?: games
    }

    /** One page of the ids that drive pagination, or null when the games query paginates itself. */
    private suspend fun fetchSourceGameIds(filter: GameListFilterState, offset: Int): List<Int>? {
        // Time to beat lives on its own endpoint keyed by game_id, so when it is filtered, it takes
        // over pagination from the section's popularity query — the two cannot both drive it.
        val popscoreSection = section?.takeIf { !filter.isActive && it.popscoreQuery != null }
        // In event or library scope the scope's own game ids drive pagination and win over the
        // other id sources, so the time-to-beat filter is inert there.
        return when {
            eventId != null -> eventGameIdPage(eventId, offset)
            libraryStatus != null -> libraryGameIdPage(libraryStatus, offset)
            filter.hasTimeToBeatFilter -> fetchTimeToBeatGameIds(filter, offset)
            popscoreSection != null -> fetchPopScoreGameIds(popscoreSection, offset)
            else -> null
        }
    }

    /**
     * One page of the event's game ids.
     *
     * IGDB returns the whole `games` array on the event (verified up to ~500 entries), so the ids
     * are fetched once — together with the details the header shows — and paged client-side.
     * ponytail: no cap handling — if an event ever exceeds what IGDB expands, the tail is missing.
     */
    private suspend fun eventGameIdPage(eventId: Int, offset: Int): List<Int> {
        val ids = eventGameIds ?: fetchEvent(eventId).orEmpty().also { eventGameIds = it }
        return ids.drop(offset).take(PAGE_SIZE)
    }

    /** Loads the event, publishes it for the header and returns its game ids; null when the request fails. */
    private suspend fun fetchEvent(eventId: Int): List<Int>? {
        val result = safeRequest {
            igdb.getEvents {
                fields(
                    Event.field.name,
                    Event.field.description,
                    Event.field.start_time,
                    Event.field.end_time,
                    Event.field.time_zone,
                    Event.field.live_stream_url,
                    Event.field.event_logo.image_id,
                    Event.field.event_networks.url,
                    Event.field.event_networks.network_type.name,
                    Event.field.games.id,
                )
                where { Event.field.id equalTo eventId.toString() }
            }
        }
        val event = result.get()?.events?.firstOrNull() ?: return null
        update { copy(event = event) }
        return event.games.map { it.id.toInt() }
    }

    /**
     * One page of the library status' game ids, in the order of the library sort.
     *
     * The backend pages differently from IGDB, so — as for events — every entry is fetched once,
     * filtered and paged client-side.
     */
    private suspend fun libraryGameIdPage(status: GameLibraryStatus, offset: Int): List<Int> {
        val ids = libraryGameIds ?: fetchLibraryGameIds(status, state.filterState).orEmpty().also { libraryGameIds = it }
        return ids.drop(offset).take(PAGE_SIZE)
    }

    /** The game ids of the user's entries in [status] that match [filter], in its order; null when a request fails. */
    private suspend fun fetchLibraryGameIds(status: GameLibraryStatus, filter: GameListFilterState): List<Int>? {
        val entries = fetchLibraryEntries(status, filter.library) ?: return null
        val matching = filter.toQuery().matchingGameIds(entries, ::gamesMatching, ::beatenWithin) ?: return null
        return entries.map { it.gameId }.filter { it in matching }
    }

    /** The ones of [ids] whose games match the `where` [clause]; null when a request fails. */
    private suspend fun gamesMatching(ids: List<Int>, clause: String): Set<Int>? = ids.chunked(IGDB_MAX_LIMIT).flatMap { chunk ->
        safeRequest {
            igdb.getGames {
                fields(Game.field.id)
                where {
                    Game.field.id inAny chunk.map(Int::toString)
                    raw(clause)
                }
                limit(chunk.size)
            }
        }.get()?.games?.map { it.id.toInt() } ?: return null
    }.toSet()

    /** The ones of [ids] whose games take [time] to beat; null when a request fails. */
    private suspend fun beatenWithin(ids: List<Int>, time: TimeToBeat): Set<Int>? = ids.chunked(IGDB_MAX_LIMIT).flatMap { chunk ->
        safeRequest {
            igdb.getGameTimeToBeat {
                fields(GameTimeToBeat.field.game_id)
                where {
                    GameTimeToBeat.field.game_id inAny chunk.map(Int::toString)
                    within(time)
                }
                limit(chunk.size)
            }
        }.get()?.gametimetobeats?.map { it.game_id } ?: return null
    }.toSet()

    private fun ApicalypseQueryBuilderWhereBuilder.within(time: TimeToBeat) {
        time.minHours?.let { GameTimeToBeat.field.normally greaterThanOrEqual (it * SECONDS_PER_HOUR).toLong() }
        time.maxHours?.let { GameTimeToBeat.field.normally lessThanOrEqual (it * SECONDS_PER_HOUR).toLong() }
    }

    /**
     * The user's entries in [status] in the order of [filter], published for the card badges; null when a request fails.
     * Kept for the next filter, which the app applies by itself, until the library or the order changes.
     */
    private suspend fun fetchLibraryEntries(status: GameLibraryStatus, filter: LibraryFilterState): List<LibraryEntry>? {
        val order = filter.sortField to filter.sortDirection
        val entries = sortedEntries?.takeIf { it.first == order }?.second ?: fetchSortedEntries(status, filter) ?: return null
        sortedEntries = order to entries
        update { copy(libraryEntries = entries.associateBy { it.gameId.toLong() }) }
        return entries
    }

    private suspend fun fetchSortedEntries(status: GameLibraryStatus, filter: LibraryFilterState): List<LibraryEntry>? {
        val scope = libraryUserId?.let { LibraryEntry.userEntries(it, status) }
            ?: LibraryEntry.currentUserEntries(status)
        val entries = safeRequest { scope.applySort(filter).allPages() }.get() ?: return null
        val field = filter.sortField.gameField ?: return entries
        return sortByGames(entries, field, filter.sortDirection)
    }

    /** [entries] by the [field] of their games, which the backend doesn't know; null when a request fails. */
    private suspend fun sortByGames(entries: List<LibraryEntry>, field: SortField, direction: SortDirection): List<LibraryEntry>? {
        val ids = entries.map { it.gameId }
        val games = ids.chunked(IGDB_MAX_LIMIT).flatMap { chunk ->
            safeRequest {
                igdb.getGames {
                    fields(Game.field.name, Game.field.first_release_date, Game.field.rating, Game.field.aggregated_rating)
                    where { Game.field.id inAny chunk.map(Int::toString) }
                    limit(chunk.size)
                }
            }.get()?.games ?: return null
        }
        val positions = ids.sortedByGames(games, field, direction).withIndex().associate { (index, id) -> id to index }
        return entries.sortedBy { positions[it.gameId] }
    }

    /** Shows the signed-in user's entries for [gameIds] on the card badges of a list outside the library. */
    private suspend fun fetchOwnEntries(gameIds: List<Long>) {
        val entries = safeRequest { LibraryEntry.currentUserEntriesForGames(gameIds).allPages() }.get() ?: return
        update { copy(libraryEntries = libraryEntries - gameIds.toSet() + entries.associateBy { it.gameId.toLong() }) }
    }

    private suspend fun fetchTimeToBeatGameIds(filter: GameListFilterState, offset: Int): List<Int> {
        val result = safeRequest {
            igdb.getGameTimeToBeat {
                fields(GameTimeToBeat.field.game_id)
                where {
                    filter.toQuery().groups.single().filterIsInstance<TimeToBeat>().forEach { within(it) }
                }
                // `count` is how many players submitted a time, so the best-attested entries come first.
                sort(GameTimeToBeat.field.count, SortOrder.DESC)
                limit(PAGE_SIZE)
                offset(offset)
            }
        }
        return if (result.isOk) result.unwrap().gametimetobeats.map { it.game_id } else emptyList()
    }

    private suspend fun fetchPopScoreGameIds(section: DiscoverSection, offset: Int): List<Int> {
        val result = safeRequest {
            igdb.multiquery {
                query(IgdbEndpoint.POPULARITY_PRIMITIVE, section.name) {
                    fields(PopularityPrimitive.field.game_id)
                    section.popscoreQuery?.invoke(this)
                    limit(PAGE_SIZE)
                    offset(offset)
                }
            }
        }
        if (result.isErr) return emptyList()
        return result.unwrap().multiqueryResults<PopularityPrimitive>(section.name).map { it.game_id }
    }
}
