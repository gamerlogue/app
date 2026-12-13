package it.maicol07.gamerlogue.services.backup

import co.touchlab.kermit.Logger
import com.russhwolf.settings.ExperimentalSettingsApi
import com.russhwolf.settings.ObservableSettings
import com.russhwolf.settings.coroutines.getIntFlow
import com.russhwolf.settings.coroutines.getLongFlow
import com.russhwolf.settings.coroutines.getStringOrNullFlow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Single
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours

/**
 * Keeps the automatic backup running on the platform's own timer, so it also happens with the app closed. Nothing to
 * do where only the app's own loop can run it (the desktop keeps the composition alive in the tray; the browser has
 * nowhere to write anyway).
 */
interface BackupScheduler {
    /** Runs a backup every [intervalHours], or stops the plan when it is 0. [needsNetwork] when a section is the account's. */
    fun plan(intervalHours: Int, needsNetwork: Boolean)
}

/** The intervals the settings offer, in hours: off, twice a day, daily, weekly, monthly. */
val BackupIntervals = listOf(0, 12, 24, 24 * 7, 24 * 30)

/**
 * The automatic backup: every [intervalHours] it writes the chosen [sections] into the folder
 * [BackupDestination] holds, keeping the newest [BackupDestination.KEEP] of them.
 *
 * It is encrypted whenever a password is set, which [BackupSecrets] reads back without asking the user — that is
 * the whole reason the password lives in the OS credential store rather than in a setting.
 */
@OptIn(ExperimentalSettingsApi::class)
@Single
class BackupSchedule(
    private val settings: ObservableSettings,
    private val backups: BackupManager,
    private val destination: BackupDestination,
    private val secrets: BackupSecrets,
) {
    /** 0 = off. */
    var intervalHours: Int
        get() = settings.getInt(INTERVAL_KEY, 0)
        set(value) = settings.putInt(INTERVAL_KEY, value)

    /** The sections every backup takes, the manual export included: one choice, so it survives a restart. */
    var sections: Set<BackupSection>
        get() = settings.getStringOrNull(SECTIONS_KEY)
            ?.split(SECTION_SEPARATOR)
            ?.mapNotNull { name -> BackupSection.entries.firstOrNull { it.name == name } }
            ?.toSet()
            ?: BackupSection.entries.filterNot { it.isAccount }.toSet()
        set(value) = settings.putString(SECTIONS_KEY, value.joinToString(SECTION_SEPARATOR) { it.name })

    val lastRun: Flow<BackupRun?> = combine(
        settings.getLongFlow(LAST_AT_KEY, 0L),
        settings.getStringOrNullFlow(LAST_ERROR_KEY),
    ) { at, error -> if (at == 0L && error == null) null else BackupRun(at.takeIf { it > 0L }, error) }

    /** The next run's time, null when the automatic backup is off or has never run. */
    val nextRunAt: Flow<Long?> = combine(
        settings.getLongFlow(LAST_AT_KEY, 0L),
        settings.getIntFlow(INTERVAL_KEY, 0),
    ) { at, hours -> if (hours <= 0 || at == 0L) null else at + hours.hours.inWholeMilliseconds }

    /**
     * For as long as the caller lives: keeps the platform's plan in step with the interval and takes a backup when
     * one is due, which also catches up a run the app was closed for.
     */
    suspend fun watch(scheduler: BackupScheduler) {
        settings.getIntFlow(INTERVAL_KEY, 0).map { it to sections.any(BackupSection::isAccount) }
            .collectLatest { (hours, needsNetwork) ->
                scheduler.plan(hours, needsNetwork)
                if (hours <= 0) return@collectLatest
                while (true) {
                    runIfDue()
                    delay(CHECK_EVERY)
                }
            }
    }

    /** Takes a backup when the interval has elapsed; false when it was not due or it failed. */
    suspend fun runIfDue(): Boolean {
        val hours = intervalHours
        if (hours <= 0 || !destination.hasFolder) return false
        val last = settings.getLong(LAST_AT_KEY, 0L)
        val now = Clock.System.now()
        if (last > 0L && now.toEpochMilliseconds() < last + hours.hours.inWholeMilliseconds) return false
        return run()
    }

    /**
     * Writes a backup into the folder now. A failure is recorded for the settings to show rather than reported as a
     * request: nobody asked for this run, so an error sheet over whatever the user is doing would be wrong.
     */
    @Suppress("TooGenericExceptionCaught") // Whatever fails, the next run must still be planned.
    suspend fun run(): Boolean {
        val now = Clock.System.now()
        return try {
            val bytes = backups.export(sections, secrets.readPassword())
            destination.write(backupFileName(now.toString()), bytes, BackupDestination.KEEP)
            settings.putLong(LAST_AT_KEY, now.toEpochMilliseconds())
            settings.remove(LAST_ERROR_KEY)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.e(e) { "The automatic backup failed" }
            settings.putString(LAST_ERROR_KEY, e.message ?: e::class.simpleName.orEmpty())
            false
        }
    }

    companion object {
        private const val INTERVAL_KEY = "backup.intervalHours"
        private const val SECTIONS_KEY = "backup.sections"

        /** This device's own record of the automatic backup, so the settings backup leaves them out. */
        const val LAST_AT_KEY = "backup.lastAt"
        const val LAST_ERROR_KEY = "backup.lastError"

        private const val SECTION_SEPARATOR = ","

        /** How often the app's own loop looks: short enough to catch up soon after a launch, idle in between. */
        private val CHECK_EVERY = 1.hours
    }
}

/** The last automatic backup: when it succeeded, and the error of the attempt after it, if any. */
data class BackupRun(val atEpochMillis: Long?, val error: String?)
