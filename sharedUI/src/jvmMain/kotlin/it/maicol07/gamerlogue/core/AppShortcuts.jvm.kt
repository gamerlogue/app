package it.maicol07.gamerlogue.core

import androidx.compose.runtime.Composable
import it.maicol07.gamerlogue.ui.navigation.rootTree.RootNavTree

// No launcher shortcuts on the desktop.
@Composable
actual fun AppShortcutsEffect() = Unit

@Composable
actual fun GameShortcutEffect(game: RootNavTree.GameDetail) = Unit
