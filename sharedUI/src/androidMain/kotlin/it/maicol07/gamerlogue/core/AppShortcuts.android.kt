package it.maicol07.gamerlogue.core

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.navigation3.runtime.NavKey
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.nav__calendar
import gamerlogue.sharedui.generated.resources.nav__library
import gamerlogue.sharedui.generated.resources.settings__service_sync_now
import it.maicol07.gamerlogue.ui.navigation.rootTree.RootNavTree
import org.jetbrains.compose.resources.getString

/** The sync-now shortcut's action: the activity starts a manual sync, then shows the key the intent carries. */
const val ACTION_SYNC_NOW = "it.maicol07.gamerlogue.SYNC_NOW"

// The fixed shortcuts rank first: when the launcher's limit is reached, pushing a game evicts the highest rank.
private const val GAME_RANK = 3

@Composable
actual fun AppShortcutsEffect() {
    val context = LocalContext.current.applicationContext
    LaunchedEffect(context) {
        listOfNotNull(
            shortcut(context, "library", getString(Res.string.nav__library), RootNavTree.Library, rank = 0),
            shortcut(context, "calendar", getString(Res.string.nav__calendar), RootNavTree.Calendar, rank = 1),
            shortcut(
                context,
                "sync",
                getString(Res.string.settings__service_sync_now),
                RootNavTree.SyncHistory,
                rank = 2,
                action = ACTION_SYNC_NOW,
            ),
        ).forEach { ShortcutManagerCompat.pushDynamicShortcut(context, it) }
    }
}

@Composable
actual fun GameShortcutEffect(game: RootNavTree.GameDetail) {
    val context = LocalContext.current.applicationContext
    LaunchedEffect(context, game) {
        val name = game.gameName ?: return@LaunchedEffect
        shortcut(context, "game.${game.gameId}", name, game, rank = GAME_RANK)
            ?.let { ShortcutManagerCompat.pushDynamicShortcut(context, it) }
    }
}

// ponytail: every shortcut shows the app icon; per-shortcut symbols (or a game's cover) need drawables or bitmaps.
@Suppress("LongParameterList")
private fun shortcut(
    context: Context,
    id: String,
    label: String,
    target: NavKey,
    rank: Int,
    action: String = Intent.ACTION_MAIN,
): ShortcutInfoCompat? {
    val intent = appIntent(context, target)?.setAction(action) ?: return null
    return ShortcutInfoCompat.Builder(context, id)
        .setShortLabel(label)
        .setIcon(IconCompat.createWithResource(context, context.applicationInfo.icon))
        .setIntent(intent)
        .setRank(rank)
        .build()
}
