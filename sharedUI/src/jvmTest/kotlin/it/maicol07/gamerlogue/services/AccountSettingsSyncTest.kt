package it.maicol07.gamerlogue.services

import com.russhwolf.settings.PreferencesSettings
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.maps.shouldBeEmpty
import io.kotest.matchers.maps.shouldContainExactly
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.services.ExternalService.BACKLOGGD
import it.maicol07.gamerlogue.ui.views.library.GameLibraryStatus
import it.maicol07.gamerlogue.ui.views.settings.utils.SettingsKeys
import kotlinx.serialization.json.Json
import java.util.prefs.Preferences

private val flag = BACKLOGGD.settingsKey(SyncCoordinator.LIBRARY_SYNC)
private val scale = SettingsKeys.RATING_SCALE.name

private fun TestDevice.connect(account: String) {
    settings.putString(BACKLOGGD.settingsKey("profile"), """{"username": "$account"}""")
    settings.putBoolean(BACKLOGGD.settingsKey(SyncCoordinator.CONNECTED), true)
}

/** Like the disconnect of the linked services. */
private suspend fun TestDevice.disconnect() {
    listOf(SyncCoordinator.CONNECTED, "profile", SyncCoordinator.LIBRARY_SYNC)
        .forEach { settings.remove(BACKLOGGD.settingsKey(it)) }
    tracker.forget(BACKLOGGD)
}

class AccountSettingsSyncTest : StringSpec({
    val playing = SyncedGame("a", GameLibraryStatus.PLAYING)
    val done = SyncedGame("b", GameLibraryStatus.COMPLETED)

    "preferences, picks and deletions reach the other device" {
        val server = FakeAccountSettings()
        val phone = TestDevice(server)
        val desktop = TestDevice(server)
        phone.settings.putString(scale, "HUNDRED")
        phone.settings.putString(SettingsKeys.SERVER_URL.name, "https://phone.test")
        phone.picks.remember(BACKLOGGD, mapOf("uid" to 7))
        phone.sync.sync()
        desktop.sync.sync()

        desktop.settings.getStringOrNull(scale) shouldBe "HUNDRED"
        desktop.settings.hasKey(SettingsKeys.SERVER_URL.name) shouldBe false
        desktop.picks.picks(BACKLOGGD) shouldContainExactly mapOf("uid" to 7)

        desktop.settings.remove(scale)
        desktop.sync.sync()
        phone.sync.sync()
        phone.settings.hasKey(scale) shouldBe false
    }

    "typed settings and the desktop's strings agree, so nothing goes back and forth" {
        val node = Preferences.userRoot().node("gamerlogue-tests/account-settings")
        node.clear()
        val server = FakeAccountSettings()
        val phone = TestDevice(server)
        val desktop = TestDevice(server, settings = PreferencesSettings(node))
        phone.settings.putInt(SyncCoordinator.PERIOD_KEY, 12)
        phone.settings.putBoolean(SettingsKeys.CALENDAR_BACKLOG_ONLY.name, true)
        repeat(2) {
            phone.sync.sync()
            desktop.sync.sync()
        }
        desktop.settings.getInt(SyncCoordinator.PERIOD_KEY, 0) shouldBe 12
        server.writes shouldBe 1

        desktop.settings.putInt(SyncCoordinator.PERIOD_KEY, 24)
        desktop.sync.sync()
        phone.sync.sync()
        phone.settings.getInt(SyncCoordinator.PERIOD_KEY, 0) shouldBe 24
    }

    "a service brings its flags and baseline to a device only once connected there" {
        val server = FakeAccountSettings()
        val phone = TestDevice(server).apply { connect("me") }
        val desktop = TestDevice(server)
        phone.settings.putBoolean(flag, true)
        phone.tracker.record(BACKLOGGD, mapOf(1 to playing))
        phone.sync.sync()
        desktop.sync.sync()
        desktop.settings.hasKey(flag) shouldBe false
        desktop.tracker.base(BACKLOGGD).shouldBeEmpty()

        desktop.connect("me")
        desktop.sync.sync()
        desktop.settings.getBoolean(flag, false) shouldBe true
        desktop.tracker.base(BACKLOGGD) shouldContainExactly mapOf(1 to playing)
    }

    "disconnecting a service here changes nothing on the other device" {
        val server = FakeAccountSettings()
        val phone = TestDevice(server).apply { connect("me") }
        val desktop = TestDevice(server).apply { connect("me") }
        phone.settings.putBoolean(flag, true)
        phone.tracker.record(BACKLOGGD, mapOf(1 to playing))
        phone.sync.sync()
        desktop.sync.sync()

        phone.disconnect()
        phone.sync.sync()
        desktop.sync.sync()
        desktop.settings.getBoolean(flag, false) shouldBe true
        desktop.tracker.base(BACKLOGGD) shouldContainExactly mapOf(1 to playing)
    }

    "another store account never gets the baseline of the first" {
        val server = FakeAccountSettings()
        val phone = TestDevice(server).apply { connect("me") }
        val desktop = TestDevice(server).apply { connect("other") }
        phone.tracker.record(BACKLOGGD, mapOf(1 to playing))
        phone.sync.sync()
        desktop.tracker.record(BACKLOGGD, mapOf(2 to done))
        // Refused once, for the write of the phone in between: the takeover still goes through.
        server.beforeWrite = {
            phone.settings.putString(scale, "HUNDRED")
            phone.sync.sync()
        }
        desktop.sync.sync()
        val tablet = TestDevice(server).apply { connect("other") }
        tablet.sync.sync()
        phone.sync.sync()

        tablet.tracker.base(BACKLOGGD) shouldContainExactly mapOf(2 to done)
        desktop.tracker.base(BACKLOGGD) shouldContainExactly mapOf(2 to done)
        phone.tracker.base(BACKLOGGD) shouldContainExactly mapOf(1 to playing)
    }

    "a write in between is merged, game by game" {
        val server = FakeAccountSettings()
        val phone = TestDevice(server).apply { connect("me") }
        val desktop = TestDevice(server).apply { connect("me") }
        phone.tracker.record(BACKLOGGD, mapOf(1 to playing))
        desktop.tracker.record(BACKLOGGD, mapOf(2 to done))
        server.beforeWrite = { desktop.sync.sync() }
        phone.sync.sync()
        desktop.sync.sync()

        val both = mapOf(1 to playing, 2 to done)
        phone.tracker.base(BACKLOGGD) shouldContainExactly both
        desktop.tracker.base(BACKLOGGD) shouldContainExactly both
    }

    "another user starts without the baselines of the one before" {
        val server = FakeAccountSettings()
        val phone = TestDevice(server).apply { connect("me") }
        phone.tracker.record(BACKLOGGD, mapOf(1 to playing))
        phone.sync.sync()

        server.user = "someone else"
        phone.session.signIn("someone else")
        phone.sync.sync()
        phone.tracker.base(BACKLOGGD).shouldBeEmpty()

        server.user = "user"
        phone.session.signIn("user")
        phone.sync.sync()
        phone.tracker.base(BACKLOGGD) shouldContainExactly mapOf(1 to playing)
    }

    "a server that lost the settings gets them back" {
        val server = FakeAccountSettings()
        val phone = TestDevice(server)
        listOf("HUNDRED", "TEN").forEach {
            phone.settings.putString(scale, it)
            phone.sync.sync()
        }
        server.reset()
        phone.sync.sync()

        phone.settings.getStringOrNull(scale) shouldBe "TEN"
        server.settingsSince(0).settings shouldBe listOf(AccountSetting(scale, "\"TEN\""))
    }

    "with sharing off nothing leaves the device" {
        val server = FakeAccountSettings()
        val phone = TestDevice(server)
        phone.settings.putBoolean(SettingsKeys.SHARE_SETTINGS.name, false)
        phone.settings.putString(scale, "HUNDRED")
        phone.sync.sync()
        server.writes shouldBe 0
    }

    "lists merge as sets and an entry changed on both sides stays whole" {
        fun json(text: String) = Json.parseToJsonElement(text)
        mergeJson(json("[1,2,3]"), json("[2,3,4]"), json("[1,2,5]")).toString()
            .trim('[', ']').split(',') shouldContainExactlyInAnyOrder listOf("2", "5", "4")
        mergeJson(json("""{"a":{"x":1,"y":1}}"""), json("""{"a":{"x":2,"y":1}}"""), json("""{"a":{"x":1,"y":2}}""")) shouldBe
            json("""{"a":{"x":2,"y":1}}""")
        mergeJson(null, json("1"), json("2")) shouldBe json("2")
        mergeJson(json("1"), json("1"), null) shouldBe null
    }
})
