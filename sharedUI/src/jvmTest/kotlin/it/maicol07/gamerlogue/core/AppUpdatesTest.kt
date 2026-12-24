package it.maicol07.gamerlogue.core

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond

class AppUpdatesTest : StringSpec({
    "a higher release is newer" {
        isNewerVersion("0.10.0", "0.9.3") shouldBe true
        isNewerVersion("1.0.0", "0.99.99") shouldBe true
    }

    "the same or a lower release is not" {
        isNewerVersion("0.9.0", "0.9.0") shouldBe false
        isNewerVersion("0.8.9", "0.9.0") shouldBe false
    }

    "a development build of the released version is not offered it" {
        isNewerVersion("0.9.0", "0.9.0-dev01+abc1234") shouldBe false
        isNewerVersion("0.9.1", "0.9.0-dev01+abc1234") shouldBe true
    }

    "identifies untagged development builds" {
        isDevVersion("0.9.1-dev2t+0b63914") shouldBe true
        isDevVersion("0.9.0-dev01+abc1234") shouldBe true
        isDevVersion("0.9.0") shouldBe false
        isDevVersion("0.9.0-beta.1") shouldBe false
    }

    "an update brings the releases skipped in between, and installs the newest" {
        val body = listOf("0.15.0", "0.14.0", "0.13.0", "0.12.0").joinToString(prefix = "[", postfix = "]") {
            """{"tag_name":"$it","assets":[{"name":"app.apk","browser_download_url":"https://e/$it"}]}"""
        }
        var installed: String? = null
        val update = GitHubReleases(HttpClient(MockEngine { respond(body) }))
            .newerRelease("0.13.0", prereleases = true, { it == "app.apk" }) { installed = it }

        update?.version shouldBe "0.15.0"
        update?.releases?.map { it.tagName } shouldBe listOf("0.15.0", "0.14.0")
        update?.install?.invoke()
        installed shouldBe "https://e/0.15.0"
    }
})
