package it.maicol07.gamerlogue.services.connectors

import it.maicol07.gamerlogue.services.DataSource
import it.maicol07.gamerlogue.services.ExternalGameRef
import it.maicol07.gamerlogue.services.ExternalService
import it.maicol07.gamerlogue.services.ReviewChange
import it.maicol07.gamerlogue.services.ServiceConnector
import it.maicol07.gamerlogue.services.SyncScripts
import it.maicol07.gamerlogue.services.WebStep
import it.maicol07.gamerlogue.services.WishlistWrite
import it.maicol07.gamerlogue.services.XboxApi
import it.maicol07.gamerlogue.services.apiProfile
import it.maicol07.gamerlogue.services.apiRefs
import it.maicol07.gamerlogue.services.uidJsonArray
import it.maicol07.gamerlogue.services.webRefs
import kotlinx.serialization.json.Json

/**
 * Xbox / Microsoft Store — owned titles via the Xbox Live API ([XboxApi]), like PSN.
 *
 * Owned games are XSTS-gated and not in the page DOM, so the WebView's only job is to grab the MSA
 * `access_token` from the logged-in session ([credentialStep] runs the MBI_SSL OAuth implicit flow and
 * reads the token from the redirect fragment); [XboxApi] then runs the user→XSTS token chain and lists
 * the title history off-browser (no CORS). The wishlist has no clean API, so it's scraped from the
 * Microsoft Store wishlist page, and writes open each product page and click add-to-wishlist (per-game,
 * like PSN). `external_game_source=11`.
 *
 * ponytail: the Microsoft Store is React/SSR and changes often — the wishlist read/push selectors and the
 * OAuth client/redirect need live tuning (see PSN for the same pattern that was tuned against the site).
 */
class XboxConnector(api: XboxApi) :
    ServiceConnector(ExternalService.XBOX, host = "xbox.com", externalGameSource = 11) {

    override val platformFamily = 2 // IGDB platform_family: Xbox

    // Sign in through the MSA implicit OAuth page itself: it's on login.live.com (so the ServiceWebView
    // actually shows it — it only reveals the WebView for URLs containing "login") and there's no
    // anonymous xbox.com/play page to mistake for a logged-in session.
    override val loginUrl = AUTH_URL

    // Logged in once MSA redirects to the desktop landing page. Can't just match "oauth20_desktop.srf"
    // (it's also the redirect_uri param in the authorize URL), and the #access_token fragment may be
    // stripped from the reported URL — so match the landing path while excluding the authorize page.
    override suspend fun isLoggedIn(currentUrl: String) =
        currentUrl.contains("oauth20_desktop.srf") && !currentUrl.contains("authorize")

    // xbox.com SSOs silently from the MSA session, so no separate store sign-in is needed: the wishlist is
    // read directly (readWishlist navigates xbox.com top-level).

    // MSA login (login.live.com) + the Microsoft/Xbox store origins that carry the signed-in session.
    override val sessionUrls = listOf(
        "https://login.live.com/",
        "https://account.microsoft.com/",
        "https://www.microsoft.com/",
        "https://www.xbox.com/",
    )

    override fun uidFromUrl(url: String): String? =
        Regex("/([0-9A-Za-z]{12})(?:[/?#]|$)").find(url)?.groupValues?.get(1)

    // Re-run the MBI_SSL OAuth implicit flow against the now-logged-in MSA session; with cookies present
    // it redirects straight to oauth20_desktop.srf with #access_token=… (no re-prompt). Read it same-origin.
    private val credentialStep = WebStep(
        AUTH_URL,
        SyncScripts.wrap(
            """
            try {
                let m = (location.hash || '').match(/access_token=([^&]+)/);
                let token = m ? decodeURIComponent(m[1]) : '';
                out = token;
                console.log('[GL] xbox token got=' + !!token);
            } catch (e) { console.log('[GL] xbox token err ' + e); out = ''; }
            """.trimIndent(),
        ),
    )

    // Owned games and profile come from the Xbox Live title history (MSA credential); the wishlist is
    // scraped from the store, and wishlist write opens each product page and clicks add (PSN-style).
    override val ownedGames = apiRefs(credentialStep, api::ownedGames)

    // Store reviews: stars (1–5) with a title and text, written from Kotlin like the read (see XboxApi.writeReviews).
    override val reviewRatingStep = 20

    override val reviewApiWrite: (List<ReviewChange>) -> DataSource<List<ExternalGameRef>> = { changes ->
        DataSource.Api(credentialStep, emptyList()) { token, _ -> api.writeReviews(token, changes) }
    }

    override val profile = apiProfile(credentialStep) { token -> api.profile(token) }

    // ponytail: locale hardcoded — xbox.com/wishlist 307-redirects to /it-IT/wishlist and the WebView
    // doesn't follow it (shows a 404). Derive the locale from the account region if non-IT users need it.
    override val wishlist = webRefs(
        WebStep(
            "https://www.xbox.com/wishlist",
            SyncScripts.wrap(
                """
                console.log('[GL] xbox wishlist at ' + location.href);
                // Wishlist tiles are CSS-module anchors; the hashed class suffix (___OfDqr) changes per build,
                // so match the stable module prefix substring instead of the full generated class name.
                // They render late (React), so wait for them instead of reading an empty DOM.
                let tiles = await __glWaitForAll('[class*="WishlistProductItem-module__productDetails"] > a[href]');
                let result = {};
                Array.prototype.forEach.call(tiles, a => {
                    let href = a.getAttribute('href') || '';
                    let uid = (href.match(/\/([0-9A-Za-z]{12})(?:[\/?#]|$)/) || [])[1] || '';
                    let name = (a.getAttribute('aria-label') || a.textContent || '').trim();
                    if (uid && name) result[uid] = { uid: uid, name: name };
                });
                out = Object.values(result);
                console.log('[GL] xbox wishlist games=' + out.length);
                """.trimIndent(),
            ),
        ),
    )

    // Pushes open the English xbox.com store: the add control has no stable selector, only a localized label ("Add to
    // wishlist", "Aggiungi … all'elenco preferenze"), and the wishlist is the account's whatever the store language.
    // Rebuilt from the product id, so microsoft.com links land there too; xbox.com ignores the slug.
    override fun normalizePushUrl(url: String) =
        uidFromUrl(url)?.let { "https://www.xbox.com/en-US/games/store/x/$it" } ?: url

    override val wishlistWrite = WishlistWrite.PerGame { storeUrl, name ->
        WebStep(
            storeUrl,
            SyncScripts.wrap(
                """
                const game = ${Json.encodeToString(name)};
                let status = (performance.getEntriesByType('navigation')[0] || {}).responseStatus;
                // The add control carries no stable selector, so both states are matched on the English label
                // (see normalizePushUrl): it contains "wishlist", plus "add" or a done word.
                let labelled = function(words) {
                    return Array.prototype.find.call(
                        document.querySelectorAll('button, [role="button"], a[aria-label]'),
                        function(b) {
                            let l = ((b.getAttribute('aria-label') || '') + ' ' + (b.textContent || '')).toLowerCase();
                            return b.offsetParent !== null && l.indexOf('wishlist') >= 0 &&
                                words.some(function(w) { return l.indexOf(w) >= 0; });
                        }
                    );
                };
                // Once added, the control turns into an "Open wishlist" link.
                let done = function() { return !!labelled(['remove', 'added', 'in wishlist', 'open wishlist']); };
                // A narrow page keeps the control in the overflow menu, unless the game has few other actions.
                let reveal = async function() {
                    if (labelled(['add']) || done()) return true;
                    let more = Array.prototype.find.call(document.querySelectorAll('button[aria-label^="Overflow"]'),
                        function(b) { return b.offsetParent !== null; });
                    if (more) more.click();
                    await __glSleep(500);
                    return !!labelled(['add']) || done();
                };
                // The store lets an account wishlist a game it owns.
                let owned = function() {
                    let header = document.querySelector('[class*="ProductDetailsHeader"]');
                    return !!header && /you own this/i.test(header.innerText);
                };
                out = [];
                if (status === 404) __glSkip(game, 'DELISTED');
                else {
                    for (let i = 0; i < 20 && !(await reveal()); i++);
                    if (owned()) __glSkip(game, 'ALREADY_PRESENT');
                    else {
                        let clicked = false;
                        for (let i = 0; i < 6 && !done() && labelled(['add']); i++) {
                            labelled(['add']).click();
                            clicked = true;
                            await __glSleep(1500);
                            await reveal();
                        }
                        if (done() || (clicked && !labelled(['add']))) out = [{ uid: ${Json.encodeToString(storeUrl)}, name: 'added' }];
                    }
                }
                console.log('[GL] xbox wishlist push added=' + out.length + ' HTTP ' + status + ' ' + location.href);
                """.trimIndent(),
            ),
        )
    }

    // On the wishlist page each game's action button buys or opens it; in edit mode (a button of the page's menu) it
    // removes the game. Matched by CSS module class and the store id in the game's link, not by label: labels are
    // localized. Edit mode is the button whose click flips the game's action label; it's the middle of the menu's three.
    // ponytail: hashed CSS module classes and the menu order are the page's own, matched by prefix; re-check them on
    // xbox.com/wishlist if removals start failing (a page they no longer match fails the removal, never fakes it).
    override val wishlistRemove: (ExternalGameRef) -> WebStep = { ref ->
        WebStep(
            "https://www.xbox.com/wishlist",
            SyncScripts.wrap(
                """
                const id = ${listOf(ref).uidJsonArray()}[0].toLowerCase();
                let item = function() {
                    let a = Array.prototype.find.call(
                        document.querySelectorAll('[class*="WishlistProductItem-module__productDetails"] > a[href]'),
                        function(x) { return x.getAttribute('href').toLowerCase().indexOf('/' + id) >= 0; }
                    );
                    return a ? a.closest('[class*="WishlistProductItem-module__itemContainer"]') : null;
                };
                let action = function() {
                    let it = item();
                    return it ? it.querySelector('[class*="WishListActionButtons-module__button"]') : null;
                };
                let label = function() { let b = action(); return b ? b.getAttribute('aria-label') || b.textContent : ''; };
                await __glWaitForAll('[class*="WishlistProductItem-module__productDetails"] > a[href]');
                let view = label();
                let menus = Array.prototype.slice.call(document.querySelectorAll('[class*="WishlistPage-module__wishlistMenuButton"]'));
                let order = menus.length === 3 ? [menus[1]] : menus;
                for (const m of order) {
                    if (!view || label() !== view) break;
                    m.click();
                    for (let i = 0; i < 10 && label() === view; i++) await __glSleep(300);
                }
                let editing = !!action() && label() !== view;
                if (editing) action().click();
                for (let i = 0; editing && item() && i < 20; i++) await __glSleep(500);
                // A game not listed to begin with is already removed, as long as the page lists others: no game at all
                // may just be selectors the page no longer matches, so that isn't taken for a removal.
                let listed = document.querySelectorAll('[class*="WishlistProductItem-module__productDetails"] > a[href]').length;
                let ok = !item() && (editing || (!view && listed > 0));
                out = ok ? [{ uid: ${listOf(ref).uidJsonArray()}[0], name: '' }] : [];
                console.log('[GL] xbox wishlist remove ' + id + ' editing=' + editing + ' listed=' + listed + ' removed=' + ok);
                """.trimIndent(),
            ),
        )
    }

    private companion object {
        // MBI_SSL implicit flow for the official Xbox app client; the token lands in the
        // oauth20_desktop.srf fragment.
        const val AUTH_URL = "https://login.live.com/oauth20_authorize.srf" +
            "?client_id=000000004C12AE6F&response_type=token&display=touch" +
            "&scope=service::user.auth.xboxlive.com::MBI_SSL" +
            "&redirect_uri=https://login.live.com/oauth20_desktop.srf"
    }
}
