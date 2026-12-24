package it.maicol07.gamerlogue.services

import it.maicol07.gamerlogue.data.LibraryEntry
import it.maicol07.gamerlogue.data.LibraryEntrySchema.CompletionStatus
import it.maicol07.gamerlogue.ui.views.library.GameLibraryStatus
import it.maicol07.spraypaintkt.JsonApiSingleResponse
import it.maicol07.spraypaintkt.extensions.toJsonElement
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext

/** The library entry attributes a sync writes and undoing it restores. The service's own dates aren't the user's. */
private val ListFields = setOf("editions_ids", "platforms_ids", "owned_on", "owned_platforms_ids")
private val FlagFields = setOf("owned", "review_spoiler")

/** What the user would lose with an entry: one changed since the sync created it isn't deleted. */
private val UserFields = setOf("status", "completion_status", "rating", "rating_details", "review")
private val SyncedFields =
    ListFields + FlagFields + UserFields + setOf("start_date", "end_date", "played_time")

/** The [SyncedFields] of this entry as JSON, without the empty ones (null, or `[]` and `{}`, which mean the same). */
internal fun LibraryEntry.syncedFields(): Map<String, JsonElement> = attributes
    .filterKeys { it in SyncedFields }
    .mapValues { (_, value) -> value.toJsonElement() }
    .filterValues { it != JsonNull && it != JsonArray(emptyList()) && it != JsonObject(emptyMap()) }

/**
 * How a sync changed the library entry of [gameId]: the changed fields as they were [before] (null: the sync created
 * the entry) and [after] it, [JsonNull] for an empty one.
 */
@Serializable
data class EntryUndo(val gameId: Int, val before: Map<String, JsonElement>?, val after: Map<String, JsonElement>) {
    /** This change followed by [next], of the same entry in the same run. */
    internal fun then(next: EntryUndo) = EntryUndo(
        gameId,
        before = before?.let { next.before.orEmpty() + it },
        after = after + next.after,
    )

    /** Whether [entry], created by the sync, still holds what the sync gave it. */
    internal fun isUntouched(entry: LibraryEntry): Boolean {
        val now = entry.syncedFields()
        return UserFields.all { (now[it] ?: JsonNull) == (after[it] ?: JsonNull) }
    }

    /** Puts back on [entry] the fields still as the sync left them; false when none is. */
    internal fun restore(entry: LibraryEntry): Boolean {
        val now = entry.syncedFields()
        val back = before.orEmpty().filterKeys { (now[it] ?: JsonNull) == (after[it] ?: JsonNull) }
            .mapValues { (field, value) ->
                when {
                    value != JsonNull -> value
                    field in ListFields -> JsonArray(emptyList())
                    field in FlagFields -> JsonPrimitive(false)
                    else -> value
                }
            }
        // Read like a server response, so each value takes the form the attribute getters expect.
        val document = buildJsonObject {
            putJsonObject("data") {
                put("type", "LibraryEntry")
                put("id", entry.id)
                put("attributes", JsonObject(back))
            }
        }
        val values = LibraryEntry()
            .apply { fromJsonApiResponse(JsonApiSingleResponse.fromJsonApiString(document.toString())) }
            .attributes
        back.keys.forEach { entry.attributes[it] = values[it] }
        return back.isNotEmpty()
    }

    internal companion object {
        /** The change from [before] (null: no entry) to [after]; null when no field the undo restores changed. */
        fun of(before: LibraryEntry?, after: LibraryEntry): EntryUndo? {
            val new = after.syncedFields()
            val old = before?.syncedFields() ?: return EntryUndo(after.gameId, null, new)
            val changed = (old.keys + new.keys).filter { old[it] != new[it] }
            if (changed.isEmpty()) return null
            return EntryUndo(
                after.gameId,
                changed.associateWith { old[it] ?: JsonNull },
                changed.associateWith { new[it] ?: JsonNull },
            )
        }
    }
}

/**
 * What a sync wrote to the service for [gameId], as far as it can be taken back. Library: the status [from] (null: the
 * game was added) [to], and the [completion] it had there. Reviews: [review], what was sent (`local`) and the one it
 * replaced (`remote`). Wishlist: the game alone, which was added.
 */
@Serializable
data class SentUndo(
    val gameId: Int,
    val name: String,
    val from: GameLibraryStatus? = null,
    val to: GameLibraryStatus? = null,
    val completion: CompletionStatus? = null,
    val review: SyncedReview? = null,
)

/** What undoing a run takes back: its changes to the library ([entries]) and to the service ([sent]). */
@Serializable
data class RunUndo(val entries: List<EntryUndo> = emptyList(), val sent: List<SentUndo> = emptyList()) {
    val gameIds: Set<Int> get() = (entries.map { it.gameId } + sent.map { it.gameId }).toSet()
}

/**
 * Collects what a run changes, for its [SyncRun.undo]. It travels in the coroutine context of the run, so the saves and
 * writes report to it wherever they happen, and a run that fails halfway still knows what it did. Outside a recorded
 * run there is none.
 */
class SyncJournal : AbstractCoroutineContextElement(SyncJournal) {
    private val state = MutableStateFlow(RunUndo())
    val undo: RunUndo get() = state.value

    fun entrySaved(before: LibraryEntry?, after: LibraryEntry) {
        val change = EntryUndo.of(before, after) ?: return
        state.update { undo ->
            val earlier = undo.entries.firstOrNull { it.gameId == change.gameId }
            undo.copy(entries = undo.entries.filterNot { it === earlier } + (earlier?.then(change) ?: change))
        }
    }

    fun sent(changes: List<SentUndo>) = state.update { it.copy(sent = it.sent + changes) }

    companion object Key : CoroutineContext.Key<SyncJournal>
}

/**
 * The [written] changes that can be taken back: an addition to a tracker that [canRemove] games, a status change, or a
 * completion replacing another, which [before] (the refs read before the write, by IGDB id) tells. A play time or a day
 * can't: the next sync would send it again.
 */
internal fun undoable(
    written: List<StatusChange>,
    before: Map<Int, ExternalGameRef>,
    canRemove: Boolean,
): List<SentUndo> = written.filter { change ->
    val had = before[change.gameId]?.completion
    when (change.from) {
        null -> canRemove
        change.to -> change.completion != null && had != null && had != change.completion
        else -> true
    }
}.map { SentUndo(it.gameId, it.name, it.from, it.to, before[it.gameId]?.completion) }
