package it.maicol07.gamerlogue.extensions

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class LoggableUrlTest : StringSpec({
    "a sign-in's codes and tokens are left out of the logged URL" {
        val page = "https://login.live.com/oauth20_desktop.srf"
        "$page?lc=1040#access_token=secret".loggableUrl() shouldBe page
        "$page#access_token=secret?x".loggableUrl() shouldBe page
        "$page?code=secret".loggableUrl() shouldBe page
        page.loggableUrl() shouldBe page
    }
})
