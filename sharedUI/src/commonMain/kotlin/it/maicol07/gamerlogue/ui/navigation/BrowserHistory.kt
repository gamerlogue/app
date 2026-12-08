package it.maicol07.gamerlogue.ui.navigation

import androidx.compose.runtime.Composable

/**
 * On the web, keeps the browser's history and address in step with the navigation: Back and Forward move through
 * the screens shown, and the address names the current one. Elsewhere nothing.
 *
 * Call it once, above anything keyed that could restart it: the history binds to one back stack per page load.
 */
@Composable
expect fun BrowserHistoryEffect(navigationState: AppNavigationState)
