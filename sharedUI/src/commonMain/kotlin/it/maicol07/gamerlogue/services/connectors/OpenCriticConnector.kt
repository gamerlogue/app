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
 * OpenCritic, review only: the user's ratings and reviews of games. An Angular app over `api.opencritic.com`, which
 * takes the app's web API key (`Authorization: Bearer base64(key)`) on every call and the signed-in user's token (the
 * `opencritic_usertoken` cookie) as `x-access-token`. The key isn't bundled here: the scripts read it from the app's
 * own `main.*.js`, as the page itself does.
 *
 * The signed-in profile (`GET api/profile`) carries every `gameRatings` entry (`game.{id,name}`, `score` 0–100,
 * `reviewText`); the rating form saves one with `POST` (new) or `PUT` (existing) `api/ratings/game/{id}`, always in
 * score format 19 (half stars, base 20). A score is required, the text is at most 3000 characters, and there is no
 * delete call. IGDB has no OpenCritic source, so games match by name; new reviews find their game by exact title in
 * `api/meta/search`.
 *
 * ponytail: endpoints and payloads come from the site's bundle, not a signed-in session. Verify live.
 */
class OpenCriticConnector :
    ServiceConnector(ExternalService.OPENCRITIC, host = "opencritic.com", externalGameSource = 0) {
    // Sign-in is a modal over any page; the marker keeps this one a "login page" until the session exists.
    override val loginUrl = "$HOME?signin"

    override val sessionUrls = listOf(HOME, "https://api.opencritic.com/")

    // The OAuth providers' pages name opencritic.com in their redirect parameters: only the site itself counts.
    override suspend fun isLoggedIn(currentUrl: String) =
        currentUrl.startsWith(HOME) && !currentUrl.contains("signin")

    // The sign-in runs in a popup whose callback page (`api.opencritic.com/auth/{provider}/callback`) posts the session
    // to its opener, which stores it as cookies. The WebView opens that page in place of the app, so the trigger stores
    // the session there as the app would; then, as after the modal closes, it leaves once the token cookie exists.
    override val loginTriggerScript = """
        (function() {
            let m = location.hostname === 'api.opencritic.com' &&
                document.documentElement.innerHTML.match(/postMessage\('(\{[^']*\})'/);
            let auth = m ? JSON.parse(m[1]) : {};
            if (!auth.token) return;
            let attrs = '; expires=' + new Date(Date.now() + 2592e6).toUTCString() + '; path=/; domain=.opencritic.com; secure';
            document.cookie = 'opencritic_usertoken=' + encodeURIComponent(auth.token) + attrs;
            document.cookie = 'opencritic_userid=' + encodeURIComponent(auth.id) + attrs;
        })();
    """.trimIndent() + "\n" + SyncScripts.leaveLoginWhenSignedIn(
        "Promise.resolve(/(^|; )opencritic_usertoken=[^;]{25,}/.test(document.cookie))",
        target = HOME,
    )

    override val reviewRatingStep = 10

    override val canAddReviews = true

    override val profile = webProfile(
        WebStep(
            HOME,
            SyncScripts.wrap(
                """
                $API_JS
                let me = await __ocApi('GET', 'api/profile');
                out = {
                    username: (me && (me.name || me.slug)) || '',
                    avatarUrl: '',
                    profileUrl: me && me.slug ? '$HOME' + encodeURIComponent(me.slug) + '/ratings' : '',
                };
                """.trimIndent()
            )
        )
    )

    override val ownedGames = webRefs(
        WebStep(
            HOME,
            SyncScripts.wrap(
                """
                $API_JS
                let me = await __ocApi('GET', 'api/profile');
                if (!me) throw new Error('OpenCritic session is missing');
                out = (me.gameRatings || []).filter(function(it) { return it.game && it.game.id; }).map(function(it) {
                    let ref = { uid: String(it.game.id), name: it.game.name || '' };
                    let score = Number(it.score);
                    if (score > 0 && score <= 100) ref.rating = Math.round(score);
                    if (it.reviewText && String(it.reviewText).trim()) ref.review = String(it.reviewText).trim();
                    return ref;
                });
                """.trimIndent()
            )
        )
    )

    // As the rating form does: the stored rating (when there is one) with the new score and text, the game with its
    // platforms' short names, and its lists kept.
    override val reviewWrite: (List<ReviewChange>) -> WebStep = { changes ->
        WebStep(
            HOME,
            SyncScripts.wrap(
                """
                $API_JS
                let me = await __ocApi('GET', 'api/profile');
                if (!me) throw new Error('OpenCritic session is missing');
                const changes = ${changes.reviewsJson()};
                let key = function(s) { return String(s || '').toLowerCase().replace(/[^a-z0-9]+/g, ''); };
                out = [];
                for (const [n, c] of changes.entries()) {
                    if (__glCancelled()) break;
                    __glProgress(n, changes.length);
                    let text = __glPlainText(c.text);
                    // A score is required (half a star at least), and the text has a limit.
                    if (!c.rating || text.length > 3000) { __glSkip(c.name, 'REJECTED'); continue; }
                    try {
                        let id = /^\d+$/.test(c.uid) ? Number(c.uid) : null;
                        if (!id) {
                            let hits = await __ocApi('GET', 'api/meta/search?criteria=' + encodeURIComponent(c.name));
                            let hit = (hits || []).find(function(h) { return h.relation === 'game' && key(h.name) === key(c.name); });
                            id = hit && hit.id;
                        }
                        if (!id) { __glSkip(c.name, 'NOT_FOUND'); continue; }
                        let game = await __ocApi('GET', 'api/game/' + id);
                        let existing = (me.gameRatings || []).find(function(r) { return r.game && r.game.id === id; });
                        let rating = Object.assign({}, existing || {}, {
                            reviewText: text,
                            score: c.rating,
                            scoreFormat: 19,
                            game: {
                                id: id,
                                name: game.name,
                                platforms: (game.Platforms || []).map(function(p) { return p.shortName; }),
                                tags: (existing && existing.game && existing.game.tags) || [],
                            },
                            lists: (existing && existing.lists) || [],
                        });
                        await __ocApi(existing ? 'PUT' : 'POST', 'api/ratings/game/' + id, rating);
                        out.push({ uid: String(id), name: c.name, gameId: c.gameId });
                    } catch (e) {
                        console.log('[GL] opencritic review failed: ' + e);
                        __glSkip(c.name, 'REJECTED');
                    }
                }
                """.trimIndent()
            )
        )
    }

    private companion object {
        const val HOME = "https://opencritic.com/"

        /** `__ocApi(method, path, body?)`: a call to the API as the app makes it, JSON in and out (null when empty). */
        val API_JS = """
            async function __ocKey() {
                if (window.__ocApiKey) return window.__ocApiKey;
                let src = Array.prototype.map.call(document.scripts, function(s) { return s.src; })
                    .find(function(s) { return /\/main\.[0-9a-f]+\.js$/.test(s); });
                if (!src) throw new Error('OpenCritic app bundle not found');
                let m = (await (await fetch(src)).text()).match(/apiKey:"([^"]+)"/);
                if (!m) throw new Error('OpenCritic API key not found');
                return (window.__ocApiKey = m[1]);
            }
            async function __ocApi(method, path, body) {
                let token = (document.cookie.match(/(?:^|; )opencritic_usertoken=([^;]*)/) || [])[1];
                let headers = { Authorization: 'Bearer ' + btoa(await __ocKey()) };
                if (token) headers['x-access-token'] = decodeURIComponent(token);
                if (body) headers['Content-Type'] = 'application/json';
                let r = await fetch('https://api.opencritic.com/' + path, {
                    method: method, headers: headers, body: body ? JSON.stringify(body) : undefined,
                });
                if (!r.ok) { let e = new Error('HTTP ' + r.status + ' ' + path); e.status = r.status; throw e; }
                let t = await r.text();
                return t ? JSON.parse(t) : null;
            }
        """.trimIndent()
    }
}
