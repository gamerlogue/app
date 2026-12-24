package it.maicol07.gamerlogue.core

import androidx.compose.runtime.Composable
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeoutConfig
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.utils.io.ByteWriteChannel
import io.ktor.utils.io.copyAndClose
import it.maicol07.gamerlogue.BuildConfig
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * A release newer than the running app, ready to be installed. [releases] are the ones it brings, newest first and
 * those skipped in between included; [version] is null and [releases] empty where the store does not tell them.
 * [promptsItself] when [install] already asks the user (Google Play's own
 * update screen), so the app must not ask first.
 */
class AppUpdate(
    val version: String?,
    val releases: List<AppRelease>,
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

/** A published release of the app: what the changelog lists and the updater picks the download from. */
@Serializable
data class AppRelease(
    @SerialName("tag_name") val tagName: String,
    @SerialName("body_html") val bodyHtml: String? = null,
    val prerelease: Boolean = false,
    @SerialName("published_at") val publishedAt: String? = null,
    val assets: List<ReleaseAsset> = emptyList(),
) {
    /** HTML, as GitHub renders it: the notes are written with raw HTML blocks a Markdown parser would show verbatim. */
    val releaseNotes: String? get() = bodyHtml?.takeIf(String::isNotBlank)

    /** True of the running build's own release, whose tag carries none of the development suffix. */
    val isCurrent: Boolean get() = versionParts(tagName) == versionParts(BuildConfig.APP_VERSION)

    /** True of the releases after [version] up to the running build's: what an update from [version] brought. */
    fun isInstalledSince(version: String): Boolean =
        isNewerVersion(tagName, version) && !isNewerVersion(tagName, BuildConfig.APP_VERSION)
}

@Serializable
data class ReleaseAsset(val name: String, @SerialName("browser_download_url") val downloadUrl: String)

/** The releases published on the app's GitHub repository, where the APKs and desktop installers are attached. */
class GitHubReleases(private val client: HttpClient) {
    /**
     * The latest releases, newest first; only the stable ones unless [prereleases]. Every release published so
     * far is a pre-release, so the stable-only channel stays empty until the first stable one.
     */
    suspend fun list(prereleases: Boolean): List<AppRelease> {
        val body = client.get(RELEASES_URL) {
            parameter("per_page", PageSize)
            // Asks GitHub for body_html next to the raw body, so the notes need no Markdown parsing here.
            header(HttpHeaders.Accept, "application/vnd.github.full+json")
        }.bodyAsText()
        return json.decodeFromString<List<AppRelease>>(body).filter { prereleases || !it.prerelease }
    }

    /**
     * The most recent release of the [prereleases] channel, when it is newer than [currentVersion] and has an
     * asset [isAsset] accepts, which [install] receives the download URL of.
     */
    suspend fun newerRelease(
        currentVersion: String,
        prereleases: Boolean,
        isAsset: (name: String) -> Boolean,
        install: suspend (assetUrl: String) -> Unit,
    ): AppUpdate? {
        val newer = list(prereleases).filter { isNewerVersion(it.tagName, currentVersion) }
        val release = newer.firstOrNull() ?: return null
        val url = release.assets.firstOrNull { isAsset(it.name) }?.downloadUrl ?: return null
        return AppUpdate(release.tagName, newer, promptsItself = false) { install(url) }
    }

    /**
     * The releases after [version] up to the running build's, newest first: what changed since [version]. Pre-releases
     * included, since the running build may be one.
     */
    suspend fun since(version: String): List<AppRelease> = list(prereleases = true).filter { it.isInstalledSince(version) }

    /** Streams the asset at [url] into [target], which it closes. */
    suspend fun download(url: String, target: ByteWriteChannel) {
        client.prepareGet(url) {
            // An installer takes longer than the client's API-sized request timeout.
            timeout { requestTimeoutMillis = HttpTimeoutConfig.INFINITE_TIMEOUT_MS }
        }.execute { it.bodyAsChannel().copyAndClose(target) }
    }

    companion object {
        /** The GitHub repository the releases, and their installers, are published to. */
        const val OWNER = "gamerlogue"
        const val REPO = "app"
        private const val RELEASES_URL = "https://api.github.com/repos/$OWNER/$REPO/releases"

        /** One call serves both the update check and a changelog long enough to read as a history. */
        private const val PageSize = 20
        private val json = Json { ignoreUnknownKeys = true }
    }
}

/** True for an untagged development build (`0.9.1-dev01+abc1234`), as opposed to a tagged release. */
internal fun isDevVersion(version: String): Boolean = "-dev" in version

/**
 * Compares major.minor.patch only, so a development build of a released version (`0.9.0-dev01+abc1234`) is not
 * offered that same release.
 */
internal fun isNewerVersion(candidate: String, current: String): Boolean {
    val (a, b) = versionParts(candidate) to versionParts(current)
    val diff = a.zip(b).map { (x, y) -> x.compareTo(y) }.firstOrNull { it != 0 } ?: a.size.compareTo(b.size)
    return diff > 0
}

private fun versionParts(version: String) =
    version.removePrefix("v").substringBefore('-').substringBefore('+').split('.').map { it.toIntOrNull() ?: 0 }
