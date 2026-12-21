package it.maicol07.gamerlogue.ui.views.settings.categories

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.auth.AuthTokenProvider
import it.maicol07.gamerlogue.auth.AuthenticationHandler
import it.maicol07.gamerlogue.core.ExceptionReporter
import it.maicol07.gamerlogue.ui.defaultPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import java.io.IOException

// Nothing listens on these ports: the screen's probes fail at once and never leave the machine.
private const val OLD_SERVER = "http://localhost:1"
private const val NEW_SERVER = "http://localhost:2"

@OptIn(ExperimentalCoroutinesApi::class)
class ServerSettingsViewModelTest : StringSpec({
    beforeTest {
        Dispatchers.setMain(StandardTestDispatcher())
        startKoin { modules(module { single { ExceptionReporter() } }) }
    }
    afterTest {
        Dispatchers.resetMain()
        stopKoin()
    }

    suspend fun switchesServerWhen(logout: suspend () -> Unit) {
        val preferences = defaultPreferences()
        preferences.setServerUrl(OLD_SERVER)
        preferences.serverUrl.first { it == OLD_SERVER }
        val provider = InMemoryAuthTokenProvider()
        provider.updateCredentials("access", "refresh", "1", Long.MAX_VALUE - 1, Long.MAX_VALUE)
        val viewModel = ServerSettingsViewModel(preferences, provider, FakeAuthenticationHandler(provider, logout))

        viewModel.setServerUrl(NEW_SERVER)
        viewModel.save()
        viewModel.uiState.first { it.savedServerUrl == NEW_SERVER }

        preferences.serverUrl.first { it == NEW_SERVER }
        provider.session.value shouldBe AuthTokenProvider.Session()
    }

    "an old server refusing the sign-out does not block switching" {
        runTest { switchesServerWhen { throw IOException("unexpected end of stream") } }
    }

    "an old server that never answers does not block switching" {
        runTest { switchesServerWhen { awaitCancellation() } }
    }
})

private class FakeAuthenticationHandler(
    provider: AuthTokenProvider,
    private val onLogout: suspend () -> Unit,
) : AuthenticationHandler(provider) {
    override fun login() = Unit
    override suspend fun logout() = onLogout()
}

private class InMemoryAuthTokenProvider : AuthTokenProvider() {
    private var persisted = PersistedSession()

    init {
        restore()
    }

    override fun loadPersistedSession() = persisted

    override fun savePersistedSession(persisted: PersistedSession) {
        this.persisted = persisted
    }
}
