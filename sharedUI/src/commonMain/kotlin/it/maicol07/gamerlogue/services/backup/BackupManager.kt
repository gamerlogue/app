package it.maicol07.gamerlogue.services.backup

import com.russhwolf.settings.ObservableSettings
import it.maicol07.gamerlogue.services.MatchMemory
import it.maicol07.gamerlogue.services.ReviewSyncState
import it.maicol07.gamerlogue.services.ServiceConnector
import it.maicol07.gamerlogue.services.SyncCoordinator
import it.maicol07.gamerlogue.services.SyncHistory
import it.maicol07.gamerlogue.services.SyncRunner
import it.maicol07.gamerlogue.services.SyncStorage
import it.maicol07.gamerlogue.services.TrackerSync
import it.maicol07.gamerlogue.services.WishlistSyncState
import it.maicol07.gamerlogue.ui.views.settings.utils.SettingsKeys
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import org.koin.core.annotation.Single
import kotlin.time.Clock

/**
 * Builds and restores backups: the app's settings and sync state, which live on this device, and the library and
 * lists, which live on the Gamerlogue account ([ServerBackup]).
 *
 * The sync state owners are injected only so their documents are open (each opens its own on creation, [TrackerSync]
 * also the completions') and listed by [SyncStorage.documents].
 */
@Single
@Suppress("LongParameterList", "UnusedParameter")
class BackupManager(
    private val settings: ObservableSettings,
    private val storage: SyncStorage,
    private val server: ServerBackup,
    trackerSync: TrackerSync,
    wishlistSyncState: WishlistSyncState,
    reviewSyncState: ReviewSyncState,
    matchMemory: MatchMemory,
    syncHistory: SyncHistory,
) {
    /** The backup of [sections], encrypted with [password] when there is one. */
    suspend fun export(sections: Set<BackupSection>, password: String?): ByteArray =
        BackupCodec.encode(
            sections.associateWith { section ->
                when (section) {
                    BackupSection.SETTINGS -> exportSettings()
                    BackupSection.SYNC_STATE -> JsonObject(storage.documents.mapValues { it.value.read() })
                    BackupSection.LIBRARY -> json.encodeToJsonElement(server.libraryEntries())
                    BackupSection.LISTS -> json.encodeToJsonElement(server.lists())
                }
            },
            password,
            Clock.System.now().toEpochMilliseconds(),
        )

    /**
     * Restores [sections] of [content]; settings and documents the backup lacks are left as they are. Everything is
     * decoded before the first write, so a damaged backup ([InvalidBackupException]) changes nothing.
     */
    suspend fun restore(content: Map<BackupSection, JsonElement>, sections: Set<BackupSection>) {
        val writes = try {
            content.filterKeys { it in sections }.flatMap { (section, data) ->
                when (section) {
                    BackupSection.SETTINGS -> data.jsonObject.filterKeys(::isBackedUp).map { (key, value) ->
                        val primitive = value.jsonPrimitive
                        suspend { restoreSetting(key, primitive) }
                    }
                    // A document of a feature this version lacks has no owner here: skipped.
                    BackupSection.SYNC_STATE -> data.jsonObject.mapNotNull { (name, document) ->
                        storage.documents[name]?.replacement(document)
                    }
                    BackupSection.LIBRARY -> json.decodeFromJsonElement<List<BackupLibraryEntry>>(data).let { entries ->
                        listOf(suspend { server.restoreLibrary(entries) })
                    }
                    BackupSection.LISTS -> json.decodeFromJsonElement<List<BackupList>>(data).let { lists ->
                        listOf(suspend { server.restoreLists(lists) })
                    }
                }
            }
        } catch (e: IllegalArgumentException) { // SerializationException included
            throw InvalidBackupException("Damaged backup content", e)
        }
        writes.forEach { it() }
    }

    private fun exportSettings(): JsonObject =
        JsonObject(settings.keys.filter(::isBackedUp).mapNotNull { key -> readSetting(key)?.let { key to it } }.toMap())

    /**
     * Settings have no type to ask for: Android keeps typed values (a getter of another type throws), the desktop and
     * the web only strings. So try the types the app writes, strings first.
     */
    private fun readSetting(key: String): JsonPrimitive? {
        val readers = listOf<(String) -> JsonPrimitive?>(
            { settings.getStringOrNull(it)?.let(::JsonPrimitive) },
            { settings.getBooleanOrNull(it)?.let(::JsonPrimitive) },
            { settings.getIntOrNull(it)?.let(::JsonPrimitive) },
            { settings.getLongOrNull(it)?.let(::JsonPrimitive) },
        )
        return readers.firstNotNullOfOrNull { reader ->
            try {
                reader(key)
            } catch (_: ClassCastException) {
                null // Stored with another type on Android: try the next one.
            }
        }
    }

    /**
     * Writes [value] with the type it reads as, since a backup from the desktop or the web carries every value as a
     * string and Android's typed getters throw on a string. Values the app stores as numbers are ints or epoch
     * millis (longs, past the int range); handles are the only free text, kept strings even when they look numeric.
     */
    private fun restoreSetting(key: String, primitive: JsonPrimitive) {
        val flag = primitive.booleanOrNull
        val number = primitive.longOrNull
        // ponytail: type inferred from the value; a typed spec per key if a free-text setting other than handles appears.
        when {
            key.endsWith(".${ServiceConnector.HANDLE_KEY}") -> settings.putString(key, primitive.content)
            flag != null -> settings.putBoolean(key, flag)
            number != null && number in Int.MIN_VALUE..Int.MAX_VALUE -> settings.putInt(key, number.toInt())
            number != null -> settings.putLong(key, number)
            else -> settings.putString(key, primitive.content)
        }
    }

    private companion object {
        val json = Json { ignoreUnknownKeys = true }

        val APP_KEYS = SettingsKeys.entries.map { it.name }.toSet()

        /** Families of the app's own keys: on the desktop the settings are the user's Java preferences root. */
        val PREFIXES = listOf("service.", "sync.", "reminders.", "backup.")

        /**
         * This device's state, or the signed-in sessions (account cache, service connections and profiles), which a
         * backup of settings alone must not bring back: a service marked connected without its cookies is signed out,
         * and the backup folder is a permission this device holds, worth nothing on another one.
         */
        val EXCLUDED = setOf(
            "user_data",
            SyncCoordinator.LAST_PERIODIC_KEY,
            BackupDestination.FOLDER_KEY,
            BackupDestination.FOLDER_NAME_KEY,
            BackupSchedule.LAST_AT_KEY,
            BackupSchedule.LAST_ERROR_KEY,
        )
        val EXCLUDED_SUFFIXES = listOf(".${SyncCoordinator.CONNECTED}", ".${SyncRunner.LAST_SYNC_AT}", ".profile")

        fun isBackedUp(key: String): Boolean =
            (key in APP_KEYS || PREFIXES.any(key::startsWith)) &&
                key !in EXCLUDED &&
                EXCLUDED_SUFFIXES.none(key::endsWith)
    }
}
