package it.maicol07.gamerlogue.ui.components.imageviewer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.dialogs.openFileSaver
import io.github.vinceglb.filekit.write

@Composable
actual fun rememberSaveImage(): suspend (bytes: ByteArray, fileName: String) -> Boolean = remember { ::saveWithDialog }

private suspend fun saveWithDialog(bytes: ByteArray, fileName: String): Boolean {
    val file = FileKit.openFileSaver(
        suggestedName = fileName.substringBeforeLast('.'),
        defaultExtension = fileName.substringAfterLast('.', missingDelimiterValue = "jpg")
    ) ?: return false
    file.write(bytes)
    return true
}
