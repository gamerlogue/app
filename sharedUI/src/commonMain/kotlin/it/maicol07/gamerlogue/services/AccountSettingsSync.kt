package it.maicol07.gamerlogue.services

import co.touchlab.kermit.Logger
import com.russhwolf.settings.ObservableSettings
import it.maicol07.gamerlogue.auth.AuthTokenProvider
import it.maicol07.gamerlogue.core.IMPORT_PLATFORM_KEY
import it.maicol07.gamerlogue.ui.views.settings.utils.SettingsKeys
import it.maicol07.spraypaintkt.JsonApiException
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.io.IOException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.koin.core.annotation.Single
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** A shared setting on the wire; [value] is JSON as text, null for a deleted one. */
@Serializable
data class AccountSetting(val key: String, val value: String?)

/** The [settings] changed since the revision asked for, and the account's current [revision]. */
@Serializable
data class AccountSettings(val revision: Long, val settings: List<AccountSetting>)

/** The account's shared settings on the server. */
interface AccountSettingsRemote {
    suspend fun settingsSince(revision: Long): AccountSettings

    /** Writes [settings] over [revision] and returns the new one; null when another device wrote in between. */
    suspend fun writeSettings(revision: Long, settings: List<AccountSetting>): Long?
}

/**
 * Shares the preferences, the options of the linked services and their sync state among the user's devices, through
 * the account. What belongs to one device stays there: appearance, server, backup, history and the store sign-ins.
 *
 * Each key merges three-way ([mergeJson]) against its value at the last exchange. The baselines of a service go with
 * its flags, or a device just signed in to it would start from nothing. Both take part only while the service is
 * connected here, so disconnecting it leaves the other devices alone, and only on the store account the shared state
 * belongs to: connecting another one takes the state over, and the devices still on the old one stop sharing it.
 */
@Single
@Suppress("LongParameterList", "UnusedParameter")
class AccountSettingsSync(
    private val settings: ObservableSettings,
    private val storage: SyncStorage,
    private val auth: AuthTokenProvider,
    private val remote: AccountSettingsRemote,
    // Injected only so their documents are open, like in the backup.
    trackerSync: TrackerSync,
    wishlistSyncState: WishlistSyncState,
    reviewSyncState: ReviewSyncState,
    matchMemory: MatchMemory,
) {
    /** [values]: the server's at [revision]; [accounts]: the store account each service took part with. */
    @Serializable
    private data class State(
        val user: String? = null,
        val revision: Long = 0,
        val values: Map<String, JsonElement> = emptyMap(),
        val accounts: Map<ExternalService, String> = emptyMap(),
    )

    private enum class Link { FOLLOW, ADOPT, TAKE_OVER }

    private val store = storage.dataStore(DOCUMENT, State.serializer(), State())
    private val mutex = Mutex()

    /** Emits when settings of another device were written here. */
    val applied: SharedFlow<Unit>
        field = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    /** Exchanges the changes at the start, soon after one here and every [PULL_INTERVAL], until cancelled. */
    @OptIn(FlowPreview::class)
    suspend fun watch() {
        // A failed request on the web isn't an IOException, and no service syncs there.
        if (!isServiceSyncSupported) return
        coroutineScope {
            val changed = Channel<Unit>(Channel.CONFLATED)
            launch {
                SHARED_DOCUMENTS.map { storage.documents.getValue(it).changes.drop(1) }.merge()
                    .debounce(CHANGE_DELAY)
                    .catch { Logger.e(it) { "Unreadable sync state" } }
                    .collect { changed.send(Unit) }
            }
            launch {
                // ponytail: compared every few seconds, since settings can only be observed one typed key at a time.
                var last = localSettings()
                while (true) {
                    delay(CHANGE_DELAY)
                    val now = localSettings()
                    if (now != last) changed.send(Unit)
                    last = now
                }
            }
            while (true) {
                sync()
                withTimeoutOrNull(PULL_INTERVAL) { changed.receive() }
            }
        }
    }

    /** Exchanges the changes now. Best effort: a failure is logged, and the next exchange catches up. */
    suspend fun sync() {
        if (!isServiceSyncSupported) return
        val user = auth.session.value.userId ?: return
        if (!settings.getBoolean(SettingsKeys.SHARE_SETTINGS.name, true)) return
        try {
            val done = withTimeoutOrNull(TIMEOUT) {
                mutex.withLock { (1..MAX_ATTEMPTS).any { exchange(user) } }
            }
            if (done != true) Logger.w { "Account settings not exchanged" }
        } catch (error: JsonApiException) {
            Logger.w(error) { "Account settings not exchanged" } // Also a server without the endpoint (404).
        } catch (error: IOException) {
            Logger.w(error) { "Account settings not exchanged" }
        } catch (error: IllegalArgumentException) { // SerializationException: written by a newer version.
            Logger.w(error) { "Unreadable account settings" }
        }
    }

    /** One pull and push; false when another device wrote in between. */
    private suspend fun exchange(user: String): Boolean {
        var state = stateOf(user)
        val changes = remote.settingsSince(state.revision)
        if (changes.revision < state.revision) { // Another server, or one restored from a backup: from the start.
            store.updateData { state.copy(revision = 0, values = emptyMap()) }
            return false
        }
        val server = state.values.toMutableMap()
        changes.settings.forEach { (key, value) ->
            if (value == null) server.remove(key) else server[key] = Json.parseToJsonElement(value)
        }

        val accounts = connectedAccounts()
        val links = links(accounts, state.accounts, server)
        val keys = SHARED_KEYS.filter { it.service == null || it.service in links }

        val pulled = keys.filter { it.service == null || links[it.service] != Link.TAKE_OVER }.map { key ->
            val base = state.values[key.name].takeIf { links[key.service] != Link.ADOPT }
            apply(key, base, server[key.name])
        }
        if (true in pulled) applied.tryEmit(Unit)
        // A takeover counts once written: refused by the server, it's tried again.
        val settled = accounts.filterKeys { links[it] != Link.TAKE_OVER }
        state = state.copy(revision = changes.revision, values = server, accounts = settled)
        store.updateData { state }

        val local = keys.associate { it.name to read(it) } +
            links.keys.associate { accountKey(it) to JsonPrimitive(accounts.getValue(it)) }
        if (!push(state, local.filter { (key, value) -> value != server[key] })) return false
        store.updateData { it.copy(accounts = accounts) }
        return true
    }

    /** The state of [user], starting anew when someone else was signed in. */
    private suspend fun stateOf(user: String): State {
        val stored = store.data.first()
        if (stored.user == user) return stored
        if (stored.user != null) forgetBaselines()
        return State(user)
    }

    /** How each connected service takes part, given the [known] accounts it already did with; missing if it doesn't. */
    private fun links(
        accounts: Map<ExternalService, String>,
        known: Map<ExternalService, String>,
        server: Map<String, JsonElement>,
    ): Map<ExternalService, Link> = accounts.mapNotNull { (service, account) ->
        val shared = server[accountKey(service)]?.jsonPrimitive?.content
        val same = shared == null || shared == account
        val link = when {
            known[service] != account -> if (same) Link.ADOPT else Link.TAKE_OVER
            same -> Link.FOLLOW
            else -> null // Another device took the service over with another account.
        }
        link?.let { service to it }
    }.toMap()

    private suspend fun push(from: State, changes: Map<String, JsonElement?>): Boolean {
        var state = from
        batches(changes.map { (key, value) -> AccountSetting(key, value?.toString()) }).forEach { batch ->
            val revision = remote.writeSettings(state.revision, batch) ?: return false
            val sent = batch.associate { it.key to changes[it.key] }
            state = state.copy(
                revision = revision,
                values = state.values - sent.keys + sent.mapNotNull { (key, value) -> value?.let { key to it } },
            )
            store.updateData { state }
        }
        return true
    }

    /** Brings [remote] into [key]; true if it changed. */
    private suspend fun apply(key: SharedKey, base: JsonElement?, remote: JsonElement?): Boolean {
        val local = read(key)
        val value = mergeJson(base, local, remote)
        when {
            value == local -> return false
            // Merged again inside the write: a sync may have recorded its baseline meanwhile.
            key.document != null -> storage.documents.getValue(key.document).update { document ->
                val others = document.jsonObject - key.entry
                val merged = mergeJson(base, document.jsonObject[key.entry], remote)
                JsonObject(if (merged == null) others else others + (key.entry to merged))
            }
            value == null -> settings.remove(key.name)
            else -> settings.writeValue(key.name, value.jsonPrimitive)
        }
        return true
    }

    private suspend fun read(key: SharedKey): JsonElement? =
        if (key.document == null) {
            readSetting(key.name)
        } else {
            storage.documents.getValue(key.document).read().jsonObject[key.entry]
        }

    /** As a string whatever its type: the desktop only has strings, and would never agree with Android's. */
    private fun readSetting(key: String): JsonPrimitive? = settings.readValue(key)?.let { JsonPrimitive(it.content) }

    /** What makes [watch] exchange when it changes: the settings shared, sharing itself and the connected accounts. */
    private fun localSettings() =
        (SHARED_KEYS.filter { it.document == null }.map { it.name } + SettingsKeys.SHARE_SETTINGS.name)
            .associateWith(::readSetting) to connectedAccounts()

    /** The username on each service connected here; one whose profile isn't known yet waits for it. */
    private fun connectedAccounts(): Map<ExternalService, String> = ExternalService.entries
        .filter { settings.getBoolean(it.settingsKey(SyncCoordinator.CONNECTED), false) }
        .mapNotNull { service ->
            settings.getStringOrNull(service.settingsKey("profile"))
                ?.let { json.decodeFromString(ServiceProfile.serializer(), it).username }
                ?.takeIf { it.isNotBlank() }
                ?.let { service to it }
        }.toMap()

    /** Another user signed in: the baselines compare the services with the library of the one before. */
    private suspend fun forgetBaselines() =
        BASELINES.forEach { storage.documents.getValue(it).update { JsonObject(emptyMap()) } }

    /** A key of the account: a setting, or the [entry] (a service) of a sync state [document]. */
    private class SharedKey(
        val name: String,
        val service: ExternalService?,
        val document: String? = null,
        val entry: String = "",
    )

    companion object {
        /** The exchange's own state, which belongs to this device: never shared nor backed up. */
        const val DOCUMENT = "account-settings"

        private const val PICKS = "match-picks"
        private val BASELINES = listOf("library-sync", "completion-sync", "wishlist-sync", "wishlist-placed", "review-sync")
        private val SHARED_DOCUMENTS = BASELINES + PICKS

        private val SERVICE_SETTINGS = listOf(
            SyncCoordinator.LIBRARY_SYNC,
            SyncCoordinator.WISHLIST_SYNC,
            SyncCoordinator.REVIEW_SYNC,
            SyncRunner.THUMBS_UP_KEY,
            ReviewTranslations.LANGUAGE_KEY,
            IMPORT_PLATFORM_KEY,
            ServiceConnector.HANDLE_KEY,
        )

        private val GENERAL_SETTINGS = listOf(
            SettingsKeys.CALENDAR_BACKLOG_ONLY,
            SettingsKeys.ADVANCED_FILTERS,
            SettingsKeys.RATING_SCALE,
            SettingsKeys.REVIEW_MODE,
            SettingsKeys.WISHLIST_PLATFORMS,
            SettingsKeys.TIME_TO_BEAT_SOURCE,
            SettingsKeys.LAST_WRAPPED_YEAR,
            SettingsKeys.OWNED_IMPORT_STATUS,
            SettingsKeys.RECENTLY_PLAYED_DAYS,
            SettingsKeys.SECTION_WEIGHTS,
            SettingsKeys.EQUAL_SECTION_WEIGHTS,
        ).map { it.name } + SyncCoordinator.PERIOD_KEY

        private val SHARED_KEYS = GENERAL_SETTINGS.map { SharedKey(it, service = null) } +
            ExternalService.entries.flatMap { service ->
                SERVICE_SETTINGS.map { SharedKey(service.settingsKey(it), service) } +
                    BASELINES.map { SharedKey("$it/${service.name}", service, it, service.name) } +
                    // The uids are the store's, not the account's: shared whether the service is connected or not.
                    SharedKey("$PICKS/${service.name}", service = null, PICKS, service.name)
            }

        private val json = Json { ignoreUnknownKeys = true }

        private val CHANGE_DELAY = 10.seconds
        private val PULL_INTERVAL = 15.minutes
        private val TIMEOUT = 1.minutes
        private const val MAX_ATTEMPTS = 3
        private const val MAX_BATCH_CHARS = 1_000_000

        private fun accountKey(service: ExternalService) = service.settingsKey("account")

        /** [settings] in requests of about [MAX_BATCH_CHARS]: a first exchange carries every baseline. */
        private fun batches(settings: List<AccountSetting>): List<List<AccountSetting>> {
            val batches = mutableListOf(mutableListOf<AccountSetting>())
            var size = 0
            settings.forEach { setting ->
                val length = setting.value?.length ?: 0
                if (size > 0 && size + length > MAX_BATCH_CHARS) {
                    batches += mutableListOf<AccountSetting>()
                    size = 0
                }
                batches.last() += setting
                size += length
            }
            return batches.filter { it.isNotEmpty() }
        }
    }
}
