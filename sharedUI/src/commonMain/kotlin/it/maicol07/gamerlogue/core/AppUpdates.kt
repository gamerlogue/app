package it.maicol07.gamerlogue.core

import androidx.compose.runtime.Composable
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeoutConfig
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.utils.io.ByteWriteChannel
import io.ktor.utils.io.copyAndClose
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * A release newer than the running app, ready to be installed. [version] and [releaseNotes] (Markdown) are null
 * where the store does not tell them. [promptsItself] when [install] already asks the user (Google Play's own
 * update screen), so the app must not ask first.
 */
class AppUpdate(
    val version: String?,
    val releaseNotes: String?,
    val promptsItself: Boolean,
    val install: suspend () -> Unit,
)

/** Finds and installs a newer release, from wherever this build was installed from. */
interface AppUpdater {
    /** The newer release, or null when the app is up to date. */
    suspend fun check(): AppUpdate?
}

/** This build's updater, or null where the app cannot update itself (the web is always current). */
@Composable
expect fun rememberAppUpdater(): AppUpdater?

/** The releases published on the app's GitHub repository, where the APKs and desktop installers are attached. */
class GitHubReleases(private val client: HttpClient) {
    /**
     * The most recent release, pre-releases included (the only kind published so far), when it is newer than
     * [currentVersion] and has an asset [isAsset] accepts, which [install] receives the download URL of.
     */
    suspend fun newerRelease(
        currentVersion: String,
        isAsset: (name: String) -> Boolean,
        install: suspend (assetUrl: String) -> Unit,
    ): AppUpdate? {
        val body = client.get(RELEASES_URL) { parameter("per_page", 1) }.bodyAsText()
        val release = json.decodeFromString<List<GitHubRelease>>(body).firstOrNull() ?: return null
        if (!isNewerVersion(release.tagName, currentVersion)) return null
        val url = release.assets.firstOrNull { isAsset(it.name) }?.downloadUrl ?: return null
        return AppUpdate(release.tagName, release.body?.takeIf(String::isNotBlank), promptsItself = false) {
            install(url)
        }
    }

    /** Streams the asset at [url] into [target], which it closes. */
    suspend fun download(url: String, target: ByteWriteChannel) {
        client.prepareGet(url) {
            // An installer takes longer than the client's API-sized request timeout.
            timeout { requestTimeoutMillis = HttpTimeoutConfig.INFINITE_TIMEOUT_MS }
        }.execute { it.bodyAsChannel().copyAndClose(target) }
    }

    @Serializable
    private data class GitHubRelease(
        @SerialName("tag_name") val tagName: String,
        val body: String? = null,
        val assets: List<Asset>,
    )

    @Serializable
    private data class Asset(val name: String, @SerialName("browser_download_url") val downloadUrl: String)

    private companion object {
        const val RELEASES_URL = "https://api.github.com/repos/gamerlogue/app/releases"
        val json = Json { ignoreUnknownKeys = true }
    }
}

/**
 * Compares major.minor.patch only, so a development build of a released version (`0.9.0-dev01+abc1234`) is not
 * offered that same release.
 */
internal fun isNewerVersion(candidate: String, current: String): Boolean {
    fun parts(version: String) =
        version.removePrefix("v").substringBefore('-').substringBefore('+').split('.').map { it.toIntOrNull() ?: 0 }
    val (a, b) = parts(candidate) to parts(current)
    val diff = a.zip(b).map { (x, y) -> x.compareTo(y) }.firstOrNull { it != 0 } ?: a.size.compareTo(b.size)
    return diff > 0
}
