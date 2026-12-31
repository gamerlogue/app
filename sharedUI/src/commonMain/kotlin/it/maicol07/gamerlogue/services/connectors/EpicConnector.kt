package it.maicol07.gamerlogue.services.connectors

import it.maicol07.gamerlogue.services.EpicApi
import it.maicol07.gamerlogue.services.ExternalGameRef
import it.maicol07.gamerlogue.services.ExternalService
import it.maicol07.gamerlogue.services.ServiceConnector
import it.maicol07.gamerlogue.services.ServiceProfile
import it.maicol07.gamerlogue.services.SyncScripts
import it.maicol07.gamerlogue.services.WebStep
import it.maicol07.gamerlogue.services.WishlistWrite
import it.maicol07.gamerlogue.services.apiProfile
import it.maicol07.gamerlogue.services.apiRefs
import it.maicol07.gamerlogue.services.uidJsonArray
import it.maicol07.gamerlogue.services.webRefs
import kotlinx.serialization.json.Json

/**
 * Epic Games Store.
 *
 * Epic redirects its landing pages across subdomains (www → store, account → accounts), so any
 * cross-origin `fetch` from an injected script hits CORS. Profile and owned games use the API path
 * (like PSN/Xbox): the WebView only navigates to the `id/api/redirect` JSON endpoint to grab a launcher
 * authorization code, then [EpicApi] exchanges it and reads the identity + library from Kotlin
 * (off-WebView, no CORS); the token response already carries the displayName, so the profile needs no
 * extra call. The wishlist is store-only (not reachable with the launcher token), so it's read via the
 * store's GraphQL POSTed same-origin from a store page, and written per-game by opening each product
 * page and clicking its bookmark button (like PSN).
 */
class EpicConnector(api: EpicApi) :
    ServiceConnector(ExternalService.EPIC, host = "epicgames.com", externalGameSource = 26) {
    override val loginUrl = "https://www.epicgames.com/id/login"

    override val sessionUrls = listOf("https://www.epicgames.com/", "https://store.epicgames.com/")

    // When an Epic session already exists, the login page becomes an account picker (id/login/switch-account,
    // "Welcome back!") whose remembered accounts are `#account-<id>` tiles. Auto-click the tile when it's the only
    // one, so the user isn't prompted every time; with several, picking is theirs. Older pickers had a
    // "Continue" button instead (text match covers the localized label, e.g. IT "Continua").
    // Fire-and-forget + no-op when neither is present (real first login), so it's safe on any load.
    override val loginTriggerScript = SyncScripts.clickWhenPresent(
        label = "epic account",
        finder = """
            function() {
                let tiles = document.querySelectorAll('[id^="account-"]');
                if (tiles.length === 1) return tiles[0];
                if (tiles.length) return null;
                return Array.prototype.find.call(
                    document.querySelectorAll('button, a'),
                    function(e) { return /continu/i.test(e.textContent || ''); }
                );
            }
        """.trimIndent(),
    )

    // Recognise an Epic store product page (returns its slug) so IGDB `websites` URLs are matched for push.
    override fun uidFromUrl(url: String) =
        Regex("epicgames\\.com/(?:store/)?(?:[a-z]{2}-[A-Z]{2}/)?(?:p|product)/([^/?#]+)")
            .find(url)?.groupValues?.get(1)

    // Strip the `/xx-XX` locale segment so the store redirects to the user's own region.
    override fun normalizePushUrl(url: String) =
        url.replace(Regex("(store\\.epicgames\\.com)/[a-z]{2}-[A-Z]{2}/"), "$1/")

    // Navigate straight to the JSON `id/api/redirect` endpoint and read the code from the body — a
    // `fetch` from any Epic page is cross-origin (CORS-blocked), but a direct navigation is same-origin
    // with the www session cookies. Falls back to a `code=` query param if the endpoint 302-redirects.
    private val credentialStep = WebStep(
        "https://www.epicgames.com/id/api/redirect?clientId=$LauncherClientId&responseType=code",
        SyncScripts.wrap(
            """
            let code = '';
            try {
                let j = JSON.parse(document.body.innerText || '{}');
                code = j.authorizationCode || '';
            } catch (e) {}
            if (!code) code = (location.href.match(/code=([^&]+)/) || [])[1] || '';
            console.log('[GL] epic code=' + (code ? 'ok' : 'empty'));
            out = code;
            """.trimIndent(),
        ),
    )

    // Owned games via the launcher library (the credential is a launcher authorization code).
    override val ownedGames = apiRefs(credentialStep) { code, onSkip -> api.ownedGames(api.token(code).accessToken, onSkip) }

    // The launcher token response includes displayName + account_id, so the profile needs no extra call.
    // Epic's launcher API exposes no avatar URL; profileUrl points at the public store profile page.
    override val profile = apiProfile(credentialStep) { code ->
        val token = api.token(code)
        token.displayName.takeIf { it.isNotBlank() }?.let { name ->
            ServiceProfile(
                username = name,
                avatarUrl = null,
                profileUrl = token.accountId.takeIf { it.isNotBlank() }
                    ?.let { "https://store.epicgames.com/u/$it" },
            )
        }
    }

    // Wishlist read via the store's own GraphQL, POSTed same-origin from a store page (so no CORS and no
    // dependence on the off-screen DOM rendering). The launcher token can't reach it — the wishlist is a
    // store concept — but the store session cookie can. Logs any GraphQL errors (e.g. persisted-query
    // enforcement) for tuning. uid = offerId (name drives the IGDB match, as Epic has no URL template).
    // The store's own wishlist query (a persisted one: the store no longer answers it as plain text), then each offer's
    // title from the catalog, a few at a time.
    override val wishlist = webRefs(
        WebStep(
            WISHLIST_PAGE,
            SyncScripts.wrap(
                """
                $GQL_JS
                let items = await __epWishlist();
                out = [];
                await __glPool(items, 4, async function(e) {
                    let j = await __epGql('query o(${'$'}namespace: String!, ${'$'}id: String!) { Catalog { ' +
                        'catalogOffer(namespace: ${'$'}namespace, id: ${'$'}id) { title } } }',
                        { namespace: e.namespace, id: e.offerId });
                    let title = (((j.data || {}).Catalog || {}).catalogOffer || {}).title || '';
                    if (title) out.push({ uid: String(e.offerId), name: title });
                    __glProgress(out.length, items.length);
                });
                console.log('[GL] epic wishlist games=' + out.length + '/' + items.length);
                """.trimIndent(),
            ),
        ),
    )

    // Push per game: open the product page and click its wishlist toggle. Its label is localized but ends with the game's
    // name (the page's add-ons have toggles too), and `aria-pressed` is its state. An owned game has no toggle: the
    // page's own entitlements call tells it. A page Epic took down answers 404.
    override val wishlistWrite = WishlistWrite.PerGame { storeUrl, name ->
        WebStep(
            storeUrl,
            SyncScripts.wrap(
                """
                const game = ${Json.encodeToString(name)};
                let status = (performance.getEntriesByType('navigation')[0] || {}).responseStatus;
                let toggle = function(pressed) {
                    let title = (document.querySelector('h1') || {}).textContent || '';
                    return Array.prototype.find.call(document.querySelectorAll('button[aria-pressed]'), function(b) {
                        return b.offsetParent !== null && b.getAttribute('aria-pressed') === pressed && !!title.trim() &&
                            (b.getAttribute('aria-label') || '').trim().endsWith(title.trim());
                    });
                };
                let owned = async function() {
                    let state = Array.prototype.map.call(document.scripts, function(s) { return s.textContent; }).join('');
                    let id = function(key) {
                        return (state.match(new RegExp(key + '\\\\*",\\\\*"([0-9a-zA-Z_-]+)')) || [])[1];
                    };
                    let csrf = (document.cookie.match(/(?:^|; )egs-csrf=([^;]*)/) || [])[1];
                    if (!id('offerId') || !id('sandboxId') || !csrf) return false;
                    let r = await fetch('/proxy/api/purchase/offer-entitlements', {
                        method: 'POST',
                        headers: { 'Content-Type': 'application/json', 'X-CSRF-Token': decodeURIComponent(csrf) },
                        credentials: 'include',
                        body: JSON.stringify({ offers: [{ offerId: id('offerId'), sandboxId: id('sandboxId') }] }),
                    });
                    let j = r.ok ? await r.json() : {};
                    return (j.results || []).some(function(o) { return o.status === 'OWNED'; });
                };
                out = [];
                if (status === 404) __glSkip(game, 'DELISTED');
                else if (await owned().catch(function() { return false; })) __glSkip(game, 'ALREADY_PRESENT');
                else {
                    let ok = await __glClickUntil(
                        function() { return toggle('false'); },
                        function() { return !!toggle('true'); },
                        6
                    );
                    if (ok) out = [{ uid: ${Json.encodeToString(storeUrl)}, name: 'added' }];
                }
                console.log('[GL] epic wishlist push added=' + out.length + ' HTTP ' + status + ' ' + location.href);
                """.trimIndent(),
            ),
        )
    }

    // The store's GraphQL, like the read: the entry's namespace from the wishlist (the ref keeps only the offer id),
    // then the remove mutation the wishlist page's Remove button sends. An offer no longer there is already removed.
    override val wishlistRemove: (ExternalGameRef) -> WebStep = { ref ->
        WebStep(
            WISHLIST_PAGE,
            SyncScripts.wrap(
                """
                $GQL_JS
                const id = ${listOf(ref).uidJsonArray()}[0];
                let item = (await __epWishlist()).find(function(e) { return e.offerId === id; });
                let ok = !item;
                if (item) {
                    let j = await __epGql('mutation removeFromWishlistMutation(${'$'}namespace: String!, ' +
                        '${'$'}offerId: String!, ${'$'}operation: RemoveOperation!) { Wishlist { removeFromWishlist(' +
                        'namespace: ${'$'}namespace, offerId: ${'$'}offerId, operation: ${'$'}operation) { success } } }',
                        { namespace: item.namespace, offerId: id, operation: 'REMOVE' });
                    ok = !!(((j.data || {}).Wishlist || {}).removeFromWishlist || {}).success;
                    console.log('[GL] epic wishlist remove ' + id + ' ' + JSON.stringify(j).slice(0, 300));
                }
                out = ok ? [{ uid: id, name: '' }] : [];
                """.trimIndent(),
            ),
        )
    }

    private companion object {
        // Public "fortnitePCGameClient" launcher client id — used to request the authorization code.
        const val LauncherClientId = "34a02cf8f4414e29b15921876da36f9a"

        // The wishlist page: its server-rendered React Query state (`__REACT_QUERY_INITIAL_QUERIES__`) holds the store's
        // own getWishlist query, keyed `["getWishlist", ["accountId", …], "<sha256 of the persisted query>"]`.
        const val WISHLIST_PAGE = "https://store.epicgames.com/wishlist"

        // The getWishlist hash last seen on the wishlist page, for when the page names none (e.g. its state changed shape).
        // ponytail: a stale fallback; the read still throws then (no sync takes it for an empty wishlist).
        const val WISHLIST_QUERY_HASH = "40e7770852757ee6aaa43b0f6fce65de984754e8d32572a1c978910cbf26f02e"

        val GQL_JS = """
            async function __epGql(query, variables) {
                let r = await fetch('https://store.epicgames.com/graphql', {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    credentials: 'include',
                    body: JSON.stringify({ query: query, variables: variables }),
                });
                return r.ok ? r.json() : { errors: ['HTTP ' + r.status] };
            }
            // The persisted getWishlist query's hash, as the wishlist page's own state names it.
            function __epWishlistHash() {
                let m = JSON.stringify(window.__REACT_QUERY_INITIAL_QUERIES__ || {})
                    .match(/\["getWishlist",\[[^\]]*\],"([0-9a-f]{64})"\]/);
                console.log('[GL] epic wishlist hash ' + (m ? 'from page' : 'fallback'));
                return m ? m[1] : '$WISHLIST_QUERY_HASH';
            }
            // offerId + namespace of every wishlist entry.
            async function __epWishlist() {
                let ext = encodeURIComponent(JSON.stringify({ persistedQuery: { version: 1, sha256Hash: __epWishlistHash() } }));
                let r = await fetch('https://store.epicgames.com/graphql?operationName=getWishlist&variables=%7B%7D&extensions=' + ext,
                    { credentials: 'include' });
                let j = r.ok ? await r.json() : {};
                let list = (((j.data || {}).Wishlist || {}).wishlistItems || {}).elements;
                if (!Array.isArray(list)) throw new Error('Epic wishlist query failed: ' + JSON.stringify(j.errors || r.status).slice(0, 200));
                return list;
            }
        """.trimIndent()
    }
}
