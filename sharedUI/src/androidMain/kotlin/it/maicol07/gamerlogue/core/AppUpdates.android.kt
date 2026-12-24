package it.maicol07.gamerlogue.core

import android.app.Activity
import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import androidx.core.net.toUri
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.model.AppUpdateType.IMMEDIATE
import com.google.android.play.core.install.model.UpdateAvailability
import com.google.android.play.core.ktx.requestAppUpdateInfo
import it.maicol07.gamerlogue.BuildConfig
import kotlinx.coroutines.suspendCancellableCoroutine
import org.koin.compose.koinInject
import kotlin.coroutines.resume

internal const val PLAY_STORE_PACKAGE = "com.android.vending"
private const val APK_MIME_TYPE = "application/vnd.android.package-archive"

/** Set by androidApp from its product flavor, whose APK is the one to download. */
private const val FLAVOR_METADATA = "it.maicol07.gamerlogue.FLAVOR"

@Composable
actual fun rememberAppUpdater(): AppUpdater? {
    val activity = LocalActivity.current ?: return null
    val releases = koinInject<GitHubReleases>()
    val preferences = koinInject<AppPreferences>()
    return remember(activity, releases, preferences) {
        if (activity.installer() == PLAY_STORE_PACKAGE) {
            PlayStoreUpdater(activity)
        } else {
            ApkUpdater(activity, releases) { preferences.updatePrereleases.value }
        }
    }
}

internal fun Context.installer(): String? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
    packageManager.getInstallSourceInfo(packageName).installingPackageName
} else {
    @Suppress("DEPRECATION")
    packageManager.getInstallerPackageName(packageName)
}

/** Google Play in-app updates, in the immediate flow: Play shows, installs and restarts the app by itself. */
private class PlayStoreUpdater(private val activity: Activity) : AppUpdater {
    private val manager = AppUpdateManagerFactory.create(activity)

    override suspend fun check(): AppUpdate? {
        val info = manager.requestAppUpdateInfo()
        if (info.updateAvailability() != UpdateAvailability.UPDATE_AVAILABLE || !info.isUpdateTypeAllowed(IMMEDIATE)) return null
        return AppUpdate(version = null, releases = emptyList(), promptsItself = true) {
            // An AppUpdateInfo starts a single flow, so the install asks for a fresh one.
            manager.startUpdateFlow(
                manager.requestAppUpdateInfo(),
                activity,
                AppUpdateOptions.defaultOptions(IMMEDIATE),
            )
        }
    }
}

/**
 * A sideloaded APK: the flavor's APK of the newest GitHub release, downloaded by the system download manager (with
 * its own progress notification) and handed to the package installer, which asks the user to confirm.
 */
private class ApkUpdater(
    activity: Activity,
    private val releases: GitHubReleases,
    private val prereleases: () -> Boolean,
) : AppUpdater {
    // The download outlives the screen that started it.
    private val context = activity.applicationContext

    override suspend fun check(): AppUpdate? {
        @Suppress("DEPRECATION") // The flags overload needs API 33.
        val flavor = context.packageManager.getApplicationInfo(context.packageName, PackageManager.GET_META_DATA)
            .metaData?.getString(FLAVOR_METADATA)
        return releases.newerRelease(
            BuildConfig.APP_VERSION,
            prereleases(),
            { it == "androidApp-$flavor-release.apk" },
            ::install,
        )
    }

    private suspend fun install(url: String) {
        val downloads = checkNotNull(context.getSystemService<DownloadManager>())
        val request = DownloadManager.Request(url.toUri())
            .setTitle("Gamerlogue")
            .setMimeType(APK_MIME_TYPE)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)
        val id = downloads.download(request)
        // Null when the download failed.
        val apk = checkNotNull(downloads.getUriForDownloadedFile(id)) { "The update download failed" }
        context.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(apk, APK_MIME_TYPE)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    /** Enqueues [request] and suspends until it ends, successfully or not; cancelling removes the download. */
    private suspend fun DownloadManager.download(request: DownloadManager.Request): Long =
        suspendCancellableCoroutine { continuation ->
            var id = -1L
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    if (intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1) != id) return
                    context.applicationContext.unregisterReceiver(this)
                    continuation.resume(id)
                }
            }
            // Registered first, so a download that ends right away is not missed. Exported: the system sends it.
            ContextCompat.registerReceiver(
                context,
                receiver,
                IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
                ContextCompat.RECEIVER_EXPORTED,
            )
            id = enqueue(request)
            continuation.invokeOnCancellation {
                context.unregisterReceiver(receiver)
                remove(id)
            }
        }
}
