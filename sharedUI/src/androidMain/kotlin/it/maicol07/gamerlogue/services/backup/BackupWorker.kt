package it.maicol07.gamerlogue.services.backup

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import it.maicol07.gamerlogue.di.startKoinIfNeeded
import org.koin.mp.KoinPlatform
import java.util.concurrent.TimeUnit

/**
 * Takes the automatic backup with the app closed. Always a success: [BackupSchedule.run] records its own failure and
 * the next period comes round anyway, where a retry would only pile up work on a folder that is still gone.
 */
class BackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        startKoinIfNeeded(applicationContext)
        KoinPlatform.getKoin().get<BackupSchedule>().runIfDue()
        return Result.success()
    }
}

/** The automatic backup as unique periodic work, so changing the interval replaces the plan instead of adding one. */
class WorkManagerBackupScheduler(context: Context) : BackupScheduler {
    private val workManager = WorkManager.getInstance(context.applicationContext)

    override fun plan(intervalHours: Int, needsNetwork: Boolean) {
        if (intervalHours <= 0) {
            workManager.cancelUniqueWork(WORK)
            return
        }
        val constraints = Constraints.Builder()
            .setRequiresBatteryNotLow(true)
            .setRequiredNetworkType(if (needsNetwork) NetworkType.CONNECTED else NetworkType.NOT_REQUIRED)
            .build()
        val request = PeriodicWorkRequestBuilder<BackupWorker>(intervalHours.toLong(), TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()
        workManager.enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.UPDATE, request)
    }
}

private const val WORK = "backup.periodic"
