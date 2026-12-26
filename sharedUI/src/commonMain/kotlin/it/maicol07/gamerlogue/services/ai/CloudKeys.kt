package it.maicol07.gamerlogue.services.ai

import it.maicol07.gamerlogue.services.backup.BackupSecrets

/** The user's keys for the online services, each in an entry of its own of the store the backup password is kept in. */
class CloudKeys(openEntry: (name: String) -> BackupSecrets) {
    private val entries = CloudProvider.entries.associateWith { openEntry("ai_key_${it.name.lowercase()}") }

    val persists: Boolean = entries.values.all { it.persists }

    suspend fun save(provider: CloudProvider, key: String) = entries.getValue(provider).savePassword(key)

    suspend fun read(provider: CloudProvider): String? = entries.getValue(provider).readPassword()

    suspend fun remove(provider: CloudProvider) = entries.getValue(provider).clearPassword()
}
