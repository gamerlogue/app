package it.maicol07.gamerlogue.services

import android.app.Notification
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.toPath
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withTranslation
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.sync__cancel
import gamerlogue.sharedui.generated.resources.sync__cancel_all
import gamerlogue.sharedui.generated.resources.sync__notification_channel
import gamerlogue.sharedui.generated.resources.sync__notification_progress
import it.maicol07.gamerlogue.core.NotificationChannel
import it.maicol07.gamerlogue.core.canPostNotifications
import it.maicol07.gamerlogue.core.createNotificationChannels
import it.maicol07.gamerlogue.core.openAppIntent
import it.maicol07.gamerlogue.ui.components.label
import it.maicol07.gamerlogue.ui.components.labelRes
import it.maicol07.gamerlogue.ui.navigation.rootTree.RootNavTree
import it.maicol07.gamerlogue.ui.theme.SeedColor
import it.maicol07.gamerlogue.ui.views.settings.categories.icon
import org.jetbrains.compose.resources.getString

/**
 * The progress of the background syncs, on the silent sync channel, while they run (a Live Update where the system
 * promotes it); it opens the sync history, and its buttons stop the syncs ([SyncActionReceiver]).
 */
class SyncNotifications(private val context: Context) {
    private val manager = NotificationManagerCompat.from(context)

    /** The notification while a run starts, before it knows its first service. */
    suspend fun starting(): Notification = builder(getString(Res.string.sync__notification_channel))
        .setProgress(0, 0, true)
        .build()

    /** The notification while [sync], the current one of [queue], runs. */
    suspend fun progress(sync: DueSync, queue: SyncQueue): Notification {
        val number = queue.done + 1
        val step = queue.step
        val builder = builder("${getString(sync.service.labelRes())} · ${getString(sync.kind.label)}")
            .setLargeIcon(sync.service.icon().onDisc())
            .setContentText(step?.let { it.text(getString(it.stage.labelRes)) })
            .setShortCriticalText(step?.shortCount() ?: "$number/${queue.total}")
            .setStyle(
                NotificationCompat.ProgressStyle()
                    .setProgressSegments(List(queue.total) { NotificationCompat.ProgressStyle.Segment(SEGMENT) })
                    .setProgress(((queue.done + (step?.fraction ?: 0f)) * SEGMENT).toInt()),
            )
            .addAction(0, getString(Res.string.sync__cancel), SyncActionReceiver.cancelIntent(context, sync))
        if (queue.total > 1) {
            val position = getString(Res.string.sync__notification_progress, number, queue.total)
            builder.setSubText("${getString(Res.string.sync__notification_channel)} $position")
        }
        if (queue.waiting.isNotEmpty()) {
            builder.addAction(0, getString(Res.string.sync__cancel_all), SyncActionReceiver.cancelAllIntent(context))
        }
        return builder.build()
    }

    private suspend fun SyncStep.text(label: String): String = when {
        total > 0 -> "$label ${getString(Res.string.sync__notification_progress, done, total)}"
        done > 0 -> "$label $done"
        else -> label
    }

    fun show(notification: Notification) {
        if (canPostNotifications(context)) manager.notify(PROGRESS_ID, notification)
    }

    /** The runs ended: the progress goes; what needs a look is [SyncAlerts]'. */
    fun finished() = manager.cancel(PROGRESS_ID)

    private suspend fun builder(title: String): NotificationCompat.Builder {
        createNotificationChannels(context)
        return NotificationCompat.Builder(context, NotificationChannel.SYNC.id)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle(title)
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setRequestPromotedOngoing(true)
            .setContentIntent(openAppIntent(context, RootNavTree.SyncHistory, PROGRESS_ID))
    }

    companion object {
        const val PROGRESS_ID = 4401

        /** The length of one sync on the progress bar. */
        private const val SEGMENT = 100
    }
}

/** "12/40" for the status bar chip, or "8%" when that's too long for it; null while the total isn't known. */
private fun SyncStep.shortCount(): String? = when {
    total <= 0 -> null
    "$done/$total".length <= CHIP_LENGTH -> "$done/$total"
    else -> "${done * PERCENT / total}%"
}

/** The icon in white on a disc of the app's color, readable on a light and a dark notification alike. */
private fun ImageVector.onDisc(): Bitmap {
    val bitmap = createBitmap(ICON_SIZE, ICON_SIZE)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = SeedColor.toArgb() }
    canvas.drawCircle(ICON_SIZE / 2f, ICON_SIZE / 2f, ICON_SIZE / 2f, paint)
    paint.color = android.graphics.Color.WHITE
    val glyph = ICON_SIZE * GLYPH_SHARE
    val margin = (ICON_SIZE - glyph) / 2
    canvas.withTranslation(margin, margin) {
        scale(glyph / viewportWidth, glyph / viewportHeight)
        drawPaths(root, paint)
    }
    return bitmap
}

// ponytail: ignores the groups' transforms, which no service icon has; apply them if one ever does.
private fun Canvas.drawPaths(group: VectorGroup, paint: Paint) {
    for (node in group) {
        when (node) {
            is VectorGroup -> drawPaths(node, paint)
            is VectorPath -> drawPath(
                node.pathData.toPath().apply { fillType = node.pathFillType }.asAndroidPath(),
                paint,
            )
        }
    }
}

private const val CHIP_LENGTH = 7
private const val PERCENT = 100
private const val ICON_SIZE = 192
private const val GLYPH_SHARE = 0.56f
