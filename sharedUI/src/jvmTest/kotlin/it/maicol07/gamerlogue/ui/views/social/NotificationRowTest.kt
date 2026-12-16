package it.maicol07.gamerlogue.ui.views.social

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.activity__completed
import gamerlogue.sharedui.generated.resources.activity__unknown_game
import gamerlogue.sharedui.generated.resources.notifications__comment_reacted
import gamerlogue.sharedui.generated.resources.notifications__new_follower
import gamerlogue.sharedui.generated.resources.notifications__unknown
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.data.AppNotification
import it.maicol07.gamerlogue.ui.string
import java.util.concurrent.atomic.AtomicInteger

@OptIn(ExperimentalTestApi::class)
class NotificationRowTest : StringSpec({
    "a new follower is named in the notification" {
        runComposeUiTest {
            setContent { NotificationRow(notification("new_follower"), index = 0, count = 1, onClick = {}) }

            onNodeWithText(string(Res.string.notifications__new_follower, "player_one")).assertExists()
        }
    }

    "a reaction carries the emoji it was" {
        runComposeUiTest {
            setContent {
                NotificationRow(notification("comment_reacted", "reaction" to "🔥"), index = 0, count = 1, onClick = {})
            }

            onNodeWithText(string(Res.string.notifications__comment_reacted, "player_one", "🔥")).assertExists()
        }
    }

    "a followed user's activity is worded like the feed" {
        runComposeUiTest {
            val notification = notification(FOLLOWED_USER_ACTIVITY, "verb" to "completed", "game_name" to "Hades")
            setContent { NotificationRow(notification, index = 0, count = 1, onClick = {}) }

            onNodeWithText(string(Res.string.activity__completed, "player_one", "Hades")).assertExists()
        }
    }

    "an activity whose game is gone falls back to a generic one" {
        runComposeUiTest {
            val notification = notification(FOLLOWED_USER_ACTIVITY, "verb" to "completed")
            setContent { NotificationRow(notification, index = 0, count = 1, onClick = {}) }

            val game = string(Res.string.activity__unknown_game)
            onNodeWithText(string(Res.string.activity__completed, "player_one", game)).assertExists()
        }
    }

    "a type the app does not know still names who did it" {
        runComposeUiTest {
            setContent { NotificationRow(notification("something_new"), index = 0, count = 1, onClick = {}) }

            onNodeWithText(string(Res.string.notifications__unknown, "player_one")).assertExists()
        }
    }

    "tapping the notification opens it" {
        runComposeUiTest {
            val clicks = AtomicInteger()
            setContent {
                NotificationRow(notification("new_follower"), index = 0, count = 1, onClick = { clicks.incrementAndGet() })
            }

            onNodeWithText(string(Res.string.notifications__new_follower, "player_one")).performClick()

            clicks.get() shouldBe 1
        }
    }
})

/** The actor has no picture, so the avatar is its initial and loads no remote image. */
private fun notification(type: String, vararg data: Pair<String, Any?>) = AppNotification().apply {
    notificationType = type
    this.data = mapOf("actor" to mapOf("id" to "7", "nickname" to "player_one")) + data
}
