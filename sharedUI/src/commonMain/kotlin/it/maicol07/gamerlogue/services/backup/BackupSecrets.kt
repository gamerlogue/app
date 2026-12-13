package it.maicol07.gamerlogue.services.backup

/**
 * Where the backup password lives so an unattended run can use it without asking.
 *
 * It is the OS credential store (the Android Keystore, the desktop keyring), never a settings value: a password in
 * the clear beside the backups it protects would protect nothing. Where there is none, it is kept for the session
 * only and [persists] says so, rather than silently writing it somewhere weaker.
 */
interface BackupSecrets {
    /** Whether a password set here outlives the app. */
    val persists: Boolean

    suspend fun savePassword(password: String)

    /** The stored password, null when none was set or the store would not give it back. */
    suspend fun readPassword(): String?

    suspend fun clearPassword()
}

/** Keeps the password for this run of the app only; what a platform with no credential store can offer. */
class SessionBackupSecrets : BackupSecrets {
    private var password: String? = null

    override val persists: Boolean = false

    override suspend fun savePassword(password: String) {
        this.password = password
    }

    override suspend fun readPassword(): String? = password

    override suspend fun clearPassword() {
        password = null
    }
}
