package it.maicol07.gamerlogue.services.backup

import at.released.igdbclient.IgdbClient
import at.released.igdbclient.IgdbEndpoint
import at.released.igdbclient.IgdbResult
import at.released.igdbclient.IgdbWebhookApi
import at.released.igdbclient.apicalypse.ApicalypseQuery
import at.released.igdbclient.error.IgdbHttpErrorResponse
import com.russhwolf.settings.MapSettings
import com.russhwolf.settings.ObservableSettings
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.maps.shouldNotContainKey
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.core.ExceptionReporter
import it.maicol07.gamerlogue.core.LibraryChanges
import it.maicol07.gamerlogue.data.ProfileApi
import it.maicol07.gamerlogue.services.ExternalService
import it.maicol07.gamerlogue.services.GameMatcher
import it.maicol07.gamerlogue.services.LibrarySync
import it.maicol07.gamerlogue.services.MatchMemory
import it.maicol07.gamerlogue.services.ReviewSyncState
import it.maicol07.gamerlogue.services.ReviewTranslations
import it.maicol07.gamerlogue.services.SyncCoordinator
import it.maicol07.gamerlogue.services.SyncHistory
import it.maicol07.gamerlogue.services.SyncStorage
import it.maicol07.gamerlogue.services.TrackerSync
import it.maicol07.gamerlogue.services.WishlistSyncState
import it.maicol07.gamerlogue.services.settingsKey
import it.maicol07.gamerlogue.services.testSyncStorage
import it.maicol07.gamerlogue.ui.defaultPreferences
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

private class NoIgdb : IgdbClient {
    override val webhookApi: IgdbWebhookApi get() = error("Not used")

    override suspend fun <T : Any> execute(
        endpoint: IgdbEndpoint<T>,
        query: ApicalypseQuery,
    ): IgdbResult<T, IgdbHttpErrorResponse> = error("Not used")
}

/** One device: its settings, sync state and the backup over them. */
private class Device(val settings: ObservableSettings = MapSettings(), val storage: SyncStorage = testSyncStorage()) {
    val matchMemory = MatchMemory(storage)
    val reviewTranslations = ReviewTranslations(settings, storage)
    val backups: BackupManager

    init {
        val reporter = ExceptionReporter()
        val matcher = GameMatcher(NoIgdb(), reporter, matchMemory)
        val wishlist = WishlistSyncState(storage)
        val librarySync = LibrarySync(matcher, reporter, LibraryChanges(), ProfileApi(), wishlist, defaultPreferences())
        backups = BackupManager(
            settings,
            storage,
            ServerBackup(ProfileApi()),
            TrackerSync(storage, matcher, librarySync),
            wishlist,
            ReviewSyncState(storage),
            reviewTranslations,
            matchMemory,
            SyncHistory(storage),
        )
    }
}

class BackupManagerTest : StringSpec({
    // The account's sections would need a backend: they are covered by ServerBackupTest.
    val all = BackupSection.entries.filterNot { it.isAccount }.toSet()

    "an encrypted backup restores settings and sync state on another device" {
        val source = Device()
        source.settings.putBoolean("IS_DARK_THEME", true)
        source.settings.putInt(SyncCoordinator.PERIOD_KEY, 12)
        source.matchMemory.remember(ExternalService.STEAM, mapOf("620" to 72))

        val bytes = source.backups.export(all, "secret")
        val target = Device()
        target.backups.restore(BackupCodec.open(BackupCodec.read(bytes), "secret"), all)

        target.settings.getBoolean("IS_DARK_THEME", false) shouldBe true
        target.settings.getInt(SyncCoordinator.PERIOD_KEY, 0) shouldBe 12
        target.matchMemory.picks(ExternalService.STEAM) shouldBe mapOf("620" to 72)
    }

    "a wrong password is refused" {
        val bytes = Device().backups.export(all, "secret")
        shouldThrow<WrongPasswordException> { BackupCodec.open(BackupCodec.read(bytes), "guess") }
    }

    "sessions, account cache and other apps' preferences stay out of the backup" {
        val source = Device()
        val connected = ExternalService.STEAM.settingsKey(SyncCoordinator.CONNECTED)
        source.settings.putBoolean(connected, true)
        source.settings.putString("user_data", "{}")
        source.settings.putString("some.other.app", "x")
        source.settings.putString("LANGUAGE", "it")

        val content = BackupCodec.open(BackupCodec.read(source.backups.export(all, null)), null)
        val exported = content.getValue(BackupSection.SETTINGS).jsonObject

        exported shouldNotContainKey connected
        exported shouldNotContainKey "user_data"
        exported shouldNotContainKey "some.other.app"
        exported["LANGUAGE"] shouldBe JsonPrimitive("it")
    }

    "string values from the desktop come back typed, handles stay text" {
        val handle = ExternalService.STASH.settingsKey("handle")
        val desktop = mapOf(
            "IS_DARK_THEME" to "true",
            SyncCoordinator.PERIOD_KEY to "24",
            handle to "12345",
        ).mapValues { JsonPrimitive(it.value) }
        val target = Device()

        target.backups.restore(mapOf(BackupSection.SETTINGS to JsonObject(desktop)), all)

        target.settings.getBoolean("IS_DARK_THEME", false) shouldBe true
        target.settings.getInt(SyncCoordinator.PERIOD_KEY, 0) shouldBe 24
        target.settings.getStringOrNull(handle) shouldBe "12345"
    }

    "a damaged sync document restores nothing" {
        val target = Device()
        val content = mapOf(
            BackupSection.SETTINGS to JsonObject(mapOf("LANGUAGE" to JsonPrimitive("it"))),
            BackupSection.SYNC_STATE to JsonObject(mapOf("match-picks" to JsonPrimitive("not a map"))),
        )

        shouldThrow<InvalidBackupException> { target.backups.restore(content, all) }
        target.settings.getStringOrNull("LANGUAGE") shouldBe null
    }
})
