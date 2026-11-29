package it.maicol07.gamerlogue.services.connectors

import it.maicol07.gamerlogue.services.ExternalService
import it.maicol07.gamerlogue.services.ReviewChange
import it.maicol07.gamerlogue.services.ServiceConnector
import it.maicol07.gamerlogue.services.SyncScripts
import it.maicol07.gamerlogue.services.WebStep
import it.maicol07.gamerlogue.services.reviewsJson
import it.maicol07.gamerlogue.services.webProfile
import it.maicol07.gamerlogue.services.webRefs

/**
 * Metacritic, review only: the user's game scores (0–10) and reviews. Accounts are Fandom's: the session is cookies on
 * `backend.metacritic.com` (`POST users/metacritic/session/load` → `data.item.session.account`), and the profile's
 * ratings tab reads `GET reviews/metacritic/user/private/{userName}/web` (`data.items[]`: `reviewedProduct`, `score`).
 * A game's uid is its slug, the one its product page (`composer/metacritic/pages/games/{slug}/web`) and search
 * (`finder/metacritic/search/{name}/web`) use; IGDB has no Metacritic source, so games match by name.
 *
 * Writes don't go through that backend: the review form calls the Firebase function `mcConsumedAddRequestedUdsApiProxy`
 * (project `player1-uds-prod`, default region) with the signed-in Firebase user's ID token and a `consumed-added`
 * event, one `consumed` per game (the id of the platform's game, `gameTaxonomy.game.id`; type; 0–10 `rating`; plain
 * `review` of at least 75 characters; the product's `gameTaxonomy` flattened into `game_*_mco_*` fields). A score is
 * required; a shorter text sends the score alone.
 *
 * ponytail: everything here comes from the site's bundle, not a signed-in session (the review text field of the ratings
 * list and the Firebase token's storage are guessed defensively); the write is best effort. Verify live.
 */
class MetacriticConnector :
    ServiceConnector(ExternalService.METACRITIC, host = "www.metacritic.com", externalGameSource = 0) {
    // Sign-in is a modal; the marker keeps this page a "login page" until the session exists.
    override val loginUrl = "$HOME?signin"

    override val sessionUrls = listOf(HOME, BACKEND, "https://auth.fandom.com/")

    // Fandom's sign-in pages name metacritic.com in their redirect parameters: only the site itself counts.
    override suspend fun isLoggedIn(currentUrl: String) =
        currentUrl.startsWith(HOME) && !currentUrl.contains("signin")

    // Signing in only closes the modal, which the WebView doesn't report: leave once the session has an account.
    override val loginTriggerScript = SyncScripts.leaveLoginWhenSignedIn(
        "fetch('$SESSION', { method: 'POST', credentials: 'include' }).then(r => r.ok ? r.json() : {})" +
            ".then(j => !!(j.data && j.data.item && j.data.item.session && j.data.item.session.account))",
        target = HOME,
    )

    override val reviewRatingStep = 10

    override val canAddReviews = true

    override val profile =
        webProfile(
            WebStep(
                HOME,
                SyncScripts.wrap(
                    """
                    $API_JS
                    let me = await __mcAccount();
                    out = {
                        username: me.userName || '',
                        avatarUrl: me.avatarUrl || me.avatar || '',
                        profileUrl: me.userName ? 'https://www.metacritic.com/user/' + encodeURIComponent(me.userName) + '/' : '',
                    };
                    """.trimIndent()
                )
            )
        )

    override val ownedGames =
        webRefs(
            WebStep(
                HOME,
                SyncScripts.wrap(
                    """
                    $API_JS
                    let me = await __mcAccount();
                    if (!me.userName) throw new Error('Metacritic session is missing');
                    out = [];
                    for (let offset = 0; offset < 10000; offset += 50) {
                        let page = await __mcGet('reviews/metacritic/user/private/' + encodeURIComponent(me.userName) +
                            '/web?filterByType=games&sort=consumed&orderType=desc&limit=50&offset=' + offset);
                        let items = (page && page.data && page.data.items) || [];
                        items.forEach(function(it) {
                            let p = it.reviewedProduct || {};
                            let slug = p.slug || ((p.url || '').match(/^\/game\/([^\/?#]+)/) || [])[1];
                            if (!slug) return;
                            let ref = { uid: slug, name: p.title || '' };
                            let score = Number(it.score);
                            if (it.score !== null && it.score !== undefined && score >= 0 && score <= 10) ref.rating = Math.round(score * 10);
                            let text = String(it.quote || it.review || '').trim();
                            if (text) ref.review = text;
                            out.push(ref);
                        });
                        __glProgress(out.length, (page && page.data && page.data.totalResults) || 0);
                        if (items.length < 50) break;
                    }
                    """.trimIndent()
                )
            )
        )

    override val reviewWrite: (List<ReviewChange>) -> WebStep = { changes ->
        WebStep(
            HOME,
            SyncScripts.wrap(
                """
                $API_JS
                let token = await __mcIdToken();
                if (!token) throw new Error('Metacritic Firebase session is missing');
                const changes = ${changes.reviewsJson()};
                let key = function(s) { return String(s || '').toLowerCase().replace(/[^a-z0-9]+/g, ''); };
                out = [];
                for (const [n, c] of changes.entries()) {
                    if (__glCancelled()) break;
                    __glProgress(n, changes.length);
                    if (c.rating === null || c.rating === undefined) { __glSkip(c.name, 'REJECTED'); continue; }
                    try {
                        let slug = c.uid;
                        if (!slug) {
                            let found = await __mcGet('finder/metacritic/search/' + encodeURIComponent(c.name) +
                                '/web?mcoTypeId=13&limit=10&offset=0');
                            let hit = ((found && found.data && found.data.items) || [])
                                .find(function(h) { return key(h.title) === key(c.name); });
                            slug = hit && hit.slug;
                        }
                        if (!slug) { __glSkip(c.name, 'NOT_FOUND'); continue; }
                        let page = await __mcGet('composer/metacritic/pages/games/' + encodeURIComponent(slug) + '/web?contentOnly=true');
                        let product = ((page && page.components) || []).find(function(x) {
                            return x && x.meta && x.meta.componentName === 'product';
                        });
                        let item = product && product.data && product.data.item;
                        if (!item || !item.id) { __glSkip(c.name, 'NOT_FOUND'); continue; }
                        // The form's fields, its taxonomy flattened as the site does for the product's own platform; the
                        // id is that platform's game (`game.id`), not the title (`item.id`), or nothing is stored.
                        let tx = item.gameTaxonomy || {};
                        if (!tx.game || !tx.game.id) { __glSkip(c.name, 'NOT_FOUND'); continue; }
                        let consumed = {
                            id: tx.game.id, name: item.title || c.name, type: 'game', type_id: item.typeId || 13, active: true,
                            date_created: Date.now(), rating: Math.round(c.rating / 10),
                            game_franchise_mco_ids: (tx.franchises || []).map(function(f) { return f.id; }),
                            game_franchise_mco_names: (tx.franchises || []).map(function(f) { return f.name; }),
                            game_family_mco_id: (tx.family && tx.family.id) || 0,
                            game_family_mco_name: (tx.family && tx.family.name) || '',
                            game_title_mco_id: (tx.title && tx.title.id) || 0,
                            game_title_mco_name: (tx.title && tx.title.name) || '',
                            game_mco_id: (tx.game && tx.game.id) || 0,
                            game_mco_name: (tx.game && tx.game.name) || '',
                            game_platform_mco_id: (tx.platform && tx.platform.id) || 0,
                            game_platform_mco_name: (tx.platform && tx.platform.name) || '',
                        };
                        let text = __glPlainText(c.text);
                        if (text.length >= 75) Object.assign(consumed, { review: text, spoiler: false });
                        else if (text) __glSkip(c.name, 'TEXT_TOO_SHORT');
                        await __mcCall(token, { event: 'consumed-added', consumed: [consumed] });
                        out.push({ uid: slug, name: c.name, gameId: c.gameId });
                    } catch (e) {
                        console.log('[GL] metacritic review failed: ' + e);
                        __glSkip(c.name, 'REJECTED');
                    }
                }
                """.trimIndent()
            )
        )
    }

    private companion object {
        const val HOME = "https://www.metacritic.com/"
        const val BACKEND = "https://backend.metacritic.com/"
        const val SESSION = "${BACKEND}users/metacritic/session/load?udsOrg=fandom"

        /**
         * - `__mcGet(path)`: a backend GET with the session's cookies, as JSON.
         * - `__mcAccount()`: the signed-in account (`userName`, …), `{}` when signed out.
         * - `__mcIdToken()`: the Firebase user's ID token, from the SDK's storage (localStorage or its IndexedDB),
         *   refreshed through Google's token endpoint once expired; null when there is no Firebase user.
         * - `__mcCall(token, payload)`: the review form's callable function, with the site's request fields.
         */
        val API_JS = """
            async function __mcGet(path) {
                let r = await fetch('$BACKEND' + path, { credentials: 'include' });
                if (!r.ok) { let e = new Error('HTTP ' + r.status + ' ' + path); e.status = r.status; throw e; }
                return r.json();
            }
            async function __mcAccount() {
                let r = await fetch('$SESSION', { method: 'POST', credentials: 'include' });
                let j = r.ok ? await r.json() : {};
                return (j.data && j.data.item && j.data.item.session && j.data.item.session.account) || {};
            }
            function __mcIdb(run) {
                return new Promise(function(ok, ko) { let q = run(); q.onsuccess = function() { ok(q.result); }; q.onerror = function() { ko(q.error); }; });
            }
            async function __mcAuthUser() {
                for (let i = 0; i < localStorage.length; i++) {
                    let k = localStorage.key(i);
                    if (k.indexOf('firebase:authUser:') === 0) return JSON.parse(localStorage.getItem(k));
                }
                let db = await __mcIdb(function() { return indexedDB.open('firebaseLocalStorageDb'); });
                if (!db.objectStoreNames.contains('firebaseLocalStorage')) return null;
                let all = await __mcIdb(function() {
                    return db.transaction('firebaseLocalStorage').objectStore('firebaseLocalStorage').getAll();
                });
                let hit = all.find(function(e) { return String(e.fbase_key || '').indexOf('firebase:authUser:') === 0; });
                return hit ? hit.value : null;
            }
            async function __mcIdToken() {
                let user = await __mcAuthUser();
                let sts = user && user.stsTokenManager;
                if (!sts) return null;
                if (sts.accessToken && Number(sts.expirationTime) > Date.now() + 60000) return sts.accessToken;
                let r = await fetch('https://securetoken.googleapis.com/v1/token?key=' + encodeURIComponent(user.apiKey), {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
                    body: 'grant_type=refresh_token&refresh_token=' + encodeURIComponent(sts.refreshToken),
                });
                return r.ok ? (await r.json()).id_token : null;
            }
            async function __mcCall(token, payload) {
                let data = Object.assign({ edition: 'us', environment: 'prod', platform: 'web', site: 'mc' }, payload);
                let r = await fetch('https://us-central1-player1-uds-prod.cloudfunctions.net/mcConsumedAddRequestedUdsApiProxy', {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json', Authorization: 'Bearer ' + token },
                    body: JSON.stringify({ data: JSON.stringify(data) }),
                });
                let j = await r.json().catch(function() { return {}; });
                if (!r.ok || j.error) throw new Error('Metacritic write failed: HTTP ' + r.status + ' ' + JSON.stringify(j.error || ''));
                return j.result;
            }
        """.trimIndent()
    }
}
