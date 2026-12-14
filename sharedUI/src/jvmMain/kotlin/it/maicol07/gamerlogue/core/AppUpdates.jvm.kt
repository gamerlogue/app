package it.maicol07.gamerlogue.core

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import dev.nucleusframework.core.runtime.ExecutableRuntime
import dev.nucleusframework.updater.NucleusUpdater
import dev.nucleusframework.updater.UpdateResult
import dev.nucleusframework.updater.UpdaterConfig
import dev.nucleusframework.updater.provider.GitHubProvider
import io.ktor.util.cio.writeChannel
import it.maicol07.gamerlogue.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject
import java.nio.file.Path
import kotlin.io.path.Path
import kotlin.io.path.createTempDirectory
import kotlin.io.path.deleteRecursively
import kotlin.io.path.div
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.moveTo
import kotlin.system.exitProcess

private val osName = System.getProperty("os.name").lowercase()
private val isWindows = "win" in osName
private val isMac = "mac" in osName

/** The installer the release attaches for this OS. */
private val installerExtension = when {
    isWindows -> ".exe"
    isMac -> ".dmg"
    else -> ".deb"
}

/** The installed app's executable; null when run from Gradle, where there is nothing to update. */
private val launcher: Path? =
    if (ExecutableRuntime.isDev()) null else ProcessHandle.current().info().command().map(::Path).orElse(null)

/**
 * Checks the GitHub releases; installing downloads this OS's installer, installs it with as few prompts as the OS
 * allows, and reopens the app. On Windows Nucleus's updater does it, from the release's NSIS installer.
 */
@Composable
actual fun rememberAppUpdater(): AppUpdater? {
    val launcher = launcher ?: return null
    val releases = koinInject<GitHubReleases>()
    val preferences = koinInject<AppPreferences>()
    return remember(releases, preferences) {
        object : AppUpdater {
            override suspend fun check(): AppUpdate? {
                val prereleases = preferences.updatePrereleases.value
                // The GitHub check gives the notes the update shows; on Windows Nucleus's own feed then picks the files.
                return releases.newerRelease(
                    BuildConfig.APP_VERSION,
                    prereleases,
                    { it.endsWith(installerExtension) },
                ) { url ->
                    if (isWindows) {
                        installWithNucleus(prereleases)
                    } else {
                        val installer = withContext(Dispatchers.IO) {
                            createTempDirectory("gamerlogue-update") / url.substringAfterLast('/')
                        }
                        releases.download(url, installer.toFile().writeChannel())
                        install(installer, launcher)
                    }
                }
            }
        }
    }
}

/**
 * Downloads the release's NSIS installer (only the blocks that changed, when the installed one's block map allows) and
 * runs it silently over the installed app, in the folder the user picked, then reopens the app.
 */
private suspend fun installWithNucleus(prereleases: Boolean) {
    val updater = NucleusUpdater(
        UpdaterConfig().apply {
            provider = GitHubProvider(owner = GitHubReleases.OWNER, repo = GitHubReleases.REPO)
            allowPrerelease = prereleases
        },
    )
    when (val result = updater.checkForUpdates()) {
        is UpdateResult.Available -> {
            // Only the last progress report, the finished one, carries the downloaded file.
            val installer = checkNotNull(updater.downloadUpdate(result.info).last().file) { "The update download had no file" }
            updater.installAndRestart(installer)
        }
        is UpdateResult.Error -> throw result.exception
        // The GitHub release is out but its update feed (latest.yml) isn't yet, e.g. while the upload is running.
        UpdateResult.NotAvailable -> error("The release has no update feed for Windows")
    }
}

private suspend fun install(installer: Path, launcher: Path): Nothing = withContext(Dispatchers.IO) {
    val pid = ProcessHandle.current().pid().toString()
    if (isMac) {
        // Launcher at <bundle>.app/Contents/MacOS/<name>. Copied aside first, so a failed copy keeps the app.
        val bundle = launcher.parent.parent.parent
        val copy = bundle.resolveSibling("${bundle.fileName}.update")
        val mount = createTempDirectory("gamerlogue-dmg")
        run("hdiutil", "attach", "-nobrowse", "-readonly", "-mountpoint", "$mount", "$installer")
        try {
            run("ditto", "${mount.listDirectoryEntries("*.app").single()}", "$copy")
        } finally {
            run("hdiutil", "detach", "$mount")
        }
        @OptIn(kotlin.io.path.ExperimentalPathApi::class)
        bundle.deleteRecursively()
        copy.moveTo(bundle)
        detachedAfterExit(pid, "open", "$bundle")
    } else {
        // The one prompt left: the system password, which installing a package needs.
        run("pkexec", "apt-get", "install", "-y", "$installer")
        detachedAfterExit(pid, "$launcher")
    }
    exitProcess(0)
}

/** Runs [command] to the end; a failure (a cancelled password prompt too) throws with its output. */
private fun run(vararg command: String) {
    val process = ProcessBuilder(*command).redirectErrorStream(true).start()
    val output = process.inputStream.bufferedReader().readText()
    check(process.waitFor() == 0) { "${command.first()} failed: $output" }
}

/** Starts [command] to outlive the app: its output is discarded, as nobody reads it once the app has exited. */
private fun detached(vararg command: String) {
    ProcessBuilder(*command)
        .redirectOutput(ProcessBuilder.Redirect.DISCARD)
        .redirectError(ProcessBuilder.Redirect.DISCARD)
        .start()
}

/** Starts [command] once the process [pid] (the app) has exited. */
private fun detachedAfterExit(pid: String, vararg command: String) =
    detached("sh", "-c", """while kill -0 "$0" 2>/dev/null; do sleep 1; done; exec "$@"""", pid, *command)
