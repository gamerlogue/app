package it.maicol07.gamerlogue.ui.components

import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalUriHandler
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.common_ok
import gamerlogue.sharedui.generated.resources.install__android
import gamerlogue.sharedui.generated.resources.install__apk
import gamerlogue.sharedui.generated.resources.install__desktop
import gamerlogue.sharedui.generated.resources.install__download
import gamerlogue.sharedui.generated.resources.install__ios
import gamerlogue.sharedui.generated.resources.install__other_formats
import gamerlogue.sharedui.generated.resources.install__play_store
import gamerlogue.sharedui.generated.resources.install__pwa
import gamerlogue.sharedui.generated.resources.install__title
import gamerlogue.sharedui.generated.resources.updates__later
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.DownloadW500Rounded
import it.maicol07.gamerlogue.InstallableApp
import it.maicol07.gamerlogue.core.GitHubReleases
import it.maicol07.gamerlogue.core.OFFICIAL_SERVER_URL
import it.maicol07.gamerlogue.ui.components.layout.AppAlertDialog
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private const val PLAY_STORE_URL = "https://play.google.com/store/apps/details?id=it.maicol07.gamerlogue"

/** The site redirects each platform under it to the newest release's file. */
private const val DOWNLOAD_URL = "$OFFICIAL_SERVER_URL/download"

/** Every file of every release. Not /releases/latest: GitHub leaves pre-releases out of it. */
private const val RELEASES_URL = "https://github.com/${GitHubReleases.OWNER}/${GitHubReleases.REPO}/releases"

/**
 * Invites a web visitor to install [app]: Google Play or the APK on Android (and ChromeOS), the installers on the
 * desktop, and where there is no native build the steps to install the web app (Safari's on iOS, the browser menu's
 * elsewhere). Opening a link also closes it.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun InstallAppDialog(app: InstallableApp, onDismiss: () -> Unit) {
    val uriHandler = LocalUriHandler.current

    @Composable
    fun LinkButton(label: StringResource, url: String) = TextButton(
        onClick = {
            uriHandler.openUri(url)
            onDismiss()
        },
        shapes = ButtonDefaults.shapes(),
    ) { Text(stringResource(label)) }

    @Composable
    fun DismissButton(label: StringResource) =
        TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) { Text(stringResource(label)) }

    @Composable
    fun DesktopButtons(platform: String) {
        // The dialog lays its buttons out from the end: the first is the rightmost.
        LinkButton(Res.string.install__download, "$DOWNLOAD_URL/$platform")
        LinkButton(Res.string.install__other_formats, RELEASES_URL)
    }

    AppAlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            when (app) {
                InstallableApp.ANDROID -> {
                    LinkButton(Res.string.install__apk, "$DOWNLOAD_URL/android")
                    LinkButton(Res.string.install__play_store, PLAY_STORE_URL)
                }
                InstallableApp.WINDOWS -> DesktopButtons("windows")
                InstallableApp.MACOS -> DesktopButtons("macos")
                InstallableApp.LINUX -> DesktopButtons("linux")
                InstallableApp.IOS_PWA, InstallableApp.PWA -> DismissButton(Res.string.common_ok)
            }
        },
        dismissButton = {
            if (app != InstallableApp.IOS_PWA && app != InstallableApp.PWA) {
                DismissButton(Res.string.updates__later)
            }
        },
        icon = { Icon(Icons.DownloadW500Rounded, null) },
        title = { Text(stringResource(Res.string.install__title)) },
        text = {
            Text(
                stringResource(
                    when (app) {
                        InstallableApp.ANDROID -> Res.string.install__android
                        InstallableApp.WINDOWS, InstallableApp.MACOS, InstallableApp.LINUX -> Res.string.install__desktop
                        InstallableApp.IOS_PWA -> Res.string.install__ios
                        InstallableApp.PWA -> Res.string.install__pwa
                    }
                )
            )
        },
    )
}
