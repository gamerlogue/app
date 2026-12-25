package it.maicol07.gamerlogue.ui.views.game.components

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import at.released.igdbclient.model.Game
import at.released.igdbclient.model.MultiplayerMode
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.game__multiplayer_limit
import gamerlogue.sharedui.generated.resources.game__multiplayer_offline_coop
import gamerlogue.sharedui.generated.resources.game__multiplayer_online_coop
import gamerlogue.sharedui.generated.resources.game__multiplayer_title
import io.kotest.core.spec.style.StringSpec
import it.maicol07.gamerlogue.ui.pluralString
import it.maicol07.gamerlogue.ui.string

@OptIn(ExperimentalTestApi::class)
class GameMultiplayerDetailsTest : StringSpec({
    "a game with no multiplayer modes has no section" {
        runComposeUiTest {
            setContent { Column { GameMultiplayerDetails(Game(id = 1)) } }

            onNodeWithText(string(Res.string.game__multiplayer_title)).assertDoesNotExist()
        }
    }

    "a mode shows its player limit only when IGDB knows it" {
        runComposeUiTest {
            val mode = MultiplayerMode(onlinecoop = true, onlinecoopmax = 4, offlinecoop = true, offlinecoopmax = 0)
            // The same mode on two platforms shows once.
            setContent { Column { GameMultiplayerDetails(Game(id = 1, multiplayer_modes = listOf(mode, mode))) } }

            val online = string(Res.string.game__multiplayer_online_coop)
            onNodeWithText(pluralString(Res.plurals.game__multiplayer_limit, 4, online, 4)).assertExists()
            onNodeWithText(string(Res.string.game__multiplayer_offline_coop)).assertExists()
        }
    }
})
