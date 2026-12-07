package it.maicol07.gamerlogue.core

import androidx.compose.runtime.Composable

// The web app is served fresh on every load.
@Composable
actual fun rememberAppUpdater(): AppUpdater? = null
