package it.maicol07.gamerlogue.services

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.data.GameLibraryStatus
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

class PlayedStatusesTest : StringSpec({
    "only a recently played game starts as playing" {
        val now = Instant.parse("2026-12-26T12:00:00Z")
        fun ref(minutes: Int?, daysAgo: Int?) = ExternalGameRef(
            uid = "1",
            playedMinutes = minutes,
            lastPlayedAt = daysAgo?.let { (now - it.days).epochSeconds },
        )

        playedStatuses(
            mapOf(1 to ref(60, 3), 2 to ref(60, 400), 3 to ref(60, null), 4 to ref(null, null)),
            since = now - 30.days,
        ) shouldBe mapOf(
            1 to GameLibraryStatus.PLAYING,
            2 to GameLibraryStatus.PAUSED,
            3 to GameLibraryStatus.PAUSED,
        )
    }
})
