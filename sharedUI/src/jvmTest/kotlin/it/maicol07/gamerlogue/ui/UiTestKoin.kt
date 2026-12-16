package it.maicol07.gamerlogue.ui

import androidx.compose.runtime.Composable
import com.russhwolf.settings.PreferencesSettings
import it.maicol07.gamerlogue.core.AppPreferences
import it.maicol07.gamerlogue.core.ExceptionReporter
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import java.util.prefs.Preferences

/**
 * [content] with a Koin graph of its own holding what shared components read from it: the app
 * preferences (rating scale) and the exception reporter (the top bars' error action). Isolated, so
 * no test leaks a global Koin into the next.
 */
@Composable
fun WithTestKoin(preferences: AppPreferences, content: @Composable () -> Unit) {
    // The first composition's preferences stay: a test builds them once, recompositions must not swap the graph.
    val koin = androidx.compose.runtime.remember {
        koinApplication {
            modules(
                module {
                    single { preferences }
                    single { ExceptionReporter() }
                }
            )
        }
    }
    KoinIsolatedContext(koin, content = content)
}

/**
 * Preferences with every setting at its default. Not MapSettings: AppPreferences registers its listeners from
 * several coroutines at once and MapSettings' listener list is not thread-safe. One fixed node, emptied each
 * time, under the node the other tests use, so the tests leave no new nodes behind.
 */
fun defaultPreferences(): AppPreferences {
    val node = Preferences.userRoot().node("gamerlogue-tests/ui")
    node.clear()
    return AppPreferences(PreferencesSettings(node))
}
