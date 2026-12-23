package it.maicol07.gamerlogue.services

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond

private const val LIBRARY = """{"records":[
    {"namespace":"n","catalogItemId":"game"},
    {"namespace":"n","catalogItemId":"dlc"},
    {"namespace":"n","catalogItemId":"modkit"},
    {"namespace":"n","catalogItemId":"project"}
]}"""

// The categories as Epic's catalog tags them (read live on 2026-12-23).
private const val CATALOG = """{
    "game":{"title":"Limbo","categories":[{"path":"public"},{"path":"games"},{"path":"applications"}]},
    "dlc":{"title":"Last Survivor","categories":[{"path":"public"},{"path":"addons"},{"path":"applications"}]},
    "modkit":{"title":"ARK ModKit","categories":[{"path":"engines"},{"path":"applications"}]},
    "project":{"title":"Lyra Starter Game","categories":[{"path":"projects"},{"path":"asset-format/game-engine"}]}
}"""

class EpicApiTest : StringSpec({
    "games and DLC are read, software and Unreal projects are reported" {
        val api = EpicApi(HttpClient(MockEngine { respond(if ("catalog" in it.url.toString()) CATALOG else LIBRARY) }))
        val skips = mutableListOf<SkippedWrite>()
        api.ownedGames("token", skips::add).map { it.name } shouldBe listOf("Limbo", "Last Survivor")
        skips shouldBe listOf(
            SkippedWrite("ARK ModKit", SkipReason.SOFTWARE),
            SkippedWrite("Lyra Starter Game", SkipReason.NOT_A_GAME),
        )
    }
})
