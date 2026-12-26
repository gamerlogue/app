package it.maicol07.gamerlogue.ui

import androidx.compose.runtime.Composable
import com.russhwolf.settings.PreferencesSettings
import it.maicol07.gamerlogue.core.AppPreferences
import it.maicol07.gamerlogue.core.ExceptionReporter
import it.maicol07.gamerlogue.services.ai.AiAssistant
import it.maicol07.gamerlogue.services.ai.AiEngine
import it.maicol07.gamerlogue.services.ai.LocalAi
import it.maicol07.gamerlogue.services.ai.LocalModel
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import java.util.concurrent.atomic.AtomicInteger
import java.util.prefs.AbstractPreferences
import java.util.prefs.PreferenceChangeListener

/**
 * [content] with a Koin graph of its own holding what shared components read from it: the app preferences (rating
 * scale), the exception reporter (the top bars' error action) and the AI engine (every model of [localAi]
 * downloaded, none chosen). Isolated, so no test leaks a global Koin into the next.
 */
@Composable
fun WithTestKoin(
    preferences: AppPreferences,
    localAi: LocalAi = FakeLocalAi(),
    content: @Composable () -> Unit,
) {
    // The first composition's preferences stay: a test builds them once, recompositions must not swap the graph.
    val koin = androidx.compose.runtime.remember {
        koinApplication {
            modules(
                module {
                    single { preferences }
                    single { ExceptionReporter() }
                    single<LocalAi> { localAi }
                    single { AiAssistant(preferences, get()) }
                }
            )
        }
    }
    KoinIsolatedContext(koin, content = content)
}

/**
 * Preferences with every setting at its default, but for what [setUp] sets. Handed over once their flows listen for
 * changes, which they do a moment after being created: a value set before that would be missed for good. Not
 * MapSettings: the flows register from several coroutines at once and its listener list is not thread-safe.
 */
fun defaultPreferences(setUp: AppPreferences.() -> Unit = {}): AppPreferences {
    val store = MemoryPreferences()
    return preferencesOn(store, setUp).also { while (store.listeners.get() < listenersWhenReady) Thread.sleep(1) }
}

private fun preferencesOn(store: MemoryPreferences, setUp: AppPreferences.() -> Unit): AppPreferences {
    val settings = PreferencesSettings(store)
    AppPreferences(settings).setUp()
    return AppPreferences(settings)
}

/** How many listeners [preferencesOn] ends up with, counted once: no more come for a while. */
private val listenersWhenReady: Int by lazy {
    val store = MemoryPreferences()
    preferencesOn(store) {}
    var count: Int
    do {
        count = store.listeners.get()
        Thread.sleep(LISTENERS_SETTLE_MILLIS)
    } while (count == 0 || store.listeners.get() != count)
    count
}

private const val LISTENERS_SETTLE_MILLIS = 300L

/** Its own store for each test: on a shared one, the flows of the tests before would react to this one's changes. */
private class MemoryPreferences : AbstractPreferences(null, "") {
    val listeners = AtomicInteger()
    private val values = mutableMapOf<String, String>()

    override fun addPreferenceChangeListener(listener: PreferenceChangeListener) {
        super.addPreferenceChangeListener(listener)
        listeners.incrementAndGet()
    }

    override fun putSpi(key: String, value: String) = values.set(key, value)
    override fun getSpi(key: String): String? = values[key]
    override fun removeSpi(key: String) {
        values -= key
    }
    override fun keysSpi(): Array<String> = values.keys.toTypedArray()
    override fun childrenNamesSpi(): Array<String> = emptyArray()
    override fun childSpi(name: String) = error("No child nodes expected")
    override fun removeNodeSpi() = Unit
    override fun syncSpi() = Unit
    override fun flushSpi() = Unit
}

/** [defaultPreferences] with AI on and [engine] chosen. */
fun aiPreferences(engine: AiEngine? = LocalModel.GEMMA_4_E4B): AppPreferences = defaultPreferences {
    setAiEnabled(true)
    setAiEngine(engine)
}
