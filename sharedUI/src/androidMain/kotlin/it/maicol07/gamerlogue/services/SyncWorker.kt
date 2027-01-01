package it.maicol07.gamerlogue.services

import android.app.ActivityManager
import android.content.Context
import android.content.pm.ServiceInfo
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import co.touchlab.kermit.Logger
import it.maicol07.gamerlogue.auth.AuthTokenProvider
import it.maicol07.gamerlogue.di.startKoinIfNeeded
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.seconds
import kotlin.time.toJavaDuration

/**
 * Runs the background syncs due for its trigger, with the app open or closed. Started while the app is on screen,
 * it turns into a foreground service, so the process isn't frozen mid-sync when the user leaves; started in the
 * background (Android forbids a foreground service then), it's a plain job, which the system bounds to about ten
 * minutes. Nothing runs for a signed-out user.
 */
class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    private val notifications = SyncNotifications(context)

    override suspend fun doWork(): Result {
        startKoinIfNeeded(applicationContext)
        val koin = KoinPlatform.getKoin()
        awaitRunningState()
        if (!koin.get<AuthTokenProvider>().session.value.isAuthenticated) return Result.success()
        val trigger = inputData.getString(KEY_TRIGGER)?.let(SyncTrigger::valueOf) ?: SyncTrigger.PERIODIC
        val wishlist = inputData.getBoolean(KEY_WISHLIST, true)
        val service = inputData.getString(KEY_SERVICE)?.let(ExternalService::valueOf)
        val kind = inputData.getString(KEY_KIND)?.let(SyncKind::valueOf)
        val coordinator = koin.get<SyncCoordinator>()
        val runs = try {
            coroutineScope {
                val progress = launch { showProgress(coordinator) }
                // Joined, so that no late update brings the notification back.
                val runs = if (service != null && kind != null) {
                    coordinator.runOne(service, kind)
                } else {
                    coordinator.runDue(trigger, wishlist)
                }
                runs.also { progress.cancelAndJoin() }
            }
        } finally {
            notifications.finished()
        }
        koin.get<SyncAlerts>().finished(runs)
        return Result.success()
    }

    /** Keeps the notification on the current sync, until cancelled. */
    private suspend fun showProgress(coordinator: SyncCoordinator) {
        var first = true
        coordinator.queue.collect { queue ->
            val sync = queue.current ?: return@collect
            val notification = notifications.progress(sync, queue)
            if (first && appOnScreen()) keepAlive(notification) else notifications.show(notification)
            first = false
            // The system drops the updates of an app that sends too many; the queue keeps the latest meanwhile.
            delay(UPDATE_INTERVAL)
        }
    }

    // Asked for an expedited run before Android 12, which shows it as a foreground service.
    override suspend fun getForegroundInfo(): ForegroundInfo = foregroundInfo(notifications.starting())

    /** Becomes a foreground service, allowed only while the app is on screen; else stays a job, notified as usual. */
    // CancellationException is not an IllegalStateException, so no cancellation is swallowed here.
    @Suppress("SuspendFunSwallowedCancellation")
    private suspend fun keepAlive(notification: android.app.Notification) {
        try {
            setForeground(foregroundInfo(notification))
        } catch (error: IllegalStateException) {
            // ForegroundServiceStartNotAllowedException: the app left the screen in the meantime.
            Logger.w(error) { "Sync can't run as a foreground service" }
            notifications.show(notification)
        }
    }

    private fun foregroundInfo(notification: android.app.Notification) =
        ForegroundInfo(SyncNotifications.PROGRESS_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)

    /**
     * Waits for the system to hold the process. WorkManager starts a due work in a process still alive without waiting
     * for its system job: with the app off screen that process is cached, so a sync would lose the network and get
     * frozen halfway, its timeouts running out meanwhile. The job, once started, lifts the process out of that state.
     */
    private suspend fun awaitRunningState() {
        while (processImportance() >= ActivityManager.RunningAppProcessInfo.IMPORTANCE_CACHED) delay(UPDATE_INTERVAL)
    }

    private fun appOnScreen(): Boolean =
        processImportance() <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_VISIBLE

    private fun processImportance(): Int {
        val state = ActivityManager.RunningAppProcessInfo()
        ActivityManager.getMyMemoryState(state)
        return state.importance
    }

    companion object {
        const val KEY_TRIGGER = "trigger"
        const val KEY_WISHLIST = "wishlist"

        /** The one sync to run, with [KEY_KIND]; absent = the due ones. */
        const val KEY_SERVICE = "service"
        const val KEY_KIND = "kind"
        private val UPDATE_INTERVAL = 1.seconds
    }
}

/**
 * Fires [SyncCoordinator.PUSH_DELAY] after the last library change (each change puts it off again) and hands the push
 * to [SyncWorker]. A job of its own, so the wait survives the app leaving the screen, when its process gets frozen.
 */
class SyncTriggerWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val wishlist = inputData.getBoolean(SyncWorker.KEY_WISHLIST, false)
        wishlistDue = false
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setInputData(
                workDataOf(SyncWorker.KEY_TRIGGER to SyncTrigger.CHANGE.name, SyncWorker.KEY_WISHLIST to wishlist),
            )
            .build()
        // After a run still going, never in its place: replacing it would stop it mid-write.
        WorkManager.getInstance(applicationContext)
            .enqueueUniqueWork(PUSH_WORK, ExistingWorkPolicy.APPEND_OR_REPLACE, request)
        return Result.success()
    }
}

// Whether a change waiting to be pushed touched the wishlist: replacing the wait must not forget it.
// ponytail: lost if the process dies before the push, which then skips the wishlists until the next periodic sync.
@Volatile
private var wishlistDue = false

/**
 * Hands the background syncs to WorkManager, so they run with the app closed too: the periodic one as unique periodic
 * work (online, battery not low), a library change through [SyncTriggerWorker].
 */
class WorkManagerSyncScheduler(context: Context) : SyncScheduler {
    private val workManager = WorkManager.getInstance(context.applicationContext)

    override fun changed(wishlist: Boolean) {
        wishlistDue = wishlistDue || wishlist
        val request = OneTimeWorkRequestBuilder<SyncTriggerWorker>()
            .setInitialDelay(SyncCoordinator.PUSH_DELAY.toJavaDuration())
            .setInputData(workDataOf(SyncWorker.KEY_WISHLIST to wishlistDue))
            .build()
        workManager.enqueueUniqueWork(TRIGGER_WORK, ExistingWorkPolicy.REPLACE, request)
    }

    override fun runNow() {
        val data = workDataOf(SyncWorker.KEY_TRIGGER to SyncTrigger.MANUAL.name, SyncWorker.KEY_WISHLIST to true)
        // A second tap while one waits or runs adds nothing: it would sync the same again.
        workManager.enqueueUniqueWork(NOW_WORK, ExistingWorkPolicy.KEEP, nowRequest(data))
    }

    override fun runNow(service: ExternalService, kind: SyncKind) {
        val data = workDataOf(SyncWorker.KEY_SERVICE to service.name, SyncWorker.KEY_KIND to kind.name)
        // After the ones already left to the background, which may be of other services.
        workManager.enqueueUniqueWork(ONE_WORK, ExistingWorkPolicy.APPEND_OR_REPLACE, nowRequest(data))
    }

    private fun nowRequest(data: Data) = OneTimeWorkRequestBuilder<SyncWorker>()
        .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
        .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
        .setInputData(data)
        .build()

    // The wait's end while it waits; then 0 (already due) while the push waits for the network or its turn.
    override val pendingPushAt: Flow<Long?> = combine(
        workManager.getWorkInfosForUniqueWorkFlow(TRIGGER_WORK),
        workManager.getWorkInfosForUniqueWorkFlow(PUSH_WORK),
    ) { wait, push ->
        wait.firstOrNull { it.state == WorkInfo.State.ENQUEUED }?.nextScheduleTimeMillis
            ?: 0L.takeIf { push.any { work -> work.state == WorkInfo.State.ENQUEUED || work.state == WorkInfo.State.BLOCKED } }
    }

    // Long.MAX_VALUE: nothing planned (the work is running, or blocked).
    override val nextPeriodicAt: Flow<Long?> = workManager.getWorkInfosForUniqueWorkFlow(PERIODIC_WORK).map { infos ->
        infos.firstOrNull { !it.state.isFinished }?.nextScheduleTimeMillis?.takeIf { it != Long.MAX_VALUE }
    }

    override fun period(hours: Int) {
        if (hours <= 0) {
            workManager.cancelUniqueWork(PERIODIC_WORK)
            return
        }
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .build()
        val request = PeriodicWorkRequestBuilder<SyncWorker>(hours.toLong(), TimeUnit.HOURS)
            .setConstraints(constraints)
            .setInputData(
                workDataOf(SyncWorker.KEY_TRIGGER to SyncTrigger.PERIODIC.name, SyncWorker.KEY_WISHLIST to true),
            )
            .build()
        // UPDATE keeps the schedule of the work already there, so reopening the app doesn't push the next sync back.
        workManager.enqueueUniquePeriodicWork(PERIODIC_WORK, ExistingPeriodicWorkPolicy.UPDATE, request)
    }
}

private const val TRIGGER_WORK = "sync.change.wait"
private const val PUSH_WORK = "sync.change"
private const val PERIODIC_WORK = "sync.periodic"
private const val NOW_WORK = "sync.now"
private const val ONE_WORK = "sync.one"
