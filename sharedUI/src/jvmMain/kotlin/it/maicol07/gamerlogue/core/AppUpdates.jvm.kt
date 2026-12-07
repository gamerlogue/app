package it.maicol07.gamerlogue.core

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.ktor.util.cio.writeChannel
import it.maicol07.gamerlogue.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject
import java.nio.file.Path
import kotlin.io.path.Path
import kotlin.io.path.createTempDirectory
import kotlin.io.path.deleteRecursively
import kotlin.io.path.div
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.moveTo
import kotlin.io.path.writeText
import kotlin.system.exitProcess

private val osName = System.getProperty("os.name").lowercase()
private val isWindows = "win" in osName
private val isMac = "mac" in osName

/** The installer the release attaches for this OS: an MSI on Windows, since it can install without its wizard. */
private val installerExtension = when {
    isWindows -> ".msi"
    isMac -> ".dmg"
    else -> ".deb"
}

/** The packaged app's launcher, set by jpackage; null when run from Gradle, where there is nothing to update. */
private val launcher: Path? = System.getProperty("jpackage.app-path")?.let(::Path)

/**
 * Checks the GitHub releases; installing downloads this OS's installer, installs it with as few prompts as the OS
 * allows, and reopens the app.
 */
@Composable
actual fun rememberAppUpdater(): AppUpdater? {
    val launcher = launcher ?: return null
    val releases = koinInject<GitHubReleases>()
    val preferences = koinInject<AppPreferences>()
    return remember(releases, preferences) {
        object : AppUpdater {
            override suspend fun check() = releases.newerRelease(
                BuildConfig.APP_VERSION,
                preferences.updatePrereleases.value,
                { it.endsWith(installerExtension) },
            ) { url ->
                val installer = withContext(Dispatchers.IO) {
                    createTempDirectory("gamerlogue-update") / url.substringAfterLast('/')
                }
                releases.download(url, installer.toFile().writeChannel())
                install(installer, launcher)
            }
        }
    }
}

private suspend fun install(installer: Path, launcher: Path): Nothing = withContext(Dispatchers.IO) {
    val pid = ProcessHandle.current().pid().toString()
    when {
        // The files of a running app are locked: a script waits for it to exit, installs and reopens it.
        isWindows -> {
            val script = installer.resolveSibling("update.cmd").apply { writeText(WINDOWS_UPDATE_SCRIPT) }
            detached("cmd", "/c", "$script", pid, "$installer", "${launcher.parent}", "$launcher")
        }
        isMac -> {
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
        }
        else -> {
            // The one prompt left: the system password, which installing a package needs.
            run("pkexec", "apt-get", "install", "-y", "$installer")
            detachedAfterExit(pid, "$launcher")
        }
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

/**
 * %1 the app's pid, %2 the MSI, %3 the install folder (kept: the user may have picked it), %4 the launcher.
 * `ping` sleeps: `timeout` refuses to run without a console. `/passive` shows only a progress bar.
 */
private val WINDOWS_UPDATE_SCRIPT = """
    @echo off
    :wait
    tasklist /fi "PID eq %1" /nh | find "%1" >nul && (ping -n 2 127.0.0.1 >nul & goto wait)
    msiexec /i "%~2" /passive INSTALLDIR="%~3"
    start "" "%~4"
""".trimIndent().replace("\n", "\r\n")
