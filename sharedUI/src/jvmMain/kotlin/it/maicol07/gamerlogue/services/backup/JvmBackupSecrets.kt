package it.maicol07.gamerlogue.services.backup

import co.touchlab.kermit.Logger
import com.github.javakeyring.BackendNotSupportedException
import com.github.javakeyring.Keyring
import com.github.javakeyring.PasswordAccessException
import dev.nucleusframework.core.runtime.NucleusApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// The app id, so the dev build (`.dev`) keeps its own password.
private val KEYRING_DOMAIN = NucleusApp.appId

/**
 * The backup password in the OS credential store (Windows Credential Manager, macOS Keychain, Linux Secret Service),
 * like the session token. With no usable store the password is kept for this run only, as [SessionBackupSecrets]
 * does: writing it to the preferences file instead would leave it in the clear beside the backups it protects.
 */
class JvmBackupSecrets(private val account: String = "backup_password") : BackupSecrets {
    private val keyring: Keyring? = try {
        Keyring.create()
    } catch (e: BackendNotSupportedException) {
        Logger.w(e) { "No OS credential store available; the backup password will not survive a restart" }
        null
    }

    private val session = SessionBackupSecrets()

    override val persists: Boolean get() = keyring != null

    override suspend fun savePassword(password: String) {
        val keyring = keyring ?: return session.savePassword(password)
        withContext(Dispatchers.IO) {
            try {
                keyring.setPassword(KEYRING_DOMAIN, account, password)
            } catch (e: PasswordAccessException) {
                Logger.e(e) { "Could not store the backup password" }
            }
        }
    }

    override suspend fun readPassword(): String? {
        val keyring = keyring ?: return session.readPassword()
        return withContext(Dispatchers.IO) {
            try {
                keyring.getPassword(KEYRING_DOMAIN, account)
            } catch (e: PasswordAccessException) {
                // Thrown when the entry is simply absent, which is the normal case before one is set.
                Logger.v(e) { "No backup password in the OS credential store" }
                null
            }
        }
    }

    override suspend fun clearPassword() {
        val keyring = keyring ?: return session.clearPassword()
        withContext(Dispatchers.IO) {
            try {
                keyring.deletePassword(KEYRING_DOMAIN, account)
            } catch (e: PasswordAccessException) {
                Logger.w(e) { "Could not clear the backup password" }
            }
        }
    }
}
