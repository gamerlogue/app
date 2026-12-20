package it.maicol07.gamerlogue.desktop

import dev.nucleusframework.core.runtime.Platform
import dev.nucleusframework.updater.NucleusUpdater
import dev.nucleusframework.updater.UpdateResult
import dev.nucleusframework.updater.exception.ChecksumException
import dev.nucleusframework.updater.provider.GenericProvider
import dev.nucleusframework.updater.testing.FeedFault
import dev.nucleusframework.updater.testing.UpdateFeedServer
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.flow.last
import java.io.File
import java.nio.file.Files
import kotlin.random.Random

private const val TEST_ARTIFACT_BYTES = 16 * 1024

private fun testArtifactName(version: String): String {
    val arch = if ("aarch64" in System.getProperty("os.arch").lowercase() || "arm64" in System.getProperty("os.arch").lowercase()) {
        "arm64"
    } else {
        "x64"
    }
    return when (Platform.Current) {
        Platform.Windows -> "gamerlogue-$version-$arch-nsis.exe"
        Platform.MacOS -> "gamerlogue-$version-$arch.dmg"
        else -> "gamerlogue-$version-$arch.deb"
    }
}

private fun testExecutableType(): String = when (Platform.Current) {
    Platform.Windows -> "nsis"
    Platform.MacOS -> "dmg"
    else -> "deb"
}

class DesktopUpdaterTest : StringSpec({
    "detects and downloads a byte-identical update from a local feed" {
        val work = Files.createTempDirectory("gamerlogue-updater-test-").toFile()
        val payload = Random(42).nextBytes(TEST_ARTIFACT_BYTES)
        val artifact = File(work, testArtifactName("2.0.0")).apply { writeBytes(payload) }
        UpdateFeedServer().use { feed ->
            feed.publish("2.0.0", listOf(artifact), platform = Platform.Current)
            val updater = NucleusUpdater {
                currentVersion = "1.0.0"
                executableType = testExecutableType()
                provider = GenericProvider(feed.baseUrl)
            }
            val result = updater.checkForUpdates().shouldBeInstanceOf<UpdateResult.Available>()
            result.info.version shouldBe "2.0.0"
            val downloaded = updater.downloadUpdate(result.info).last().file
            downloaded?.readBytes() shouldBe payload
            downloaded?.delete()
        }
        work.deleteRecursively()
    }

    "reports not available when already on the published version" {
        val work = Files.createTempDirectory("gamerlogue-updater-test-").toFile()
        val artifact = File(work, testArtifactName("2.0.0")).apply { writeBytes(Random(7).nextBytes(TEST_ARTIFACT_BYTES)) }
        UpdateFeedServer().use { feed ->
            feed.publish("2.0.0", listOf(artifact), platform = Platform.Current)
            val updater = NucleusUpdater {
                currentVersion = "2.0.0"
                executableType = testExecutableType()
                provider = GenericProvider(feed.baseUrl)
            }
            updater.checkForUpdates() shouldBe UpdateResult.NotAvailable
        }
        work.deleteRecursively()
    }

    "rejects a corrupted artifact via SHA-512 verification" {
        val work = Files.createTempDirectory("gamerlogue-updater-test-").toFile()
        val artifact = File(work, testArtifactName("2.0.0")).apply { writeBytes(Random(99).nextBytes(TEST_ARTIFACT_BYTES)) }
        UpdateFeedServer().use { feed ->
            feed.publish("2.0.0", listOf(artifact), platform = Platform.Current)
            feed.fault(FeedFault.Corrupt(offset = TEST_ARTIFACT_BYTES / 2L), path = artifact.name)
            val updater = NucleusUpdater {
                currentVersion = "1.0.0"
                executableType = testExecutableType()
                provider = GenericProvider(feed.baseUrl)
            }
            val result = updater.checkForUpdates().shouldBeInstanceOf<UpdateResult.Available>()
            shouldThrow<ChecksumException> {
                updater.downloadUpdate(result.info).last()
            }
        }
        work.deleteRecursively()
    }
})
