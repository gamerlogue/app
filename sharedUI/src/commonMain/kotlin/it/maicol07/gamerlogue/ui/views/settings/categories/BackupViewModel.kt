package it.maicol07.gamerlogue.ui.views.settings.categories

import com.github.michaelbull.result.get
import it.maicol07.gamerlogue.core.ExceptionReporter
import it.maicol07.gamerlogue.core.StateViewModel
import it.maicol07.gamerlogue.core.safeRequest
import it.maicol07.gamerlogue.services.backup.BackupCodec
import it.maicol07.gamerlogue.services.backup.BackupDestination
import it.maicol07.gamerlogue.services.backup.BackupFile
import it.maicol07.gamerlogue.services.backup.BackupManager
import it.maicol07.gamerlogue.services.backup.BackupSchedule
import it.maicol07.gamerlogue.services.backup.BackupSection
import it.maicol07.gamerlogue.services.backup.InvalidBackupException
import it.maicol07.gamerlogue.services.backup.WrongPasswordException
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.koin.core.annotation.KoinViewModel
import kotlin.time.Clock

enum class RestoreResult { DONE, WRONG_PASSWORD, INVALID, FAILED }

/**
 * The backup screen: the sections to export (the same ones the automatic backup takes, so the choice is stored), the
 * automatic backup's folder and interval, and an import in two steps, since the sections and the need for a password
 * are known only once the file is read. Passwords stay in the screen, not in this state.
 */
@KoinViewModel
class BackupViewModel(
    private val backups: BackupManager,
    private val schedule: BackupSchedule,
    private val destination: BackupDestination,
    private val reporter: ExceptionReporter,
) : StateViewModel<BackupViewModel.UiState>(
    UiState(exportSections = schedule.sections, intervalHours = schedule.intervalHours)
) {
    data class UiState(
        val exportSections: Set<BackupSection>,
        val intervalHours: Int,
        val busy: Boolean = false,
        /** The backup picked for import, header read; null outside an import. */
        val pending: BackupFile? = null,
        val importSections: Set<BackupSection> = emptySet(),
    )

    /** The folder the automatic backup writes to, and how the last one went. */
    val folderName = destination.folderName
    val lastRun = schedule.lastRun

    fun toggleExportSection(section: BackupSection) {
        val sections = state.exportSections.toggled(section)
        schedule.sections = sections
        update { copy(exportSections = sections) }
    }

    fun setInterval(hours: Int) {
        schedule.intervalHours = hours
        update { copy(intervalHours = hours) }
    }

    /** Asks for the destination folder; false when the user cancelled. */
    suspend fun chooseFolder(): Boolean = busy { destination.choose() }

    fun forgetFolder() = destination.forget()

    /** Writes a backup into the folder now, as the automatic one would; false when it failed. */
    suspend fun backupNow(): Boolean = busy { schedule.run() }

    fun toggleImportSection(section: BackupSection) = update { copy(importSections = importSections.toggled(section)) }

    /**
     * Exports the chosen sections, encrypted with [password] if any, through [save]; false when cancelled or when
     * reading the account's sections failed (reported as any other request).
     */
    suspend fun export(password: String?, save: suspend (bytes: ByteArray, fileName: String) -> Boolean): Boolean =
        busy {
            val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
            val bytes = reporter.safeRequest { backups.export(state.exportSections, password) }.get()
                ?: return@busy false
            save(bytes, "${BackupDestination.FILE_PREFIX}$today${BackupDestination.FILE_SUFFIX}")
        }

    /**
     * Reads the header of the picked file [bytes] and offers its sections among [available]; false when it isn't a
     * backup this version can read.
     */
    fun pick(bytes: ByteArray, available: Set<BackupSection>): Boolean {
        val file = try {
            BackupCodec.read(bytes)
        } catch (_: InvalidBackupException) {
            return false
        }
        update { copy(pending = file, importSections = file.knownSections.intersect(available)) }
        return true
    }

    /** Restores the chosen sections of the picked backup, opened with [password] if it is encrypted. */
    suspend fun restore(password: String?): RestoreResult = busy {
        val file = checkNotNull(state.pending) { "No backup picked" }
        val content = try {
            BackupCodec.open(file, password)
        } catch (_: WrongPasswordException) {
            return@busy RestoreResult.WRONG_PASSWORD
        }
        // The account's sections are written over the API, so a failure there is reported like any other request.
        val result = reporter.safeRequest {
            try {
                backups.restore(content, state.importSections)
                RestoreResult.DONE
            } catch (_: InvalidBackupException) {
                RestoreResult.INVALID
            }
        }.get() ?: RestoreResult.FAILED
        if (result == RestoreResult.DONE) cancelImport()
        result
    }

    fun cancelImport() = update { copy(pending = null, importSections = emptySet()) }

    private suspend fun <T> busy(block: suspend () -> T): T {
        update { copy(busy = true) }
        try {
            return block()
        } finally {
            update { copy(busy = false) }
        }
    }

    private fun <T> Set<T>.toggled(item: T) = if (item in this) this - item else this + item
}
