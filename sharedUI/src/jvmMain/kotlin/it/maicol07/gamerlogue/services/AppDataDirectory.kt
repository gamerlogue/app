package it.maicol07.gamerlogue.services

import dev.nucleusframework.core.runtime.NucleusApp
import okio.Path
import okio.Path.Companion.toPath
import java.io.File

/**
 * True when run from Gradle (`run`, hot reload), which passes the `.dev` app id (desktopApp/build.gradle.kts): the dev
 * build stores its data apart from the installed app's.
 */
internal val isDevBuild: Boolean = NucleusApp.appId.endsWith(".dev")

/**
 * The per-user data directory of the desktop app, by OS convention: `%APPDATA%\Gamerlogue` on Windows,
 * `~/Library/Application Support/Gamerlogue` on macOS, `$XDG_DATA_HOME/gamerlogue` (`~/.local/share`) elsewhere.
 * The dev build uses `Gamerlogue Dev` (`gamerlogue-dev` on Linux).
 */
internal fun appDataDirectory(): Path {
    val os = System.getProperty("os.name").lowercase()
    val home = System.getProperty("user.home").toPath()
    val name = if (isDevBuild) "Gamerlogue Dev" else "Gamerlogue"
    return when {
        os.startsWith("windows") -> (env("APPDATA") ?: (home / "AppData" / "Roaming")) / name
        os.startsWith("mac") -> home / "Library" / "Application Support" / name
        else -> (env("XDG_DATA_HOME") ?: (home / ".local" / "share")) / name.lowercase().replace(' ', '-')
    }
}

/**
 * Where the downloaded AI models go: gigabytes that must not follow a roaming Windows profile, so
 * `%LOCALAPPDATA%` there rather than [appDataDirectory].
 */
internal fun modelsDirectory(): File {
    val data = appDataDirectory()
    val base = env("LOCALAPPDATA")?.takeIf { System.getProperty("os.name").startsWith("Windows") }?.div(data.name) ?: data
    return (base / "models").toFile()
}

private fun env(name: String): Path? = System.getenv(name)?.takeIf { it.isNotBlank() }?.toPath()
