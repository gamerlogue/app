package it.maicol07.gamerlogue.services.backup

import it.maicol07.gamerlogue.data.LibraryEntry
import it.maicol07.gamerlogue.data.LibraryEntrySchema.CompletionStatus
import it.maicol07.gamerlogue.data.ListTier
import it.maicol07.gamerlogue.data.ProfileApi
import it.maicol07.gamerlogue.data.UserList
import it.maicol07.gamerlogue.data.UserListItem
import it.maicol07.gamerlogue.extensions.allPages
import it.maicol07.gamerlogue.extensions.currentUserEntries
import it.maicol07.gamerlogue.ui.views.library.GameLibraryStatus
import kotlinx.serialization.Serializable
import org.koin.core.annotation.Single
import kotlin.math.roundToInt
import kotlin.uuid.Uuid

/** A library entry as the backup keeps it: what the user put there, never the server's own counters. */
@Serializable
data class BackupLibraryEntry(
    val gameId: Int,
    val status: GameLibraryStatus,
    val completionStatus: CompletionStatus? = null,
    val owned: Boolean = false,
    val editionsIds: List<Int> = emptyList(),
    val platformsIds: List<Int> = emptyList(),
    val startDate: String? = null,
    val endDate: String? = null,
    val playedTime: Int? = null,
    val rating: Int? = null,
    /** A detailed review's sections by key; the overall [rating] is their mean, as the editor writes it. */
    val reviewSections: Map<String, BackupReviewSection> = emptyMap(),
    val review: String? = null,
    val reviewSpoiler: Boolean = false,
)

@Serializable
data class BackupReviewSection(val rating: Double?, val review: String, val weight: Int? = null)

@Serializable
data class BackupList(
    val name: String,
    val description: String? = null,
    val visibility: String,
    val isRanked: Boolean = false,
    val tiers: List<BackupTier> = emptyList(),
    val items: List<BackupListItem> = emptyList(),
)

@Serializable
data class BackupTier(val id: String, val label: String, val color: String)

@Serializable
data class BackupListItem(val gameId: Int, val tier: String? = null, val note: String? = null)

/** The backend answered, but not with what the backup needs. */
class ServerBackupException(message: String, cause: Throwable? = null) : IllegalStateException(message, cause)

/**
 * Reads and rewrites what the backup holds of the Gamerlogue account: the library and the lists. The backend has no
 * import endpoint, so the restore replays the ordinary API calls — one upsert per entry, one list and one item at a
 * time — rather than handing it a file.
 *
 * Only what the user entered travels: likes, comments, activities and counters belong to the account's history and
 * are left to the server. [ProfileApi.exportAccount] stays the way to archive everything, this is what can come back.
 */
@Single
class ServerBackup(private val profileApi: ProfileApi) {
    suspend fun libraryEntries(): List<BackupLibraryEntry> =
        LibraryEntry.currentUserEntries().allPages().map { it.toBackup() }

    suspend fun lists(): List<BackupList> = UserList.scope().allPages().map { list ->
        val id = list.id ?: throw ServerBackupException("A list came back without an id")
        BackupList(
            name = list.name,
            description = list.description,
            visibility = list.visibility,
            isRanked = list.isRanked,
            tiers = list.tierList.map { BackupTier(it.id, it.label, it.color) },
            // Already in the list's own order: the endpoint sorts by position.
            items = UserListItem.where("list", id).allPages().map {
                BackupListItem(it.gameId, it.tier, it.note)
            },
        )
    }

    /**
     * Writes [entries] into the library: a game already there is updated, the others are created. One batch id for
     * the lot, so the server folds the restore into a single `library_imported` activity.
     */
    suspend fun restoreLibrary(entries: List<BackupLibraryEntry>) {
        val existing = LibraryEntry.currentUserEntries().allPages().associateBy { it.gameId }
        val batch = Uuid.random().toString()
        entries.forEach { backed ->
            val entry = existing[backed.gameId] ?: LibraryEntry().apply { gameId = backed.gameId }
            backed.applyTo(entry)
            profileApi.saveImported(entry, batch)
        }
    }

    /**
     * Recreates [lists] as new lists, each with its games; one whose name is taken gets a numbered suffix, so a
     * restore never writes into a list the user already has.
     */
    suspend fun restoreLists(lists: List<BackupList>) {
        val taken = UserList.scope().allPages().map { it.name }.toMutableSet()
        lists.forEach { backed ->
            val list = UserList().apply {
                name = freeName(backed.name, taken)
                description = backed.description
                visibility = backed.visibility
                isRanked = backed.isRanked
                tiers = backed.tiers.map { ListTier(it.id, it.label, it.color).toAttribute() }.ifEmpty { null }
            }
            list.save()
            val listId = list.id ?: throw ServerBackupException("The restored list came back without an id")
            // Saved one at a time and in order: without a position the server appends, which rebuilds the order.
            val items = backed.items.map { item ->
                UserListItem().apply {
                    this.listId = listId.toInt()
                    gameId = item.gameId
                    note = item.note
                }.also { it.save() } to item.tier
            }
            if (backed.isRanked) {
                profileApi.reorderList(listId, items.map { checkNotNull(it.first.id) }, items.map { it.second })
            }
        }
    }
}

/** [name], or the first `name (n)` nobody holds; [taken] grows with the answer. */
internal fun freeName(name: String, taken: MutableSet<String>): String {
    var candidate = name
    var suffix = 1
    while (!taken.add(candidate)) {
        suffix++
        candidate = "$name ($suffix)"
    }
    return candidate
}

/** What the backup keeps of this entry. */
internal fun LibraryEntry.toBackup(): BackupLibraryEntry = BackupLibraryEntry(
    gameId = gameId,
    status = status,
    completionStatus = completionStatus,
    owned = orDefault(false) { owned },
    editionsIds = orDefault(emptyList()) { editionsIds },
    platformsIds = orDefault(emptyList()) { platformsIds },
    startDate = startDate,
    endDate = endDate,
    playedTime = playedTime,
    rating = rating?.toInt(),
    reviewSections = reviewSections.associate { it.key to BackupReviewSection(it.rating, it.review, it.weight) },
    review = review,
    reviewSpoiler = orDefault(false) { reviewSpoiler },
)

/**
 * Writes this backup entry over [entry], the sections in the shape [LibraryEntry.reviewSections] reads and the
 * review editor writes. The game is not touched: the caller matched the entry by it.
 */
internal fun BackupLibraryEntry.applyTo(entry: LibraryEntry) {
    entry.status = status
    entry.completionStatus = completionStatus
    entry.owned = owned
    entry.editionsIds = editionsIds
    entry.platformsIds = platformsIds
    entry.startDate = startDate
    entry.endDate = endDate
    entry.playedTime = playedTime
    entry.rating = rating
    entry.ratingDetails = reviewSections
        .mapValues { (_, section) ->
            buildMap {
                put("rating", section.rating?.roundToInt())
                put("review", section.review)
                section.weight?.let { put("weight", it) }
            }
        }
        .ifEmpty { null }
    entry.review = review
    entry.reviewSpoiler = reviewSpoiler
}

/**
 * [read]'s attribute, or [fallback] when the resource doesn't carry it: a non-null attribute without a getter
 * default throws rather than answering empty, and the server leaves some of them out. `status` is read strictly on
 * purpose — an entry with none couldn't be restored anyway, so the export should fail loudly instead of guessing.
 */
private fun <T> LibraryEntry.orDefault(fallback: T, read: LibraryEntry.() -> T): T =
    runCatching { read() }.getOrDefault(fallback)
