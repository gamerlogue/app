package it.maicol07.gamerlogue.ui.views.game.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import at.released.igdbclient.model.AwardCategory
import at.released.igdbclient.model.AwardCeremony
import at.released.igdbclient.model.AwardEntry
import at.released.igdbclient.model.Event
import at.released.igdbclient.model.Game
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.game__awards_nominated
import gamerlogue.sharedui.generated.resources.game__awards_title
import gamerlogue.sharedui.generated.resources.game__awards_won
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.comparables.shouldBeLessThan
import it.maicol07.gamerlogue.ui.string
import java.time.Instant

@OptIn(ExperimentalTestApi::class)
class GameAwardsTest : StringSpec({
    "a game with no awards has no awards section" {
        runComposeUiTest {
            setContent { GameAwards(Game(id = 1)) }

            onNodeWithText(string(Res.string.game__awards_title)).assertDoesNotExist()
        }
    }

    "wins and nominations are listed apart" {
        runComposeUiTest {
            val awards = ceremony("The Game Awards 2023", 2023)
            setContent {
                Awards(entry(awards, "Game of the Year", winner = true), entry(awards, "Best Narrative", winner = false))
            }

            onNodeWithText(string(Res.string.game__awards_won)).assertExists()
            onNodeWithText(string(Res.string.game__awards_nominated)).assertExists()
            val won = onNodeWithText(string(Res.string.game__awards_won)).getUnclippedBoundsInRoot().top
            val wonCategory = onNodeWithText("Game of the Year").getUnclippedBoundsInRoot().top
            val nominated = onNodeWithText(string(Res.string.game__awards_nominated)).getUnclippedBoundsInRoot().top
            val nominatedCategory = onNodeWithText("Best Narrative").getUnclippedBoundsInRoot().top
            won shouldBeLessThan wonCategory
            wonCategory shouldBeLessThan nominated
            nominated shouldBeLessThan nominatedCategory
        }
    }

    "a ceremony with nominations only shows no wins heading" {
        runComposeUiTest {
            setContent { Awards(entry(ceremony("BAFTA 2023", 2023), "Narrative", winner = false)) }

            onNodeWithText(string(Res.string.game__awards_won)).assertDoesNotExist()
            onNodeWithText("Narrative").assertExists()
        }
    }

    "the newest ceremony comes first" {
        runComposeUiTest {
            setContent {
                Awards(
                    entry(ceremony("Older Awards", 2019), "Best Art", winner = true),
                    entry(ceremony("Newer Awards", 2024), "Best Music", winner = true),
                )
            }

            val newer = onNodeWithText("Newer Awards").getUnclippedBoundsInRoot().top
            val older = onNodeWithText("Older Awards").getUnclippedBoundsInRoot().top
            newer shouldBeLessThan older
        }
    }
})

@androidx.compose.runtime.Composable
private fun Awards(vararg entries: AwardEntry) = Column(Modifier.verticalScroll(rememberScrollState())) {
    GameAwards(Game(id = 1, award_entries = entries.toList()))
}

private fun ceremony(name: String, year: Int) =
    AwardCeremony(event = Event(name = name, start_time = Instant.parse("$year-12-07T00:00:00Z")))

private fun entry(ceremony: AwardCeremony, category: String, winner: Boolean) =
    AwardEntry(award_category = AwardCategory(name = category, award_ceremony = ceremony), winner = winner)
