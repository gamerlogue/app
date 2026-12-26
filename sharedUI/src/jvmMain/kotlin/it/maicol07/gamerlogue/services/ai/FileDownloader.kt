package it.maicol07.gamerlogue.services.ai

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest

/** The client of [FileDownloader]: only a stalled transfer times out, however long the whole one takes. */
internal fun modelDownloadClient() = HttpClient {
    expectSuccess = true
    install(HttpTimeout) {
        connectTimeoutMillis = STALL_TIMEOUT_MILLIS
        socketTimeoutMillis = STALL_TIMEOUT_MILLIS
    }
}

private const val STALL_TIMEOUT_MILLIS = 30_000L

/** The disk has no room for the file. */
internal class NoSpaceException(message: String) : IOException(message)

/** What arrived isn't the expected file. */
internal class ChecksumException(message: String) : IOException(message)

/** A file to download, known in advance by its [size] and [sha256]. */
internal data class RemoteFile(val url: String, val size: Long, val sha256: String)

/** Downloads large files, resuming an interrupted one. */
internal class FileDownloader(private val client: HttpClient) {
    /**
     * Downloads [file] to [target], which appears only once complete and verified; what arrives waits beside it in a
     * `.part` file, which the next call goes on from. [onProgress] gets the bytes held so far.
     */
    suspend fun download(file: RemoteFile, target: File, onProgress: (Long) -> Unit): Unit = withContext(Dispatchers.IO) {
        Files.createDirectories(target.parentFile.toPath())
        val part = partOf(target)
        if (part.length() > file.size) Files.delete(part.toPath())
        val missing = file.size - part.length()
        if (target.parentFile.usableSpace < missing) throw NoSpaceException("$missing bytes needed for ${target.name}")
        if (missing > 0) fetch(file, part, onProgress)
        if (part.length() != file.size) throw IOException("${target.name} stopped at ${part.length()} of ${file.size} bytes")
        if (sha256(part) != file.sha256) {
            Files.delete(part.toPath())
            throw ChecksumException("${target.name} doesn't match its checksum")
        }
        Files.move(part.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
    }

    private suspend fun fetch(file: RemoteFile, part: File, onProgress: (Long) -> Unit) {
        val held = part.length()
        client.prepareGet(file.url) {
            if (held > 0) header(HttpHeaders.Range, "bytes=$held-")
        }.execute { response ->
            // A server that ignores the range sends the file from its start.
            val resumed = response.status == HttpStatusCode.PartialContent
            var received = if (resumed) held else 0
            val channel = response.bodyAsChannel()
            val buffer = ByteArray(BUFFER_SIZE)
            FileOutputStream(part, resumed).use { output ->
                while (true) {
                    val read = channel.readAvailable(buffer)
                    if (read < 0) break
                    output.write(buffer, 0, read)
                    received += read
                    onProgress(received)
                }
            }
        }
    }

    private suspend fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(BUFFER_SIZE)
        file.inputStream().use { input ->
            while (true) {
                currentCoroutineContext().ensureActive()
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().toHexString()
    }

    companion object {
        private const val BUFFER_SIZE = 1 shl 18

        fun partOf(target: File) = File(target.path + ".part")
    }
}
