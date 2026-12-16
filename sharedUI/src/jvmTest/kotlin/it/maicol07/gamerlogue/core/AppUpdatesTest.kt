package it.maicol07.gamerlogue.core

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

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
})
