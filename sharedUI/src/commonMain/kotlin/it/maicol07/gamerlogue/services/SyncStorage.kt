package it.maicol07.gamerlogue.services

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.okio.OkioSerializer
import androidx.datastore.core.okio.OkioStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import okio.BufferedSink
import okio.BufferedSource
import okio.FileSystem
import okio.Path
import kotlin.concurrent.atomics.AtomicReference
import kotlin.concurrent.atomics.ExperimentalAtomicApi

/**
 * Where the sync state lives (baselines, picks, history), apart from the settings: it grows with the libraries, past
 * what a settings value holds (8 KB on the desktop). Each [dataStore] is one JSON document under its name; there must
 * be one per name in the process, which the `@Single` owners guarantee.
 */
@OptIn(ExperimentalAtomicApi::class)
abstract class SyncStorage {
    private val opened = AtomicReference(emptyMap<String, SyncDocument<*>>())

    /** The documents opened so far by name, for the backup: a document is opened when its owner is created. */
    val documents: Map<String, SyncDocument<*>> get() = opened.load()

    /**
     * The document [name], [default] before its first write. One that no longer parses fails every read and write
     * with a [CorruptionException] instead of reading as [default]: an empty baseline would mean a first sync.
     */
    fun <T> dataStore(name: String, serializer: KSerializer<T>, default: T): DataStore<T> {
        val store = open(name, serializer, default)
        val document = SyncDocument(store, serializer)
        // Owners may be created on different threads at once.
        while (true) {
            val current = opened.load()
            if (opened.compareAndSet(current, current + (name to document))) return store
        }
    }

    protected abstract fun <T> open(name: String, serializer: KSerializer<T>, default: T): DataStore<T>
}

/** An open sync state document, handled as JSON by the backup and the exchange with the account. */
class SyncDocument<T>(private val store: DataStore<T>, private val serializer: KSerializer<T>) {
    /** Emits the document, then again whenever it changes. */
    val changes: Flow<*> get() = store.data

    suspend fun read(): JsonElement = json.encodeToJsonElement(serializer, store.data.first())

    /**
     * The write replacing the document with [content], decoded now so a restore can check every document before
     * touching any; one that doesn't decode throws a `SerializationException`.
     */
    fun replacement(content: JsonElement): suspend () -> Unit {
        val value = json.decodeFromJsonElement(serializer, content)
        return { store.updateData { value } }
    }

    /** Replaces the document with what [transform] makes of it, with no write in between. */
    suspend fun update(transform: (JsonElement) -> JsonElement) {
        store.updateData {
            json.decodeFromJsonElement(serializer, transform(json.encodeToJsonElement(serializer, it)))
        }
    }

    private companion object {
        val json = Json { ignoreUnknownKeys = true }
    }
}

/** Keeps each document in `name.json` under [directory], its DataStores working in [scope]. */
class FileSyncStorage(
    private val fileSystem: FileSystem,
    private val directory: Path,
    private val scope: CoroutineScope,
) : SyncStorage() {
    override fun <T> open(name: String, serializer: KSerializer<T>, default: T): DataStore<T> =
        DataStoreFactory.create(
            storage = OkioStorage(fileSystem, JsonOkioSerializer(serializer, default)) { directory / "$name.json" },
            scope = scope,
        )
}

/** A sync state document as JSON; one that doesn't decode is a [CorruptionException], as DataStore expects. */
internal class JsonOkioSerializer<T>(private val serializer: KSerializer<T>, default: T) : OkioSerializer<T> {
    override val defaultValue: T = default

    override suspend fun readFrom(source: BufferedSource): T = try {
        json.decodeFromString(serializer, source.readUtf8())
    } catch (e: IllegalArgumentException) { // SerializationException included
        throw CorruptionException("Unreadable sync state", e)
    }

    override suspend fun writeTo(t: T, sink: BufferedSink) {
        sink.writeUtf8(json.encodeToString(serializer, t))
    }

    private companion object {
        val json = Json { ignoreUnknownKeys = true }
    }
}
