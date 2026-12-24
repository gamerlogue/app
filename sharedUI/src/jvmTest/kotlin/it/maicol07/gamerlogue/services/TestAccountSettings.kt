package it.maicol07.gamerlogue.services

import at.released.igdbclient.IgdbClient
import at.released.igdbclient.IgdbEndpoint
import at.released.igdbclient.IgdbResult
import at.released.igdbclient.IgdbWebhookApi
import at.released.igdbclient.apicalypse.ApicalypseQuery
import at.released.igdbclient.error.IgdbHttpErrorResponse
import com.russhwolf.settings.MapSettings
import com.russhwolf.settings.ObservableSettings
import it.maicol07.gamerlogue.auth.AuthTokenProvider
import it.maicol07.gamerlogue.core.ExceptionReporter
import it.maicol07.gamerlogue.core.LibraryChanges
import it.maicol07.gamerlogue.data.ProfileApi
import it.maicol07.gamerlogue.ui.defaultPreferences

/** The account settings of a server, those of [user], with its rules on revisions and deletions. */
class FakeAccountSettings : AccountSettingsRemote {
    private class Row(val value: String?, val revision: Long)

    private val accounts = mutableMapOf<String, MutableMap<String, Row>>()
    private val rows get() = accounts.getOrPut(user) { mutableMapOf() }
    private val revision get() = rows.values.maxOfOrNull { it.revision } ?: 0

    var user = "user"

    /** Runs once before the next write, as another device would. */
    var beforeWrite: (suspend () -> Unit)? = null
    var writes = 0

    fun reset() = accounts.clear()

    override suspend fun settingsSince(revision: Long) = AccountSettings(
        this.revision,
        rows.filterValues { it.revision > revision }.map { (key, row) -> AccountSetting(key, row.value) },
    )

    override suspend fun writeSettings(revision: Long, settings: List<AccountSetting>): Long? {
        beforeWrite?.let {
            beforeWrite = null
            it()
        }
        if (revision != this.revision) return null
        writes++
        settings.forEach { rows[it.key] = Row(it.value, revision + 1) }
        return revision + 1
    }
}

/** A session of [userId], signed out when null. */
class TestSession(userId: String?) : AuthTokenProvider() {
    private var persisted = session(userId)

    init {
        restore()
    }

    fun signIn(userId: String) {
        persisted = session(userId)
        restore()
    }

    private fun session(userId: String?) = PersistedSession(
        accessToken = userId?.let { "access" },
        refreshToken = userId?.let { "refresh" },
        userId = userId,
        accessExpiresAtEpochMillis = userId?.let { Long.MAX_VALUE },
        refreshExpiresAtEpochMillis = userId?.let { Long.MAX_VALUE },
    )

    override fun loadPersistedSession() = persisted
    override fun savePersistedSession(persisted: PersistedSession) = Unit
}

/** One device sharing its settings through [remote]. */
class TestDevice(
    remote: AccountSettingsRemote = FakeAccountSettings(),
    userId: String? = "user",
    val settings: ObservableSettings = MapSettings(),
) {
    val storage = testSyncStorage()
    val session = TestSession(userId)
    val picks = MatchMemory(storage)
    val wishlist = WishlistSyncState(storage)
    val tracker: TrackerSync
    val sync: AccountSettingsSync

    init {
        val reporter = ExceptionReporter()
        val matcher = GameMatcher(UnusedIgdb, reporter, picks)
        val library = LibrarySync(matcher, reporter, LibraryChanges(), ProfileApi(), wishlist, defaultPreferences())
        tracker = TrackerSync(storage, matcher, library)
        sync = AccountSettingsSync(
            settings,
            storage,
            session,
            remote,
            tracker,
            wishlist,
            ReviewSyncState(storage),
            picks,
        )
    }
}

/** For the tests about something else: nobody is signed in, so nothing is exchanged. */
fun signedOutAccountSettings(): AccountSettingsSync = TestDevice(userId = null).sync

private object UnusedIgdb : IgdbClient {
    override val webhookApi: IgdbWebhookApi get() = error("Not used")

    override suspend fun <T : Any> execute(
        endpoint: IgdbEndpoint<T>,
        query: ApicalypseQuery,
    ): IgdbResult<T, IgdbHttpErrorResponse> = error("Not used")
}
