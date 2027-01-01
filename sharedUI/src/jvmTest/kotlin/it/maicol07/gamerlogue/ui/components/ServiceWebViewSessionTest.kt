package it.maicol07.gamerlogue.ui.components

import com.russhwolf.settings.PreferencesSettings
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.services.CheckRequiredException
import it.maicol07.gamerlogue.services.DataSource
import it.maicol07.gamerlogue.services.LibrarySync
import it.maicol07.gamerlogue.services.LoginRequiredException
import it.maicol07.gamerlogue.services.ServiceConnector
import it.maicol07.gamerlogue.services.ServiceReadException
import it.maicol07.gamerlogue.services.SyncPhase
import it.maicol07.gamerlogue.services.SyncScripts
import it.maicol07.gamerlogue.services.UnattendedSession
import it.maicol07.gamerlogue.services.WebSession
import it.maicol07.gamerlogue.services.WebStep
import it.maicol07.gamerlogue.services.connectors.StashConnector
import it.maicol07.gamerlogue.services.settingsKey
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import java.util.prefs.Preferences
import kotlin.time.Duration.Companion.minutes

private class FakeBrowser(
    override var lastLoadedUrl: String? = null,
    override var isLoading: Boolean = false,
    var challenge: Boolean = false,
    private val redirect: String? = null,
) : ServiceBrowser {
    val injectedScripts = mutableListOf<String>()
    var onScript: ((String) -> Unit)? = null

    override fun loadUrl(url: String) {
        lastLoadedUrl = redirect ?: url
    }

    override fun evaluate(script: String, onResult: (String?) -> Unit) {
        if (script == SyncScripts.CHALLENGE_CHECK) {
            onResult(if (challenge) "true" else "false")
            return
        }
        injectedScripts += script
        onScript?.invoke(script)
        onResult(null)
    }
}

private fun stashConnector(handle: String): StashConnector {
    val node = Preferences.userRoot().node("gamerlogue/test/stash-webview/${System.nanoTime()}")
    val settings = PreferencesSettings(node)
    val connector = StashConnector(settings)
    settings.putString(connector.service.settingsKey(ServiceConnector.HANDLE_KEY), handle)
    return connector
}

class ServiceWebViewSessionTest : StringSpec({
    "awaitLogin waits for Cloudflare challenge to clear on the target URL" {
        runTest {
            val connector = stashConnector("player")
            val browser = FakeBrowser(lastLoadedUrl = connector.loginUrl, isLoading = false, challenge = true)
            val session = ServiceWebViewSession(browser, bridgeBootstrap = "")

            val login = async { session.awaitLogin(connector) }
            delay(1_000)
            login.isCompleted shouldBe false
            session.loginRequired shouldBe true

            browser.challenge = false
            login.await()
            session.loginDone shouldBe true
            session.loginRequired shouldBe false
        }
    }

    "an unattended login stuck on a Cloudflare challenge asks for the check, not for a sign-in" {
        runTest {
            val connector = stashConnector("player")
            val session = ServiceWebViewSession(FakeBrowser(challenge = true), bridgeBootstrap = "")

            shouldThrow<CheckRequiredException> { UnattendedSession(session) {}.awaitLogin(connector) }
        }
    }

    "an unattended login that never gets past the sign-in page asks for a sign-in" {
        runTest {
            val connector = stashConnector("player")
            val browser = FakeBrowser(redirect = "https://stash.games/login/")
            val session = ServiceWebViewSession(browser, bridgeBootstrap = "")

            shouldThrow<LoginRequiredException> { UnattendedSession(session) {}.awaitLogin(connector) }
        }
    }

    "an unattended login on a page that answers no script fails instead of hanging" {
        runTest {
            val connector = stashConnector("player")
            // Like the headless Android session, whose check waits for the WebView's answer.
            val session = object : WebSession by ServiceWebViewSession(FakeBrowser(), bridgeBootstrap = "") {
                override suspend fun isChallenge(): Boolean = awaitCancellation()
            }

            shouldThrow<ServiceReadException> {
                withTimeout(2.minutes) { UnattendedSession(session) {}.awaitLogin(connector) }
            }
        }
    }

    "read waits for a Cloudflare challenge before injecting the step script" {
        runTest {
            val browser = FakeBrowser(lastLoadedUrl = "https://stash.games/users/player/", challenge = true)
            val session = ServiceWebViewSession(browser, bridgeBootstrap = "")
            browser.onScript = { script ->
                val token = Regex("""__glToken = (\d+)""").find(script)?.groupValues?.get(1)
                if (token != null) session.deliver("""{"token":$token,"out":"ok"}""")
            }

            val step = WebStep("https://stash.games/users/player/games/", "out = 'ok';")
            val read = async { session.read(DataSource.Web(step) { it }, SyncPhase.READING) }
            delay(1_000)
            read.isCompleted shouldBe false
            session.loginRequired shouldBe true
            browser.injectedScripts shouldBe emptyList()

            browser.challenge = false
            read.await() shouldBe "\"ok\""
            session.loginRequired shouldBe false
            browser.injectedScripts.size shouldBe 1
        }
    }

    "read waits for the store's session renewal to redirect before injecting the step script" {
        runTest {
            val target = "https://steamcommunity.com/my/games/"
            val bounce = "https://steamcommunity.com/login/"
            val browser = FakeBrowser(redirect = bounce + "home/?goto=games")
            val session = ServiceWebViewSession(browser, bridgeBootstrap = "")
            browser.onScript = { script ->
                val token = Regex("""__glToken = (\d+)""").find(script)?.groupValues?.get(1)
                if (token != null) session.deliver("""{"token":$token,"out":"ok"}""")
            }

            val step = WebStep(target, "out = 'ok';", bounceUrl = bounce)
            val read = async { session.read(DataSource.Web(step) { it }, SyncPhase.READING) }
            delay(5_000)
            browser.injectedScripts shouldBe emptyList()

            browser.lastLoadedUrl = target
            read.await() shouldBe "\"ok\""
            browser.injectedScripts.size shouldBe 1
        }
    }

    "confirmPush waits for the user's selection, then clears the checklist" {
        runTest {
            val session = ServiceWebViewSession(FakeBrowser(), bridgeBootstrap = "")
            val games = listOf(1, 2).map { LibrarySync.OutgoingGame(it, "$it", "Game $it", null, null) }

            val confirm = async { session.confirmPush(games) }
            delay(1)
            session.pendingConfirm shouldBe games

            session.resolveConfirm(games.take(1))
            confirm.await() shouldBe games.take(1)
            session.pendingConfirm shouldBe null
        }
    }

    "confirmPush has nothing to ask without games" {
        runTest {
            ServiceWebViewSession(FakeBrowser(), bridgeBootstrap = "").confirmPush(emptyList()) shouldBe emptyList()
        }
    }

    "a cancelled confirmPush leaves no checklist behind" {
        runTest {
            val session = ServiceWebViewSession(FakeBrowser(), bridgeBootstrap = "")
            val confirm = async { session.confirmPush(listOf(LibrarySync.OutgoingGame(1, "1", "Game", null, null))) }
            delay(1)

            confirm.cancelAndJoin()

            session.pendingConfirm shouldBe null
        }
    }
})
