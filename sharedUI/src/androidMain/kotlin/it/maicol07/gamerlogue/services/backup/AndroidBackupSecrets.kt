package it.maicol07.gamerlogue.services.backup

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import co.touchlab.kermit.Logger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlin.io.encoding.Base64

/**
 * The backup password wrapped by a key that never leaves the Android Keystore; only the ciphertext and its nonce sit
 * in a private preferences file, useless to anything that cannot ask the Keystore to unwrap them.
 *
 * The key asks for no user authentication on purpose: the backup worker runs with the screen locked.
 */
class AndroidBackupSecrets(
    context: Context,
    private val alias: String = "gamerlogue.backup.password",
    file: String = "backup_secrets",
) : BackupSecrets {
    private val prefs = context.applicationContext.getSharedPreferences(file, Context.MODE_PRIVATE)

    override val persists: Boolean = true

    override suspend fun savePassword(password: String): Unit = withContext(Dispatchers.IO) {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val wrapped = cipher.doFinal(password.encodeToByteArray())
        prefs.edit()
            .putString(NONCE, Base64.encode(cipher.iv))
            .putString(PASSWORD, Base64.encode(wrapped))
            .apply()
    }

    override suspend fun readPassword(): String? = withContext(Dispatchers.IO) {
        val nonce = prefs.getString(NONCE, null) ?: return@withContext null
        val wrapped = prefs.getString(PASSWORD, null) ?: return@withContext null
        try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(TAG_BITS, Base64.decode(nonce)))
            cipher.doFinal(Base64.decode(wrapped)).decodeToString()
        } catch (e: GeneralSecurityException) {
            // The Keystore key is gone (a restore onto another device, or the lock screen was removed): the password
            // cannot come back, so drop the leftovers and let the user set it again.
            Logger.w(e) { "The stored backup password could not be read" }
            clearStored()
            null
        }
    }

    override suspend fun clearPassword(): Unit = withContext(Dispatchers.IO) {
        clearStored()
        runCatching { KeyStore.getInstance(KEYSTORE).apply { load(null) }.deleteEntry(alias) }
            .onFailure { Logger.w(it) { "The backup password's key could not be deleted" } }
    }

    private fun clearStored() = prefs.edit().remove(NONCE).remove(PASSWORD).apply()

    private fun key(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (keyStore.getEntry(alias, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build()
        )
        return generator.generateKey()
    }

    private companion object {
        const val KEYSTORE = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val TAG_BITS = 128
        const val NONCE = "nonce"
        const val PASSWORD = "password"
    }
}
