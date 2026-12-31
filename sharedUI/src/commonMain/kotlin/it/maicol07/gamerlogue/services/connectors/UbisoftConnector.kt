package it.maicol07.gamerlogue.services.connectors

import at.released.igdbclient.model.Game
import it.maicol07.gamerlogue.services.ExternalGameRef
import it.maicol07.gamerlogue.services.ExternalService
import it.maicol07.gamerlogue.services.ServiceConnector
import it.maicol07.gamerlogue.services.SyncScripts
import it.maicol07.gamerlogue.services.UbisoftApi
import it.maicol07.gamerlogue.services.WebStep
import it.maicol07.gamerlogue.services.WishlistWrite
import it.maicol07.gamerlogue.services.apiRefs
import it.maicol07.gamerlogue.services.uidJsonArray
import it.maicol07.gamerlogue.services.webProfile
import it.maicol07.gamerlogue.services.webRefs
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Ubisoft Connect — **PC only**: Ubisoft's console releases (PlayStation/Xbox/Switch) are already
 * covered by their own platform connectors, so this one only ever reflects the PC (Ubisoft Connect
 * launcher) copy of a game ([platformFamily] is left null, like Steam/GOG/Epic).
 *
 * Ubisoft has no `external_game_source` entry in IGDB's (deprecated but still the only fixed-id one)
 * external-game enum, so games are matched by **name** ([storeUrlTemplate] left null), like Nintendo.
 *
 * Owned games are read the way the actively-maintained `galaxy-integration-uplay` fork for Uplay does
 * it: the WebView only captures the session already established by `connect.ubisoft.com` login (ticket,
 * session id), then [UbisoftApi] calls Ubisoft's REST/GraphQL APIs from Kotlin (a different origin, so a
 * same-origin browser `fetch` would hit CORS). No account password is ever POSTed to Ubisoft's login
 * endpoint (documented to 429/lock out the account) — only the ticket the browser session already
 * holds is reused. The profile is scraped from the account settings page DOM instead, since the Connect
 * session carries no display name/avatar worth trusting.
 *
 * ponytail: the wishlist has no known API (GOG Galaxy's integration doesn't implement it either), so
 * it's a best-effort DOM scrape/click on the Ubisoft Store, tuned live like Epic/PSN/Nintendo's.
 */
class UbisoftConnector(api: UbisoftApi) :
    ServiceConnector(ExternalService.UBISOFT, host = "ubisoft.com", externalGameSource = 0) {
    override val loginUrl =
        "https://connect.ubisoft.com/login?appId=$AppId&genomeId=$GenomeId&lang=en-US" +
            "&nextUrl=https:%2F%2Fconnect.ubisoft.com%2F"

    override val sessionUrls = listOf(
        "https://connect.ubisoft.com/",
        "https://account.ubisoft.com/",
        "https://www.ubisoft.com/",
        "https://store.ubisoft.com/",
        "https://public-ubiservices.ubi.com/",
    )

    // Ubisoft Store product pages are /{locale}/{slug}/{productId}.html; expose the product id so IGDB
    // `websites` can be matched for wishlist push (name-based owned/wishlist matching still drives the
    // main import).
    override fun uidFromUrl(url: String) =
        Regex("ubisoft\\.com/(?:[a-z]{2}/)?[^/]+/([0-9a-f]{24})\\.html").find(url)?.groupValues?.get(1)

    // Games are name-matched with no store URL to confirm the match, so a random backlog game (e.g. from
    // another publisher entirely) would otherwise be just as "pushable" as an actual Ubisoft title. Only
    // allow the search-by-name push for games IGDB actually credits to Ubisoft.
    override fun matchesPublisher(game: Game) =
        game.involved_companies.any { it.company?.name?.contains("ubisoft", ignoreCase = true) == true }

    // Read the session the Connect login already stored in localStorage (ticket/sessionId) and hand it
    // on as a JSON-encoded credential string. Since 2026-12 `connect.ubisoft.com/` itself redirects to the
    // marketing page on `www.ubisoft.com`, whose origin holds no session; the Connect SDK frame the new
    // account site embeds (`sdk.html`) still serves that origin and keeps the session the login writes, in
    // `reduxPersist:AuthenticationStore`.
    private val credentialStep = WebStep(
        "https://connect.ubisoft.com/sdk.html",
        SyncScripts.wrap(
            """
            let session = null;
            for (let i = 0; i < localStorage.length && !session; i++) {
                let key = localStorage.key(i);
                try {
                    let val = JSON.parse(localStorage.getItem(key) || 'null');
                    if (val && val.ticket && val.sessionId) session = val;
                } catch (e) {}
            }
            console.log('[GL] ubisoft session=' + (session ? 'ok' : 'empty'));
            out = session ? JSON.stringify({ ticket: session.ticket, sessionId: session.sessionId }) : '';
            """.trimIndent(),
        ),
    )

    override val ownedGames = apiRefs(credentialStep) { credential, _ -> api.ownedGames(credential.toSession()) }

    // The Connect API's own session data carries no display name/avatar worth trusting, so the profile
    // is scraped from the account settings page instead — a React SPA, so wait until it hydrates.
    override val profile = webProfile(
        WebStep(
            "https://www.ubisoft.com/account/account-information",
            SyncScripts.wrap(
                """
                let usernameInput = await __glWaitForEl('input[data-e2e="textfield-input"]');
                let avatarImg = document.querySelector('[data-e2e="avatar"] img');
                out = {
                    username: usernameInput ? (usernameInput.value || '') : '',
                    avatarUrl: avatarImg ? (avatarImg.getAttribute('src') || '') : '',
                    profileUrl: 'https://www.ubisoft.com/account/account-information',
                };
                console.log('[GL] ubisoft profile username=' + (usernameInput ? 'ok' : 'empty'));
                """.trimIndent(),
            ),
        ),
    )

    // Best-effort wishlist read from the Ubisoft Store account page; no known JSON endpoint, so this
    // scrapes rendered wishlist cards (client-rendered, hence the wait).
    override val wishlist = webRefs(
        WebStep(
            "https://store.ubisoft.com/wishlist",
            SyncScripts.wrap(
                """
                let cards = await __glWaitForAll('.items-in-wishlist .product-tile[data-itemid]', $STORE_TRIES);
                if (!cards.length) {
                    cards = document.querySelectorAll('.product-tile[data-itemid]');
                }
                console.log('[GL] ubisoft wishlist url=' + location.href
                    + ' scoped=' + document.querySelectorAll('.items-in-wishlist .product-tile[data-itemid]').length
                    + ' any=' + document.querySelectorAll('.product-tile[data-itemid]').length
                    + ' wrapper=' + document.querySelectorAll('.items-in-wishlist').length);
                let map = {};
                Array.prototype.forEach.call(cards, function(c) {
                    let uid = c.getAttribute('data-itemid');
                    let titleEl = c.querySelector('.prod-title');
                    let name = (titleEl ? titleEl.textContent : '').trim();
                    if (uid && name && !map[uid]) map[uid] = { uid: uid, name: name };
                });
                out = Object.values(map);
                console.log('[GL] ubisoft wishlist games=' + out.length);
                """.trimIndent(),
            ),
        ),
    )

    // Push by searching the store's header Algolia search box for the game name (no reliable IGDB store
    // URL exists — games are name-matched), then clicking the wishlist button of the result with
    // that title (letters and digits only: the store's carry ® and ™). Any other result is another game.
    override val wishlistWrite = WishlistWrite.SearchByName { name ->
        val escaped = name.jsEscaped()
        WebStep(
            "https://store.ubisoft.com/",
            SyncScripts.wrap(
                """
                let input = await __glWaitForEl('#searchbox .ais-SearchBox-input', $STORE_TRIES);
                if (!input) {
                    out = [];
                    console.log('[GL] ubisoft wishlist push: no search box');
                } else {
                    input.focus();
                    let nativeSetter = Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype, 'value').set;
                    nativeSetter.call(input, '$escaped');
                    input.dispatchEvent(new Event('input', { bubbles: true }));
                    input.dispatchEvent(new Event('change', { bubbles: true }));
                    input.dispatchEvent(new KeyboardEvent('keyup', { bubbles: true, key: 'a' }));
                    await __glSleep(800);
                    let keywordEl = document.querySelector('.algolia-search-result[data-search-keyword]');
                    console.log('[GL] ubisoft wishlist search: inputValue=' + input.value
                        + ' recordedKeyword=' + (keywordEl ? keywordEl.getAttribute('data-search-keyword') : 'none'));
                    const CARDS = '#search-result-items .algolia-producttile-card';
                    await __glWaitForAll(CARDS, $STORE_TRIES);
                    let titleKey = function(t) { return (t || '').replace(/[^\p{L}\p{N}]/gu, '').toLowerCase(); };
                    // The first cards may still be an earlier search's.
                    let target = await __glWaitFor(function() {
                        return Array.prototype.find.call(document.querySelectorAll(CARDS), function(c) {
                            let link = c.querySelector('.product-hit-link');
                            return link && titleKey(link.getAttribute('data-game-name')) === titleKey('$escaped');
                        });
                    }, 10);
                    let btn = target ? target.querySelector('.add-to-wishlist') : null;
                    if (!btn) {
                        out = [];
                        console.log('[GL] ubisoft wishlist push: no result for $escaped');
                        __glSkip('$escaped', 'NOT_FOUND');
                    } else {
                        // The button toggles its own class rather than re-rendering, so this is a
                        // click-then-poll rather than __glClickUntil's click-then-retry.
                        if (!btn.classList.contains('product-added')) {
                            btn.click();
                            for (let i = 0; i < 10 && !btn.classList.contains('product-added'); i++) await __glSleep(500);
                        }
                        let added = btn.classList.contains('product-added');
                        out = added ? [{ uid: '$escaped', name: 'added' }] : [];
                        console.log('[GL] ubisoft wishlist push added=' + added + ' name=$escaped');
                    }
                }
                """.trimIndent(),
            ),
        )
    }

    private fun String.jsEscaped() = replace("\\", "\\\\").replace("'", "\\'").replace("\n", " ")

    private fun String.toSession(): UbisoftApi.Session {
        val obj = Json.parseToJsonElement(this).jsonObject
        return UbisoftApi.Session(
            ticket = obj["ticket"]?.jsonPrimitive?.content.orEmpty(),
            sessionId = obj["sessionId"]?.jsonPrimitive?.content.orEmpty(),
        )
    }

    // The call the wishlist dialog's "remove" button makes: Wishlist-AddProductAjax, a toggle, so it's sent only while the
    // game is on the wishlist (`data-itemid` of its tile is the wishlist uid), read again afterwards to confirm. Fetched
    // rather than clicked: the page reloads after the click, which would end the script before it reports.
    override val wishlistRemove: (ExternalGameRef) -> WebStep = { ref ->
        WebStep(
            "https://store.ubisoft.com/wishlist",
            SyncScripts.wrap(
                """
                const id = ${listOf(ref).uidJsonArray()}[0];
                // The wishlist's game tiles, freshly fetched: { game: whether this one is there, any: how many there are }.
                let listed = async function() {
                    let r = await fetch('/wishlist', { credentials: 'include' });
                    if (!r.ok) throw new Error('Ubisoft wishlist HTTP ' + r.status);
                    let doc = new DOMParser().parseFromString(await r.text(), 'text/html');
                    return {
                        game: !!doc.querySelector('.items-in-wishlist .product-tile[data-itemid="' + id + '"]'),
                        any: doc.querySelectorAll('.items-in-wishlist .product-tile[data-itemid]').length,
                    };
                };
                let before = await listed();
                if (before.game && window.Urls && Urls.wishlistAjaxProductAdd) {
                    await fetch(Urls.wishlistAjaxProductAdd + '?pid=' + encodeURIComponent(id) +
                        '&format=ajax&updatedpid=null&addedFromProductTile=false&enableNotifications=false',
                        { credentials: 'include', headers: { 'X-Requested-With': 'XMLHttpRequest' } });
                }
                let after = await listed();
                // Gone only if it was there, or the page lists other games: no game at all may just be markup the
                // selectors no longer match, so that isn't taken for a removal.
                let ok = !after.game && (before.game || before.any > 0);
                out = ok ? [{ uid: id, name: '' }] : [];
                console.log('[GL] ubisoft wishlist remove ' + id + ' listed=' + before.game + ' tiles=' + before.any + ' removed=' + ok);
                """.trimIndent(),
            ),
        )
    }

    private companion object {
        // Fixed Ubisoft Connect client app/genome ids (matches the actively-maintained
        // galaxy-integration-uplay fork's current values — the older Club-only app id this used to share
        // with [UbisoftApi] is now rejected by Ubisoft's gateway for the games/ownership APIs).
        const val AppId = "f68a4bb5-608a-4ff2-8123-be8ef797e0a6"
        const val GenomeId = "954e66a0-be1b-4aa0-9690-fb75201e4e9e"

        /** The Ubisoft Store hydrates slower than the other stores, so its waits get a longer budget. */
        const val STORE_TRIES = 40
    }
}
