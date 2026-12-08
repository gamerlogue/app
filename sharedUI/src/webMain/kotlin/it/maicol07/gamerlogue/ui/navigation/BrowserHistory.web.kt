package it.maicol07.gamerlogue.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.navigation3.runtime.NavKey
import com.github.terrakok.navigation3.browser.ChronologicalBrowserNavigation

/**
 * The browser history follows one back stack, the app has one per tab, each starting with its tab's key: the
 * history is bound to a copy of the selected tab's stack, kept in step both ways, so going back through it can also
 * change tab. The address is a fragment holding the destination's path (`#/game/1942`, Routes.kt), so GitHub Pages
 * serves the app on any of them.
 */
@Composable
actual fun BrowserHistoryEffect(navigationState: AppNavigationState) {
    val initial = remember { navigationState.backStack.toList() }
    val shown = remember { mutableStateListOf<NavKey>().apply { addAll(initial) } }
    ChronologicalBrowserNavigation(
        backStack = shown,
        saveKey = { key -> key.toPath()?.let { "#$it" } },
        // An empty fragment is the root: Discover.
        restoreKey = { fragment -> navKeyOfPath(fragment.removePrefix("#")) },
    )
    // One flow over both sides, each compared with what was last seen of it since the first composition: whichever
    // moved is followed by the other, whatever order the link opened at start and the restored history land in.
    LaunchedEffect(navigationState) {
        var app = initial
        var browser = initial
        snapshotFlow { navigationState.backStack.toList() to shown.toList() }.collect { (newApp, newBrowser) ->
            when {
                newApp != app -> if (newBrowser.tabStack() != newApp) shown.replaceWith(newApp)
                newBrowser != browser -> navigationState.show(newBrowser.tabStack())
            }
            app = navigationState.backStack.toList()
            browser = shown.toList()
        }
    }
}

/**
 * The tab's stack [this] describes, from its last tab key on: an address typed in the bar adds its key on top of
 * the shown stack, so a tab's key there stands for that tab. Empty without one.
 */
private fun List<NavKey>.tabStack(): List<NavKey> = subList(indexOfLast { it in TopLevelNavKeys }.coerceAtLeast(0), size)
    .takeIf { it.firstOrNull() in TopLevelNavKeys }
    .orEmpty()

private fun AppNavigationState.show(stack: List<NavKey>) {
    val root = stack.firstOrNull() ?: return
    if (root != currentRoot) selectRoot(root)
    backStack.replaceWith(stack)
}

// Keeps the common head: removing and adding back an entry would drop its state and ViewModel.
private fun MutableList<NavKey>.replaceWith(keys: List<NavKey>) {
    val common = zip(keys).takeWhile { (old, new) -> old == new }.size
    while (size > common) removeAt(lastIndex)
    addAll(keys.subList(common, keys.size))
}
