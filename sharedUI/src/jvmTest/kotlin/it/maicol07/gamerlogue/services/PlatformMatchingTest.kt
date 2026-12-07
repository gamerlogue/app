package it.maicol07.gamerlogue.services

import at.released.igdbclient.model.Game
import at.released.igdbclient.model.Platform
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class PlatformMatchingTest : StringSpec({
    fun platform(id: Int, name: String, abbreviation: String = "") =
        Platform(id = id.toLong(), name = name, abbreviation = abbreviation)

    val game = Game(
        id = 1,
        platforms = listOf(
            platform(6, "PC (Microsoft Windows)", "PC"),
            platform(48, "PlayStation 4", "PS4"),
            platform(167, "PlayStation 5", "PS5"),
        ),
    )

    "a name matches its platform whatever its case and punctuation, by name or abbreviation" {
        resolvePlatformIds(ExternalGameRef("u", platformNames = listOf("playstation 5")), game) shouldBe listOf(167)
        resolvePlatformIds(ExternalGameRef("u", platformNames = listOf("ps4")), game) shouldBe listOf(48)
        resolvePlatformIds(ExternalGameRef("u", platformNames = listOf("PC (Microsoft Windows)")), game) shouldBe listOf(6)
    }

    "a name the game has no platform for is dropped, not guessed" {
        resolvePlatformIds(ExternalGameRef("u", platformNames = listOf("Switch", "PS5")), game) shouldBe listOf(167)
    }

    "stated ids win, but only the ones the game releases on" {
        val ref = ExternalGameRef("u", platformIds = listOf(167, 999), platformNames = listOf("PC"))
        resolvePlatformIds(ref, game) shouldBe listOf(167)
    }
})
