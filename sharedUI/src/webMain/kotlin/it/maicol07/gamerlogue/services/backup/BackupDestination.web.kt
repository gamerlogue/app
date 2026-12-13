package it.maicol07.gamerlogue.services.backup

/**
 * The browser gives no lasting handle on a folder: the directory picker's one dies with the page, so an automatic
 * backup would have nowhere to go. The settings hide the whole section instead of offering one that cannot run.
 */
actual val supportsBackupFolder: Boolean = false

private const val UNSUPPORTED = "The browser cannot keep a backup folder"

actual suspend fun pickBackupFolder(): PickedFolder? = throw NoBackupFolderException(UNSUPPORTED)

actual suspend fun folderFileNames(bookmark: ByteArray): List<String> = throw NoBackupFolderException(UNSUPPORTED)

actual suspend fun writeIntoFolder(bookmark: ByteArray, name: String, bytes: ByteArray): Unit =
    throw NoBackupFolderException(UNSUPPORTED)

actual suspend fun deleteFromFolder(bookmark: ByteArray, names: List<String>): Unit =
    throw NoBackupFolderException(UNSUPPORTED)

actual fun releaseFolder(bookmark: ByteArray): Unit = throw NoBackupFolderException(UNSUPPORTED)
