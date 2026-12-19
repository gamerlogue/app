package it.maicol07.gamerlogue.services

import dev.nucleusframework.core.runtime.NucleusApp
import okio.Path
import okio.Path.Companion.toPath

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

private fun env(name: String): Path? = System.getenv(name)?.takeIf { it.isNotBlank() }?.toPath()
