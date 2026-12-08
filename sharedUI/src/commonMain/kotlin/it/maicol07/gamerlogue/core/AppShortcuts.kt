package it.maicol07.gamerlogue.core

import androidx.compose.runtime.Composable
import it.maicol07.gamerlogue.ui.navigation.rootTree.RootNavTree

/** Publishes the launcher's fixed shortcuts (the main tabs, sync now) in the language the app shows. */
@Composable
expect fun AppShortcutsEffect()

/** Offers [game] among the launcher's shortcuts, as a game opened recently; ignored without its name. */
@Composable
expect fun GameShortcutEffect(game: RootNavTree.GameDetail)
