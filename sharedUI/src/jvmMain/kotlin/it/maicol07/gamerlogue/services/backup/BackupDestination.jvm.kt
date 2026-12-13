package it.maicol07.gamerlogue.services.backup

import io.github.vinceglb.filekit.BookmarkData
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.bookmarkData
import io.github.vinceglb.filekit.delete
import io.github.vinceglb.filekit.dialogs.openDirectoryPicker
import io.github.vinceglb.filekit.div
import io.github.vinceglb.filekit.fromBookmarkData
import io.github.vinceglb.filekit.list
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.releaseBookmark
import io.github.vinceglb.filekit.write

/** The bookmark is the folder path: the desktop needs no permission to keep reading it. */
actual val supportsBackupFolder: Boolean = true

actual suspend fun pickBackupFolder(): PickedFolder? {
    val folder = FileKit.openDirectoryPicker() ?: return null
    return PickedFolder(folder.bookmarkData().bytes, folder.name)
}

actual suspend fun folderFileNames(bookmark: ByteArray): List<String> = folder(bookmark).list().map { it.name }

actual suspend fun writeIntoFolder(bookmark: ByteArray, name: String, bytes: ByteArray) {
    (folder(bookmark) / name).write(bytes)
}

actual suspend fun deleteFromFolder(bookmark: ByteArray, names: List<String>) {
    val folder = folder(bookmark)
    names.forEach { (folder / it).delete(mustExist = false) }
}

actual fun releaseFolder(bookmark: ByteArray) = folder(bookmark).releaseBookmark()

private fun folder(bookmark: ByteArray): PlatformFile = try {
    PlatformFile.fromBookmarkData(BookmarkData(bookmark))
} catch (e: IllegalStateException) { // FileKitException: the tree is gone or the permission was revoked.
    throw NoBackupFolderException("The backup folder can no longer be reached", e)
}
