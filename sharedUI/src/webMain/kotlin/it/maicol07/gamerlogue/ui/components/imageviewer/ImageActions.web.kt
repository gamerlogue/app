package it.maicol07.gamerlogue.ui.components.imageviewer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.download

@Composable
actual fun rememberSaveImage(): suspend (bytes: ByteArray, fileName: String) -> Boolean = remember { ::download }

private suspend fun download(bytes: ByteArray, fileName: String): Boolean {
    FileKit.download(bytes, fileName)
    return true
}
