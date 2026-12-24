package it.maicol07.gamerlogue.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.common_ok
import gamerlogue.sharedui.generated.resources.settings__changelog
import gamerlogue.sharedui.generated.resources.updates__available
import gamerlogue.sharedui.generated.resources.updates__install
import gamerlogue.sharedui.generated.resources.updates__installing
import gamerlogue.sharedui.generated.resources.updates__later
import gamerlogue.sharedui.generated.resources.updates__version_title
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.CelebrationW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.SystemUpdateW500Rounded
import it.maicol07.gamerlogue.core.AppRelease
import it.maicol07.gamerlogue.core.AppUpdate
import it.maicol07.gamerlogue.core.ExceptionReporter
import it.maicol07.gamerlogue.core.safeRequest
import it.maicol07.gamerlogue.ui.components.layout.AppAlertDialog
import it.maicol07.gamerlogue.ui.components.social.HtmlContent
import it.maicol07.gamerlogue.ui.theme.Dimens
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/**
 * Asks whether to install [update], showing the notes of every release it brings; an update whose install asks by
 * itself (Google Play) starts right away instead. The dialog stays, and cannot be dismissed, while the install runs:
 * leaving would cancel the download. A failure goes to the global error sheet.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppUpdateDialog(update: AppUpdate, onDismiss: () -> Unit) {
    val reporter = koinInject<ExceptionReporter>()
    if (update.promptsItself) {
        val currentOnDismiss by rememberUpdatedState(onDismiss)
        LaunchedEffect(update) {
            reporter.safeRequest { update.install() }
            currentOnDismiss()
        }
        return
    }
    val scope = rememberCoroutineScope()
    var installing by remember(update) { mutableStateOf(false) }
    AppAlertDialog(
        onDismissRequest = { if (!installing) onDismiss() },
        confirmButton = {
            TextButton(
                onClick = {
                    installing = true
                    scope.launch {
                        reporter.safeRequest { update.install() }
                        installing = false
                        onDismiss()
                    }
                },
                enabled = !installing,
                shapes = ButtonDefaults.shapes(),
            ) { Text(stringResource(Res.string.updates__install)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !installing, shapes = ButtonDefaults.shapes()) {
                Text(stringResource(Res.string.updates__later))
            }
        },
        icon = { Icon(Icons.SystemUpdateW500Rounded, null) },
        title = {
            Text(
                update.version?.let { stringResource(Res.string.updates__version_title, it) }
                    ?: stringResource(Res.string.updates__available)
            )
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (installing) {
                    Text(stringResource(Res.string.updates__installing))
                    LinearWavyProgressIndicator(Modifier.fillMaxWidth().padding(vertical = Dimens.ScreenPadding))
                }
                update.releases.forEach { release ->
                    val notes = release.releaseNotes ?: return@forEach
                    // A single release is already named by the dialog's title.
                    if (update.releases.size > 1) {
                        Text(
                            release.tagName,
                            Modifier.padding(top = Dimens.ScreenPadding).semantics { heading() },
                            style = MaterialTheme.typography.titleLargeEmphasized,
                        )
                    }
                    HtmlContent(notes)
                }
            }
        },
    )
}

/** The notes of the [releases] installed since the last launch, newest first, each under its version. */
@Composable
fun WhatsNewDialog(releases: List<AppRelease>, onDismiss: () -> Unit) = AppAlertDialog(
    onDismissRequest = onDismiss,
    confirmButton = {
        TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) { Text(stringResource(Res.string.common_ok)) }
    },
    icon = { Icon(Icons.CelebrationW500Rounded, null) },
    title = { Text(stringResource(Res.string.settings__changelog)) },
    text = {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            releases.forEach { release ->
                if (releases.size > 1) {
                    Text(
                        stringResource(Res.string.updates__version_title, release.tagName),
                        Modifier.padding(vertical = Dimens.ScreenPadding),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                release.releaseNotes?.let { HtmlContent(it) }
            }
        }
    },
)
