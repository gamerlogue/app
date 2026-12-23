package it.maicol07.gamerlogue.services

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpStatusCode

private const val TITLES = """{"titles":[
    {"titleId":"1","pfn":"a","name":"Starfield","type":"Game","detail":{"availabilities":[{"ProductId":"FULL"}]}},
    {"titleId":"2","pfn":"b","name":"Kunitsu-Gami - Demo","type":"Game","detail":{"availabilities":[{"ProductId":"DEMO"}]}},
    {"titleId":"3","pfn":"c","name":"Netflix","type":"App","detail":{"availabilities":[]}},
    {"titleId":"4","pfn":"","name":"Half-Life 2","type":"Game"}
]}"""

private const val CATALOG = """{"Products":[
    {"ProductId":"FULL","Properties":{"IsDemo":false}},
    {"ProductId":"DEMO","Properties":{"IsDemo":true}}
]}"""

private fun xboxApi(catalog: String?) = XboxApi(
    HttpClient(
        MockEngine { request ->
            when (request.url.host) {
                "user.auth.xboxlive.com" -> respond("""{"Token":"user"}""")
                "xsts.auth.xboxlive.com" -> respond("""{"Token":"xsts","DisplayClaims":{"xui":[{"uhs":"h","xid":"x"}]}}""")
                "titlehub.xboxlive.com" -> respond(TITLES)
                "displaycatalog.mp.microsoft.com" -> catalog?.let { respond(it) } ?: respondError(HttpStatusCode.BadGateway, "")
                else -> respond("{}")
            }
        },
    ),
)

class XboxApiTest : StringSpec({
    "the demos and the apps are reported instead of read as games" {
        val skips = mutableListOf<SkippedWrite>()
        xboxApi(CATALOG).ownedGames("token", skips::add).map { it.name } shouldBe listOf("Starfield")
        skips shouldBe listOf(
            SkippedWrite("Netflix", SkipReason.SOFTWARE),
            SkippedWrite("Kunitsu-Gami - Demo", SkipReason.TEST_VERSION),
        )
    }

    "a failed catalog read keeps every game" {
        xboxApi(catalog = null).ownedGames("token") {}.map { it.name } shouldBe listOf("Starfield", "Kunitsu-Gami - Demo")
    }
})
