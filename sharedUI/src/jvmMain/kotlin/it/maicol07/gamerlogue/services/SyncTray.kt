package it.maicol07.gamerlogue.services

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import at.released.igdbclient.model.Game
import co.touchlab.kermit.Logger
import dev.nucleusframework.application.NucleusApplicationScope
import dev.nucleusframework.tray.app.TrayApp
import dev.nucleusframework.tray.app.TrayWindowDismissMode
import dev.nucleusframework.tray.app.rememberTrayAppState
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.library__section_playing
import gamerlogue.sharedui.generated.resources.sync__tray_idle
import gamerlogue.sharedui.generated.resources.sync__tray_open
import gamerlogue.sharedui.generated.resources.sync__tray_quit
import gamerlogue.sharedui.generated.resources.sync__tray_sync_now
import gamerlogue.sharedui.generated.resources.sync__tray_syncing
import gamerlogue.sharedui.generated.resources.sync__tray_tooltip
import gamerlogue.sharedui.generated.resources.widget__playing_empty
import gamerlogue.sharedui.generated.resources.widget__signed_out
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.Icons
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.NewsstandW500Rounded
import io.github.kingsword09.symbolcraft.symbols.icons.materialsymbols.icons.SyncW500Rounded
import it.maicol07.gamerlogue.auth.AuthTokenProvider
import it.maicol07.gamerlogue.ui.components.layout.syncingLabel
import it.maicol07.gamerlogue.ui.navigation.rootTree.RootNavTree
import it.maicol07.gamerlogue.ui.theme.AppTheme
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.coroutines.cancellation.CancellationException

private val TRAY_POPUP_SIZE = DpSize(320.dp, 400.dp)
private const val TRAY_MAX_PLAYING = 5

/**
 * The tray icon and quick-access popup that keep Gamerlogue and its background syncs running even
 * when the main window is closed and unmounted. Uses Nucleus's AWT-free [TrayApp].
 */
@Composable
fun NucleusApplicationScope.SyncTray(
    icon: Painter,
    onOpen: () -> Unit,
    onOpenDestination: (NavKey) -> Unit,
    onQuit: () -> Unit,
) {
    val auth = koinInject<AuthTokenProvider>()
    val coordinator = koinInject<SyncCoordinator>()
    val widgetGames = koinInject<WidgetGames>()
    val scope = rememberCoroutineScope()

    val session by auth.session.collectAsState()
    val signedIn = session.isAuthenticated
    val running by coordinator.running.collectAsState()
    val queue by coordinator.queue.collectAsState()
    val bgRun by DesktopBackgroundWebHost.request.collectAsState()
    val syncing = running.isNotEmpty() || !queue.isEmpty || bgRun != null

    val openLabel = stringResource(Res.string.sync__tray_open)
    val syncNowLabel = stringResource(Res.string.sync__tray_sync_now)
    val quitLabel = stringResource(Res.string.sync__tray_quit)
    val tooltip = when {
        queue.current != null -> stringResource(Res.string.sync__tray_tooltip, syncingLabel(emptySet(), queue))
        syncing -> stringResource(Res.string.sync__tray_syncing)
        else -> "Gamerlogue"
    }

    val triggerSync = {
        if (signedIn && !syncing) {
            scope.launch { coordinator.runDue(SyncTrigger.MANUAL, wishlist = true) }
        }
    }

    val trayState = rememberTrayAppState(
        initialWindowSize = TRAY_POPUP_SIZE,
        initialDismissMode = TrayWindowDismissMode.AUTO,
    )
    val popupVisible by trayState.isVisible.collectAsState()
    var playing by remember { mutableStateOf<List<Game>>(emptyList()) }

    LaunchedEffect(popupVisible, signedIn) {
        if (!popupVisible || !signedIn) return@LaunchedEffect
        playing = try {
            widgetGames.playing().orEmpty().take(TRAY_MAX_PLAYING)
        } catch (e: CancellationException) {
            throw e
        } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
            Logger.w(e) { "Tray playing list fetch failed" }
            playing
        }
    }

    TrayApp(
        icon = icon,
        tooltip = tooltip,
        state = trayState,
        menu = {
            Item(openLabel) { onOpen() }
            if (signedIn) {
                Item(syncNowLabel, isEnabled = !syncing) { triggerSync() }
            }
            Divider()
            Item(quitLabel) { onQuit() }
        },
    ) {
        AppTheme {
            TrayPopupContent(
                signedIn = signedIn,
                syncing = syncing,
                syncStatus = if (syncing) syncingLabel(running, queue) else stringResource(Res.string.sync__tray_idle),
                playing = playing,
                onOpen = {
                    trayState.hide()
                    onOpen()
                },
                onSyncNow = triggerSync,
                onOpenGame = { game ->
                    trayState.hide()
                    onOpenDestination(RootNavTree.GameDetail(game.id.toInt(), game.cover?.image_id, game.name))
                },
                onQuit = {
                    trayState.hide()
                    onQuit()
                },
            )
        }
    }
}

@Composable
private fun TrayPopupContent(
    signedIn: Boolean,
    syncing: Boolean,
    syncStatus: String,
    playing: List<Game>,
    onOpen: () -> Unit,
    onSyncNow: () -> Unit,
    onOpenGame: (Game) -> Unit,
    onQuit: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Gamerlogue", style = MaterialTheme.typography.titleMedium)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (syncing) {
                        Icon(
                            Icons.SyncW500Rounded,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Text(
                        text = syncStatus,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (syncing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(onClick = onOpen, modifier = Modifier.weight(1f)) {
                    Text(stringResource(Res.string.sync__tray_open), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (signedIn) {
                    OutlinedButton(onClick = onSyncNow, enabled = !syncing) {
                        Text(stringResource(Res.string.sync__tray_sync_now), maxLines = 1)
                    }
                }
            }

            HorizontalDivider()

            Text(
                text = stringResource(Res.string.library__section_playing),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            BoxOrList(
                signedIn = signedIn,
                playing = playing,
                onOpenGame = onOpenGame,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onQuit) {
                    Text(stringResource(Res.string.sync__tray_quit))
                }
            }
        }
    }
}

@Composable
private fun BoxOrList(
    signedIn: Boolean,
    playing: List<Game>,
    onOpenGame: (Game) -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        !signedIn -> Text(
            text = stringResource(Res.string.widget__signed_out),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier.padding(vertical = 8.dp),
        )
        playing.isEmpty() -> Text(
            text = stringResource(Res.string.widget__playing_empty),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier.padding(vertical = 8.dp),
        )
        else -> LazyColumn(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            items(playing, key = { it.id }) { game ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenGame(game) }
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        Icons.NewsstandW500Rounded,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = game.name,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            item { Spacer(Modifier.height(4.dp)) }
        }
    }
}
