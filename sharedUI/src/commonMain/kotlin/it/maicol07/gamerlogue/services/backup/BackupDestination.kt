package it.maicol07.gamerlogue.services.backup

import co.touchlab.kermit.Logger
import com.russhwolf.settings.ExperimentalSettingsApi
import com.russhwolf.settings.ObservableSettings
import com.russhwolf.settings.coroutines.getStringOrNullStateFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.StateFlow
import org.koin.core.annotation.Single
import kotlin.io.encoding.Base64

/** A folder the user picked, kept as a [bookmark] so its permission survives a restart. */
class PickedFolder(val bookmark: ByteArray, val name: String)

/** No folder was picked, or the one picked is gone (moved, unmounted, or its permission revoked). */
class NoBackupFolderException(message: String, cause: Throwable? = null) : IllegalStateException(message, cause)

/**
 * Whether the platform can hold on to a folder the user picked: it takes a bookmark (the persistable document
 * permission on Android, a path on the desktop), which the browser has no equivalent of.
 */
expect val supportsBackupFolder: Boolean

/** Asks the user for a folder; null when they cancelled. */
expect suspend fun pickBackupFolder(): PickedFolder?

/** The names of the files in the bookmarked folder. */
expect suspend fun folderFileNames(bookmark: ByteArray): List<String>

/** Writes [bytes] as [name] into the bookmarked folder, replacing a file of that name. */
expect suspend fun writeIntoFolder(bookmark: ByteArray, name: String, bytes: ByteArray)

/** Deletes [names] from the bookmarked folder; one already gone is not an error. */
expect suspend fun deleteFromFolder(bookmark: ByteArray, names: List<String>)

/** Gives up the folder's permission. */
expect fun releaseFolder(bookmark: ByteArray)

/**
 * The folder automatic backups are written to: anywhere the user picked, a cloud client's own folder included, which
 * is how a backup reaches the cloud without this app talking to any provider.
 *
 * The folder is held as a bookmark rather than a path, so the permission survives a restart; its name is kept beside
 * it only to show in the settings, since resolving a bookmark touches the file system.
 */
@OptIn(ExperimentalSettingsApi::class)
@Single
class BackupDestination(private val settings: ObservableSettings) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** The picked folder's name, null when there is none. */
    val folderName: StateFlow<String?> = settings.getStringOrNullStateFlow(scope, FOLDER_NAME_KEY)

    val hasFolder: Boolean get() = settings.getStringOrNull(FOLDER_KEY) != null

    /** Asks for a folder and keeps it; false when the user cancelled. */
    suspend fun choose(): Boolean {
        val folder = pickBackupFolder() ?: return false
        forget()
        settings.putString(FOLDER_KEY, Base64.encode(folder.bookmark))
        settings.putString(FOLDER_NAME_KEY, folder.name)
        return true
    }

    /** Drops the folder, giving up the permission its bookmark holds. */
    fun forget() {
        val bookmark = bookmark()
        if (bookmark != null) {
            // A folder already gone has nothing to release, and the settings must be cleared either way.
            runCatching { releaseFolder(bookmark) }
                .onFailure { Logger.w(it) { "The backup folder's permission could not be released" } }
        }
        settings.remove(FOLDER_KEY)
        settings.remove(FOLDER_NAME_KEY)
    }

    /**
     * Writes [bytes] as [name] into the folder, then leaves only the [keep] newest backups in it.
     * @throws NoBackupFolderException when no folder is held.
     */
    suspend fun write(name: String, bytes: ByteArray, keep: Int) {
        val bookmark = bookmark() ?: throw NoBackupFolderException("No backup folder was picked")
        writeIntoFolder(bookmark, name, bytes)
        val obsolete = obsoleteBackups(folderFileNames(bookmark), keep)
        if (obsolete.isNotEmpty()) deleteFromFolder(bookmark, obsolete)
    }

    private fun bookmark(): ByteArray? = settings.getStringOrNull(FOLDER_KEY)?.let { stored ->
        try {
            Base64.decode(stored)
        } catch (e: IllegalArgumentException) {
            throw NoBackupFolderException("The stored backup folder cannot be read", e)
        }
    }

    companion object {
        /** Device-specific, so the settings backup leaves them out. */
        const val FOLDER_KEY = "backup.folder"
        const val FOLDER_NAME_KEY = "backup.folderName"

        /** What a backup file is called; an automatic one adds [AUTO_MARKER], which is what retention goes by. */
        const val FILE_PREFIX = "gamerlogue-backup-"
        const val AUTO_MARKER = "auto-"
        const val FILE_SUFFIX = ".json"

        /** How many automatic backups the folder keeps; the oldest beyond this are deleted. */
        const val KEEP = 10
    }
}

/**
 * The files to delete from [names] so that only the [keep] newest automatic backups stay. Only the names
 * [backupFileName] writes are considered, so an export the user saved into the same folder by hand is never
 * deleted, nor is anything else they keep there; they sort by age because the timestamp in them does.
 */
internal fun obsoleteBackups(names: List<String>, keep: Int): List<String> = names
    .filter { it.startsWith(AUTOMATIC_PREFIX) && it.endsWith(BackupDestination.FILE_SUFFIX) }
    .sortedDescending()
    .drop(keep)

/**
 * The name of an automatic backup taken at [isoDateTime], its timestamp sortable as text. The fraction of a second
 * goes (an instant with none prints without it anyway, which would sort differently) and so does the `Z`, since a
 * colon is no filename character on Windows and what is left reads as a local-looking stamp either way.
 */
internal fun backupFileName(isoDateTime: String): String {
    val stamp = isoDateTime.substringBefore('.').removeSuffix("Z").replace(':', '-')
    return "$AUTOMATIC_PREFIX$stamp${BackupDestination.FILE_SUFFIX}"
}

private const val AUTOMATIC_PREFIX = BackupDestination.FILE_PREFIX + BackupDestination.AUTO_MARKER
