package it.maicol07.gamerlogue.ui.components.event

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import at.released.igdbclient.model.Event
import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.events__live_now
import gamerlogue.sharedui.generated.resources.home__release_in_days
import gamerlogue.sharedui.generated.resources.home__release_tomorrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldBeEmpty
import it.maicol07.gamerlogue.ui.pluralString
import it.maicol07.gamerlogue.ui.string
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.todayIn
import java.time.Instant
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours

@OptIn(ExperimentalTestApi::class)
class EventStatusPillTest : StringSpec({
    "an event that is running is live" {
        runComposeUiTest {
            setContent { EventStatusPill(Event(start_time = hoursFromNow(-1), end_time = hoursFromNow(1))) }

            onNodeWithText(string(Res.string.events__live_now)).assertExists()
        }
    }

    "an event without an end is live only at its start" {
        runComposeUiTest {
            setContent { EventStatusPill(Event(start_time = hoursFromNow(-1))) }

            onAllNodes(hasText("", substring = true) and !isRoot()).fetchSemanticsNodes().shouldBeEmpty()
        }
    }

    "an event tomorrow says so" {
        runComposeUiTest {
            setContent { EventStatusPill(Event(start_time = noonInDays(1))) }

            onNodeWithText(string(Res.string.home__release_tomorrow)).assertExists()
        }
    }

    "an event in its last month counts the days down" {
        for (days in listOf(2, 30)) {
            runComposeUiTest {
                setContent { EventStatusPill(Event(start_time = noonInDays(days))) }

                onNodeWithText(pluralString(Res.plurals.home__release_in_days, days, days)).assertExists()
            }
        }
    }

    "an event further away than a month shows nothing" {
        runComposeUiTest {
            setContent { EventStatusPill(Event(start_time = noonInDays(31))) }

            onAllNodes(hasText("", substring = true) and !isRoot()).fetchSemanticsNodes().shouldBeEmpty()
        }
    }

    "an event with no date shows nothing" {
        runComposeUiTest {
            setContent { EventStatusPill(Event()) }

            onAllNodes(hasText("", substring = true) and !isRoot()).fetchSemanticsNodes().shouldBeEmpty()
        }
    }
})

private fun hoursFromNow(hours: Int): Instant =
    Instant.ofEpochSecond((Clock.System.now() + hours.hours).epochSeconds)

/** Noon local time, so the day count cannot slip across midnight while the test runs. */
private fun noonInDays(days: Int): Instant {
    val zone = TimeZoneContext.System.currentTimeZone()
    val noon = Clock.System.todayIn(zone).plus(DatePeriod(days = days)).atTime(LocalTime(12, 0)).toInstant(zone, TransitionHandler.USE_OFFSET_BEFORE)
    return Instant.ofEpochSecond(noon.epochSeconds)
}
