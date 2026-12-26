package it.maicol07.gamerlogue.services.ai

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.engine.spec.tempdir
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import java.io.File
import java.io.IOException
import java.security.MessageDigest

private val content = ByteArray(1000) { (it % 251).toByte() }
private val remote = RemoteFile(
    url = "https://example.com/model",
    size = content.size.toLong(),
    sha256 = MessageDigest.getInstance("SHA-256").digest(content).toHexString(),
)

class FileDownloaderTest : StringSpec({
    val ranges = mutableListOf<String?>()

    fun downloader(honoursRange: Boolean = true, body: ByteArray = content) = FileDownloader(
        HttpClient(
            MockEngine { request ->
                val range = request.headers[HttpHeaders.Range]
                ranges += range
                val from = range?.removePrefix("bytes=")?.removeSuffix("-")?.toInt()
                if (from != null && honoursRange) {
                    respond(body.copyOfRange(from, body.size), HttpStatusCode.PartialContent)
                } else {
                    respond(body)
                }
            }
        ) { expectSuccess = true }
    )

    beforeTest { ranges.clear() }

    "a file is stored under its name only once complete" {
        val target = File(tempdir(), "folder/model")
        var held = 0L
        downloader().download(remote, target) { held = it }

        target.readBytes() shouldBe content
        FileDownloader.partOf(target).exists() shouldBe false
        held shouldBe remote.size
    }

    "an interrupted download goes on from where it stopped" {
        val target = File(tempdir(), "model")
        FileDownloader.partOf(target).writeBytes(content.copyOf(400))
        downloader().download(remote, target) {}

        ranges shouldContainExactly listOf("bytes=400-")
        target.readBytes() shouldBe content
    }

    "a server that ignores the range starts over" {
        val target = File(tempdir(), "model")
        FileDownloader.partOf(target).writeBytes(content.copyOf(400))
        downloader(honoursRange = false).download(remote, target) {}

        target.readBytes() shouldBe content
    }

    "a complete part is only verified" {
        val target = File(tempdir(), "model")
        FileDownloader.partOf(target).writeBytes(content)
        downloader().download(remote, target) {}

        ranges shouldBe emptyList()
        target.readBytes() shouldBe content
    }

    "a damaged file is thrown away" {
        val target = File(tempdir(), "model")
        shouldThrow<ChecksumException> { downloader(body = ByteArray(1000)).download(remote, target) {} }

        target.exists() shouldBe false
        FileDownloader.partOf(target).exists() shouldBe false
    }

    "a transfer cut short keeps what arrived" {
        val target = File(tempdir(), "model")
        shouldThrow<IOException> { downloader(body = content.copyOf(300)).download(remote, target) {} }

        target.exists() shouldBe false
        FileDownloader.partOf(target).length() shouldBe 300
    }
})
