package it.maicol07.gamerlogue.ui.navigation

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import it.maicol07.gamerlogue.core.appLink
import it.maicol07.gamerlogue.core.appLinkDestination
import it.maicol07.gamerlogue.data.GameLibraryStatus
import it.maicol07.gamerlogue.services.ExternalService
import it.maicol07.gamerlogue.ui.navigation.rootTree.RootNavTree
import it.maicol07.gamerlogue.ui.views.settings.categories.ServiceSyncAction
import it.maicol07.gamerlogue.ui.views.social.ConnectionsKind

class RoutesTest : StringSpec({
    "a destination lives at its fixed, lowercase path" {
        RootNavTree.Discover.toPath() shouldBe "/"
        RootNavTree.GameDetail(1942, "co1abc", "Hades").toPath() shouldBe "/game/1942"
        RootNavTree.GameReviews(1942).toPath() shouldBe "/game/1942/reviews"
        RootNavTree.Appearance.toPath() shouldBe "/settings/appearance"
        RootNavTree.SyncSettings.toPath() shouldBe "/settings/sync"
        RootNavTree.UserConnections("42", ConnectionsKind.FOLLOWERS).toPath() shouldBe "/user/42/followers"
        RootNavTree.GameList(null, null, null, null, GameLibraryStatus.BACKLOG, null, null).toPath() shouldBe
            "/games?library-status=backlog"
    }

    "every addressable destination reads back from its path" {
        listOf(
            RootNavTree.Discover,
            RootNavTree.Library,
            RootNavTree.Settings,
            RootNavTree.Changelog(since = null),
            RootNavTree.Changelog(since = "0.13.0"),
            RootNavTree.GameReviews(1942),
            RootNavTree.UserProfile("42"),
            RootNavTree.UserConnections("01J", ConnectionsKind.FOLLOWING),
            RootNavTree.ReviewDetail("e1", "u 2"),
            RootNavTree.ReviewEditor("e1"),
            RootNavTree.UserListDetail("l/1"),
            RootNavTree.GameList(null, 3, "Summer Game Fest & co.", null, GameLibraryStatus.BACKLOG, null, null),
        ).forEach { key -> navKeyOfPath(key.toPath()!!) shouldBe key }
    }

    "a game reads back without the hints its screen draws while loading" {
        navKeyOfPath("/game/1942") shouldBe RootNavTree.GameDetail(1942, null, null)
    }

    "screens that act as they open have no address" {
        RootNavTree.ServiceSync(ExternalService.STEAM, ServiceSyncAction.SYNC_LIBRARY).toPath().shouldBeNull()
        RootNavTree.SharedLink("https://example.com").toPath().shouldBeNull()
        navKeyOfPath("/shared-link?text=x").shouldBeNull()
    }

    "an unknown path, argument or enum value names nothing; unknown parameters are ignored" {
        navKeyOfPath("/nowhere").shouldBeNull()
        navKeyOfPath("/game/abc").shouldBeNull()
        navKeyOfPath("/user/42/strangers").shouldBeNull()
        navKeyOfPath("/game/1942?utm_source=x") shouldBe RootNavTree.GameDetail(1942, null, null)
    }

    "an app link opens its path, or the fragment of an address copied from the web app" {
        appLink(RootNavTree.UserProfile("42")) shouldBe "https://app.gamerlogue.maicol07.it/user/42"
        appLinkDestination("/user/42", null) shouldBe RootNavTree.UserProfile("42")
        appLinkDestination("/", "/settings/appearance") shouldBe RootNavTree.Appearance
    }
})
