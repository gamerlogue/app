package it.maicol07.gamerlogue.services.backup

import com.russhwolf.settings.ObservableSettings
import it.maicol07.gamerlogue.services.AccountSettingsSync
import it.maicol07.gamerlogue.services.MatchMemory
import it.maicol07.gamerlogue.services.ReviewSyncState
import it.maicol07.gamerlogue.services.ReviewTranslations
import it.maicol07.gamerlogue.services.SyncCoordinator
import it.maicol07.gamerlogue.services.SyncHistory
import it.maicol07.gamerlogue.services.SyncRunner
import it.maicol07.gamerlogue.services.SyncStorage
import it.maicol07.gamerlogue.services.TrackerSync
import it.maicol07.gamerlogue.services.WishlistSyncState
import it.maicol07.gamerlogue.services.readValue
import it.maicol07.gamerlogue.services.writeValue
import it.maicol07.gamerlogue.ui.views.settings.utils.SettingsKeys
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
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
    reviewTranslations: ReviewTranslations,
    matchMemory: MatchMemory,
    syncHistory: SyncHistory,
) {
    /** The sync state, without how far this device got exchanging it with the account. */
    private val documents get() = storage.documents - AccountSettingsSync.DOCUMENT

    /** The backup of [sections], encrypted with [password] when there is one. */
    suspend fun export(sections: Set<BackupSection>, password: String?): ByteArray =
        BackupCodec.encode(
            sections.associateWith { section ->
                when (section) {
                    BackupSection.SETTINGS -> exportSettings()
                    BackupSection.SYNC_STATE -> JsonObject(documents.mapValues { it.value.read() })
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
                        suspend { settings.writeValue(key, primitive) }
                    }
                    // A document of a feature this version lacks has no owner here: skipped.
                    BackupSection.SYNC_STATE -> data.jsonObject.mapNotNull { (name, document) ->
                        documents[name]?.replacement(document)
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
        JsonObject(settings.keys.filter(::isBackedUp).mapNotNull { key -> settings.readValue(key)?.let { key to it } }.toMap())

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
