package it.maicol07.gamerlogue.desktop

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.ui.navigation.rootTree.RootNavTree

class DesktopDeepLinksTest : StringSpec({
    "parses custom scheme game links" {
        parseDesktopDeepLink("gamerlogue://game/1942") shouldBe RootNavTree.GameDetail(1942, null, null)
    }

    "parses custom scheme top-level destinations" {
        parseDesktopDeepLink("gamerlogue://") shouldBe RootNavTree.Discover
        parseDesktopDeepLink("gamerlogue://library") shouldBe RootNavTree.Library
        parseDesktopDeepLink("gamerlogue://settings") shouldBe RootNavTree.Settings
    }

    "parses https app links" {
        parseDesktopDeepLink("https://app.gamerlogue.maicol07.it/game/1942") shouldBe
            RootNavTree.GameDetail(1942, null, null)
        parseDesktopDeepLink("https://app.gamerlogue.maicol07.it/#/game/1942") shouldBe
            RootNavTree.GameDetail(1942, null, null)
    }

    "ignores unrelated hosts" {
        parseDesktopDeepLink("https://example.com/game/1942") shouldBe null
    }
})
