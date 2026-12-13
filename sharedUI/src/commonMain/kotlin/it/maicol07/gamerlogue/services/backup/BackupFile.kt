package it.maicol07.gamerlogue.services.backup

import dev.whyoleg.cryptography.BinarySize.Companion.bytes
import dev.whyoleg.cryptography.CryptographyProvider
import dev.whyoleg.cryptography.CryptographySystem
import dev.whyoleg.cryptography.algorithms.AES
import dev.whyoleg.cryptography.algorithms.PBKDF2
import dev.whyoleg.cryptography.algorithms.SHA256
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.io.encoding.Base64

/**
 * What a backup can hold; each section is chosen and restored on its own. [isAccount] sections live on the
 * Gamerlogue account rather than the device, so they need a signed-in user and travel over the API.
 */
enum class BackupSection(val isAccount: Boolean) {
    SETTINGS(isAccount = false),
    SYNC_STATE(isAccount = false),
    LIBRARY(isAccount = true),
    LISTS(isAccount = true),
}

/** The key derivation of an encrypted backup: PBKDF2-HMAC-SHA256 over [iterations], with the base64 [salt]. */
@Serializable
data class BackupEncryption(val iterations: Int, val salt: String)

/**
 * A backup file, all JSON: a header in clear ([sections], [encryption]) so the import can offer the sections before
 * asking for the password, and the [payload], the content of each section by name. Without [encryption] the payload
 * is that JSON object; with it, a base64 string: the object encrypted with AES-256-GCM (nonce first, tag last).
 */
@Serializable
data class BackupFile(
    @SerialName("format") val formatName: String,
    val version: Int,
    @SerialName("created_at") val createdAtEpochMillis: Long,
    /** Section names: a newer version's unknown ones are offered by no one and skipped. */
    val sections: Set<String>,
    val encryption: BackupEncryption?,
    val payload: JsonElement,
) {
    /** The [sections] this version knows. */
    val knownSections: Set<BackupSection> get() = BackupSection.entries.filter { it.name in sections }.toSet()
}

/** Not a Gamerlogue backup, or one written by a newer version. */
class InvalidBackupException(message: String, cause: Throwable? = null) : IllegalArgumentException(message, cause)

/** The password doesn't open the backup: wrong, or the file was altered (GCM can't tell the two apart). */
class WrongPasswordException(cause: Throwable) : IllegalArgumentException("Wrong password or damaged backup", cause)

/** Writes and reads [BackupFile]s. */
object BackupCodec {
    private const val FORMAT = "gamerlogue-backup"
    private const val VERSION = 1

    /** OWASP's 2023 figure for PBKDF2-HMAC-SHA256; stored in the file, so it can grow without breaking old ones. */
    private const val ITERATIONS = 600_000
    private const val SALT_BYTES = 16
    private val KEY_SIZE = 32.bytes

    private val json = Json { ignoreUnknownKeys = true }
    private val provider get() = CryptographyProvider.Default

    /** The file holding [content] (section → its JSON), encrypted with [password] when there is one. */
    suspend fun encode(content: Map<BackupSection, JsonElement>, password: String?, nowEpochMillis: Long): ByteArray {
        val payload = JsonObject(content.mapKeys { it.key.name })
        val file = if (password == null) {
            BackupFile(FORMAT, VERSION, nowEpochMillis, payload.keys, encryption = null, payload = payload)
        } else {
            val salt = CryptographySystem.getDefaultRandom().nextBytes(SALT_BYTES)
            val key = key(password, ITERATIONS, salt)
            val ciphertext = key.cipher().encrypt(json.encodeToString(JsonObject.serializer(), payload).encodeToByteArray())
            BackupFile(
                FORMAT,
                VERSION,
                nowEpochMillis,
                payload.keys,
                BackupEncryption(ITERATIONS, Base64.encode(salt)),
                JsonPrimitive(Base64.encode(ciphertext)),
            )
        }
        return json.encodeToString(BackupFile.serializer(), file).encodeToByteArray()
    }

    /** The header and still sealed payload of [bytes]. */
    fun read(bytes: ByteArray): BackupFile {
        val file = try {
            json.decodeFromString<BackupFile>(bytes.decodeToString())
        } catch (e: IllegalArgumentException) { // SerializationException included
            throw InvalidBackupException("Not a backup file", e)
        }
        if (file.formatName != FORMAT || file.version > VERSION) {
            throw InvalidBackupException("Unsupported backup: ${file.formatName} version ${file.version}")
        }
        return file
    }

    /** The content of [file] by section, opened with [password] if it is encrypted (then it is required). */
    suspend fun open(file: BackupFile, password: String?): Map<BackupSection, JsonElement> {
        val payload = file.encryption?.let { encryption ->
            requireNotNull(password) { "The backup is encrypted" }
            val key = key(password, encryption.iterations, Base64.decode(encryption.salt))
            val plaintext = decrypt(key, Base64.decode(file.payload.jsonPrimitive.content))
            json.parseToJsonElement(plaintext.decodeToString())
        } ?: file.payload
        return payload.jsonObject.mapNotNull { (name, content) ->
            // A section from a newer version is skipped, not an error: the others still restore.
            BackupSection.entries.firstOrNull { it.name == name }?.let { it to content }
        }.toMap()
    }

    /** Off the main thread: on the JDK the derivation blocks for most of a second. */
    private suspend fun key(password: String, iterations: Int, salt: ByteArray): AES.GCM.Key {
        val secret = withContext(Dispatchers.Default) {
            provider.get(PBKDF2)
                .secretDerivation(SHA256, iterations, KEY_SIZE, salt)
                .deriveSecretToByteArray(password.encodeToByteArray())
        }
        return provider.get(AES.GCM).keyDecoder().decodeFromByteArray(AES.Key.Format.RAW, secret)
    }

    /**
     * GCM rejects a wrong key with a provider failure that shares no common type (`AEADBadTagException` on the JDK,
     * the `OperationError` of WebCrypto, which reaches Kotlin/JS and Wasm as a bare `Throwable`): hence the broad
     * catch around this one call, letting cancellation and errors through.
     */
    @Suppress("TooGenericExceptionCaught")
    private suspend fun decrypt(key: AES.GCM.Key, ciphertext: ByteArray): ByteArray = try {
        key.cipher().decrypt(ciphertext)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Error) {
        throw e
    } catch (e: Throwable) {
        throw WrongPasswordException(e)
    }
}
