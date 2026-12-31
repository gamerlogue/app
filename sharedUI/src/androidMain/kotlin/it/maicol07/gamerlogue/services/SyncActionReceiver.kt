package it.maicol07.gamerlogue.services

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import it.maicol07.gamerlogue.di.startKoinIfNeeded
import org.koin.mp.KoinPlatform

/** The buttons of the progress notification ([SyncNotifications]). */
class SyncActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        startKoinIfNeeded(context.applicationContext)
        val coordinator = KoinPlatform.getKoin().get<SyncCoordinator>()
        val queue = coordinator.queue.value
        when {
            // Left behind by a process that died mid-sync.
            queue.isEmpty -> SyncNotifications(context).finished()
            intent.action == ACTION_CANCEL_ALL -> coordinator.cancelAll()
            // The notification may lag behind the queue: never cancel a sync it wasn't showing.
            intent.action == ACTION_CANCEL && intent.getStringExtra(EXTRA_SYNC) == queue.current?.id ->
                coordinator.cancelCurrent()
        }
    }

    companion object {
        private const val ACTION_CANCEL = "it.maicol07.gamerlogue.SYNC_CANCEL"
        private const val ACTION_CANCEL_ALL = "it.maicol07.gamerlogue.SYNC_CANCEL_ALL"
        private const val EXTRA_SYNC = "sync"

        /** Stops [sync] alone; the next one in the queue starts. */
        fun cancelIntent(context: Context, sync: DueSync): PendingIntent =
            broadcast(context, Intent(ACTION_CANCEL).putExtra(EXTRA_SYNC, sync.id))

        fun cancelAllIntent(context: Context): PendingIntent = broadcast(context, Intent(ACTION_CANCEL_ALL))

        private fun broadcast(context: Context, intent: Intent): PendingIntent = PendingIntent.getBroadcast(
            context,
            SyncNotifications.PROGRESS_ID,
            intent.setClass(context, SyncActionReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
