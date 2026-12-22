package it.maicol07.gamerlogue.services.connectors

import it.maicol07.gamerlogue.data.LibraryEntrySchema.CompletionStatus
import it.maicol07.gamerlogue.services.ExternalGameRef
import it.maicol07.gamerlogue.services.ExternalService
import it.maicol07.gamerlogue.services.IgdbKey
import it.maicol07.gamerlogue.services.MetadataField
import it.maicol07.gamerlogue.services.ReviewChange
import it.maicol07.gamerlogue.services.ServiceConnector
import it.maicol07.gamerlogue.services.StatusChange
import it.maicol07.gamerlogue.services.SyncScripts
import it.maicol07.gamerlogue.services.WebStep
import it.maicol07.gamerlogue.services.WishlistWrite
import it.maicol07.gamerlogue.services.jsonArray
import it.maicol07.gamerlogue.services.refsJson
import it.maicol07.gamerlogue.services.reviewsJson
import it.maicol07.gamerlogue.services.uidJsonArray
import it.maicol07.gamerlogue.services.webProfile
import it.maicol07.gamerlogue.services.webRefs
import it.maicol07.gamerlogue.ui.views.library.GameLibraryStatus

/**
 * Infinite Backlog. A Vue SPA over a same-origin REST API under `/api` (`users/me/complete`,
 * `user_collections`, `user_wishlists`), signed in through a same-origin Keycloak (`/auth`, realm `ib`,
 * public client `web-application`). The SPA sends a Keycloak bearer token it keeps to itself, so the reads
 * get their own: a silent `prompt=none` authorization-code + PKCE round trip through the app's own
 * `/silent-check-sso.html` in a hidden iframe, exactly as keycloak-js does on load.
 *
 * Sign-in opens that same authorization endpoint interactively ([loginUrl]): the Keycloak form, then a
 * redirect to `/silent-check-sso.html#…code=…` once signed in. The SPA has no `/login` route (its router
 * shows a 404 there).
 *
 * Its games are IGDB documents served as-is (`/api/games/slug/hollow-knight` → `id` 14593, IGDB's own), so the
 * game id is the IGDB id ([IgdbKey.GAME_ID]) and matching is exact. Library sync writes through the same
 * `user_collections` calls the site makes (see [statusWrite]); wishlist pushes post `user_wishlists` like its
 * "add to wishlist" button.
 *
 * ponytail: the OIDC endpoints/redirect were checked against the live server; API response shapes are still
 * guessed defensively. Verify live.
 */
class InfiniteBacklogConnector :
    ServiceConnector(ExternalService.INFINITE_BACKLOG, host = "infinitebacklog.net", externalGameSource = 0) {
    override val igdbKey = IgdbKey.GAME_ID

    // A fixed PKCE challenge: this sign-in's code is never exchanged (reads mint their own), Keycloak just
    // needs the request to be complete.
    override val loginUrl = "$AUTH?client_id=$CLIENT&redirect_uri=$SILENT_SSO_ENCODED&state=gamerlogue" +
        "&response_mode=fragment&response_type=code&scope=openid" +
        "&code_challenge=E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM&code_challenge_method=S256"

    override val sessionUrls = listOf(HOME, "https://infinitebacklog.net/auth/realms/ib/")

    // Signed in = Keycloak handed a code back to the app's silent-SSO page (an error, e.g. a cancelled
    // sign-in, lands there too, but without a code).
    override suspend fun isLoggedIn(currentUrl: String) =
        currentUrl.startsWith(SILENT_SSO) && currentUrl.contains("code=")

    override val profile =
        webProfile(
            WebStep(
                HOME,
                SyncScripts.wrap(
                    """
        $API_JS
        let me = await __ibMe();
        let av = me.avatar ? String(me.avatar) : '';
        out = {
            username: me.username || '',
            avatarUrl: !av ? '' : /^\d+$/.test(av) ? 'https://images.infinitebacklog.net/avatars/' + av + '.png' : av,
            profileUrl: me.username ? 'https://infinitebacklog.net/users/' + encodeURIComponent(me.username) : '',
        };
                    """.trimIndent()
                )
            )
        )

    // `status`: noStatus | unplayed | playing | played; `completion`: notStarted | unfinished |
    // campaignCompleted | completed | continuous | dropped. Completion is the finer signal, so it wins.
    override val ownedGames =
        webRefs(
            WebStep(
                HOME,
                SyncScripts.wrap(
                    """
        $API_JS
        let me = await __ibMe();
        let status = function(it) {
            let c = it.completion || it.completion_status || '', s = it.status || '';
            if (c === 'dropped') return 'ABANDONED';
            if (c === 'campaignCompleted' || c === 'completed') return 'COMPLETED';
            if (s === 'playing' || c === 'continuous') return 'PLAYING';
            if (s === 'played' && c === 'unfinished') return 'PAUSED';
            return 'BACKLOG';
        };
        if (!me.id) throw new Error('Infinite Backlog session is missing');
        out = (await __ibPages('/api/user_collections?user_id=' + me.id)).map(function(it) {
            let ref = { uid: __ibUid(it), name: __ibName(it), status: status(it) };
            // A completed game's level: the campaign, or everything.
            let c = it.completion || it.completion_status || '';
            if (c === 'campaignCompleted') ref.completion = 'MAIN_STORY';
            if (c === 'completed') ref.completion = 'FULL_100';
            // Minutes (the site's own filters turn hours into `playtime_min`/`_max` × 60).
            if (Number(it.playtime) > 0) ref.playedMinutes = Number(it.playtime);
            // The site stores IGDB platform ids outright.
            if (Number(it.platform_id) > 0) ref.platformIds = [Number(it.platform_id)];
            if (/^\d{4}-\d{2}-\d{2}/.test(it.completion_date || '')) ref.endDate = String(it.completion_date).slice(0, 10);
            // The day the user says they bought it, else when the entry was created.
            ref.addedDate = __glDate(it.purchase_date) || __glDate(it.created_at);
            ref.updatedDate = __glDate(it.updated_at);
            // The user's rating, 1–10 (half stars), embedded in the entry as the site's `ratings` record (`score`)
            // or as the bare value.
            let score = Number(it.rating && typeof it.rating === 'object' ? it.rating.score : it.rating);
            if (score >= 1 && score <= 10) ref.rating = Math.round(score * 10);
            return ref;
        });
        // Reviews are their own resource (`GET /reviews?user_id=`, as the profile's reviews page loads them), HTML
        // with an optional title. Best effort: a failure leaves the library read whole.
        try {
            let byGame = {};
            out.forEach(function(ref) { byGame[ref.uid] = ref; });
            for (let offset = 0; offset < 5000; offset += 50) {
                let page = await __ibGet('/api/reviews?user_id=' + me.id + '&limit=50&offset=' + offset);
                let reviews = __ibList(page || []);
                reviews.forEach(function(rv) {
                    let ref = byGame[String((rv.game && rv.game.id) || rv.game_id)];
                    let html = (rv.title ? '<p><strong>' + rv.title + '</strong></p>' : '') + (rv.content || '');
                    let text = __glHtmlText(html);
                    if (ref && text) ref.review = text;
                });
                if (reviews.length < 50) break;
            }
        } catch (e) {
            console.log('[GL] infinite backlog reviews failed: ' + e);
        }
                    """.trimIndent()
                )
            )
        )

    // Every status of ours has a status + completion pair, the same ones the library read maps back.
    // OWNED has no counterpart on this tracker: such a game stays out of the sync.
    override val syncStatuses = GameLibraryStatus.entries.toSet() - GameLibraryStatus.OWNED

    // `campaignCompleted` and `completed`: the site has no level for the side content alone.
    override val syncCompletions = setOf(CompletionStatus.MAIN_STORY, CompletionStatus.FULL_100)

    // Only a manual play time can be set: a synced or play-log one is recomputed by the site. The finish day isn't
    // written: its stored form is unknown (`completion_date` was empty in every probed entry).
    override val writableMetadata = setOf(MetadataField.PLAY_TIME)

    // What the site's own forms send. An update re-sends the whole stored entry (`GET user_collections?
    // game_id=`, as the edit page loads it) with only status + completion changed, so playtimes, sessions and
    // notes stay; an add posts the site's quick-add defaults, on the user's platform (skipped when unknown:
    // the site would ask for one too).
    override val statusWrite: (List<StatusChange>) -> WebStep = { changes ->
        WebStep(
            HOME,
            SyncScripts.wrap(
                """
            $API_JS
            let me = await __ibMe();
            // A completed game takes Gamerlogue's level when it has one, else keeps the site's.
            let target = function(to, current, level) {
                if (to === 'BACKLOG') return ['unplayed', 'notStarted'];
                if (to === 'PLAYING') return ['playing', current === 'continuous' ? 'continuous' : 'unfinished'];
                if (to === 'PAUSED') return ['played', 'unfinished'];
                if (to === 'COMPLETED') {
                    let full = level ? level === 'FULL_100' : current === 'completed';
                    return ['played', full ? 'completed' : 'campaignCompleted'];
                }
                return ['played', 'dropped'];
            };
            const changes = ${changes.jsonArray()};
            out = [];
            for (const [n, c] of changes.entries()) {
                if (__glCancelled()) break;
                __glProgress(n, changes.length);
                if (!me.id) break;
                // The entry's own game id (an edition entry differs from the base game); `entry-N` uids aren't ids.
                let id = /^\d+$/.test(c.uid || '') ? Number(c.uid) : c.gameId;
                let found = await __ibGet('/api/user_collections?user_id=' + me.id + '&game_id=' + id);
                // A failed lookup (429/5xx/expired token) is not "no entry": creating one then would duplicate it.
                if (found === null) continue;
                let entry = __ibList(found)[0];
                let ok;
                if (entry) {
                    let [status, completion] = target(c.to, entry.completion, c.completion);
                    let body = Object.assign({}, entry, { status: status, completion: completion });
                    let time = c.playedMinutes && entry.playtime_type === 'manual';
                    if (time) body.playtime = c.playedMinutes;
                    // A change that is only a play time the site computes itself (synced, or from the play log) has
                    // nothing to save: the site owns that value, so it counts as settled rather than unconfirmed.
                    if (c.from === c.to && !c.completion && !time) {
                        out.push({ uid: String(id), name: c.name, gameId: c.gameId });
                        continue;
                    }
                    ok = await __ibSend('PUT', '/api/user_collections/' + entry.id, body);
                } else if (c.platformIds.length) {
                    let [status, completion] = target(c.to, '', c.completion);
                    ok = await __ibSend('POST', '/api/user_collections', {
                        game_id: id, edition_id: null, status: status, completion: completion,
                        digital_store: null, ownership: 'owned', physical: true, playtime_type: 'manual',
                        platform_id: c.platformIds[0],
                    });
                }
                if (ok) out.push({ uid: String(id), name: c.name, gameId: c.gameId });
            }
                """.trimIndent()
            )
        )
    }

    // The site's own delete call, on every collection entry of the game (looked up as the edit page does); an
    // `entry-N` uid names the entry itself. A game with no entry left is already removed.
    override val reviewRatingStep = 10

    // As the site's forms do: the rating is its own record (`/ratings`, 1–10 half stars, one per user and game), the
    // review another (`/reviews`, published, HTML), which the site takes only from 800 characters and with a score:
    // a shorter text sends just the rating. A new review takes its platform and completion from the collection entry.
    override val reviewWrite: (List<ReviewChange>) -> WebStep = { changes ->
        WebStep(
            HOME,
            SyncScripts.wrap(
                """
                $API_JS
                let me = await __ibMe();
                if (!me.id) throw new Error('Infinite Backlog session is missing');
                const changes = ${changes.reviewsJson()};
                out = [];
                for (const [n, c] of changes.entries()) {
                    if (__glCancelled()) break;
                    __glProgress(n, changes.length);
                    let id = /^\d+$/.test(c.uid) ? Number(c.uid) : c.gameId;
                    let score = c.rating ? Math.max(1, Math.round(c.rating / 10)) : null;
                    // No rating yet answers 200 with an empty body.
                    let rating = await __ibGet('/api/ratings?user_id=' + me.id + '&game_id=' + id).catch(function() {
                        return null;
                    });
                    let ok = true;
                    if (score && rating && rating.id) ok = await __ibSend('PUT', '/api/ratings/' + rating.id, { score: score });
                    else if (score) ok = await __ibSend('POST', '/api/ratings', { game_id: id, score: score });
                    else if (rating && rating.id) ok = await __ibSend('DELETE', '/api/ratings/' + rating.id);
                    let parts = __glReviewParts(c.text);
                    if (ok && parts.body.trim()) {
                        if (parts.body.length < 800) {
                            __glSkip(c.name, 'TEXT_TOO_SHORT');
                        } else if (score) {
                            let entry = __ibList(await __ibGet('/api/user_collections?user_id=' + me.id + '&game_id=' + id))[0] || {};
                            let mine = await __ibGet('/api/reviews?user_id=' + me.id + '&game_id=' + id + '&limit=1&offset=0');
                            let existing = __ibList(mine || [])[0];
                            let review = {
                                game_id: id, platform_id: entry.platform_id, language: (navigator.language || 'en').slice(0, 2),
                                published: true, mature_content: false, completion: entry.completion || 'unfinished',
                                spoilers: false, score: score, title: parts.title, content: __glMdHtml(parts.body),
                            };
                            ok = existing ? await __ibSend('PUT', '/api/reviews/' + existing.id, review)
                                : await __ibSend('POST', '/api/reviews/', review);
                        }
                    }
                    if (ok) out.push({ uid: c.uid, name: c.name, gameId: c.gameId });
                    else __glSkip(c.name, 'REJECTED');
                }
                """.trimIndent()
            ),
        )
    }

    override val statusRemove: (List<ExternalGameRef>) -> WebStep = { refs ->
        WebStep(
            HOME,
            SyncScripts.wrap(
                """
            $API_JS
            let me = await __ibMe();
            if (!me.id) throw new Error('Infinite Backlog session is missing');
            const refs = ${refs.refsJson()};
            out = [];
            for (const [n, r] of refs.entries()) {
                if (__glCancelled()) break;
                __glProgress(n, refs.length);
                let m = /^entry-(\d+)$/.exec(r.uid);
                let ids = m ? [m[1]] : null;
                if (!ids) {
                    let found = await __ibGet('/api/user_collections?user_id=' + me.id + '&game_id=' + r.uid);
                    // A failed lookup is not "no entry": the game may still be there.
                    if (found === null) continue;
                    ids = __ibList(found).map(function(e) { return e.id; });
                }
                let ok = true;
                for (const id of ids) ok = (await __ibSend('DELETE', '/api/user_collections/' + id)) && ok;
                if (ok) out.push({ uid: r.uid, name: r.name, gameId: r.gameId });
            }
                """.trimIndent()
            )
        )
    }

    // The site's own "remove from wishlist" call, by game id.
    override val wishlistRemove: (ExternalGameRef) -> WebStep = { ref ->
        WebStep(
            HOME,
            SyncScripts.wrap(
                """
            $API_JS
            const id = ${listOf(ref).uidJsonArray()}[0];
            out = (await __ibSend('DELETE', '/api/user_wishlists/game/' + id)) ? [{ uid: id, name: '' }] : [];
                """.trimIndent()
            )
        )
    }

    // The site's own "add to wishlist" call: the IGDB id is the game id.
    override val wishlistWrite = WishlistWrite.ById { ids ->
        WebStep(
            HOME,
            SyncScripts.wrap(
                """
            $API_JS
            const ids = $ids;
            out = [];
            for (const [n, id] of ids.entries()) {
                if (__glCancelled()) break;
                __glProgress(n, ids.length);
                if (await __ibSend('POST', '/api/user_wishlists', { game_id: id })) out.push({ uid: String(id), name: '' });
            }
                """.trimIndent()
            )
        )
    }

    override val wishlist =
        webRefs(
            WebStep(
                HOME,
                SyncScripts.wrap(
                    """
        $API_JS
        let me = await __ibMe();
        if (!me.id) throw new Error('Infinite Backlog session is missing');
        out = (await __ibPages('/api/user_wishlists?user_id=' + me.id)).map(function(it) {
            return { uid: __ibUid(it), name: __ibName(it) };
        });
                    """.trimIndent()
                )
            )
        )

    private companion object {
        const val HOME = "https://infinitebacklog.net/"
        const val AUTH = "https://infinitebacklog.net/auth/realms/ib/protocol/openid-connect/auth"
        const val TOKEN = "https://infinitebacklog.net/auth/realms/ib/protocol/openid-connect/token"
        const val CLIENT = "web-application"
        const val SILENT_SSO = "https://infinitebacklog.net/silent-check-sso.html"
        const val SILENT_SSO_ENCODED = "https%3A%2F%2Finfinitebacklog.net%2Fsilent-check-sso.html"

        // __ibToken: Keycloak's silent check-sso. The hidden iframe lands on /silent-check-sso.html, which posts
        // its own URL (with `code=` or `error=login_required` in the fragment) to the parent; the code is then
        // exchanged with the PKCE verifier for an access token, cached for the rest of the script.
        val API_JS = """
            let __ibBearer = null;
            async function __ibToken() {
                if (__ibBearer !== null) return __ibBearer;
                let b64 = function(buf) {
                    return btoa(String.fromCharCode.apply(null, new Uint8Array(buf)))
                        .replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
                };
                let verifier = b64(crypto.getRandomValues(new Uint8Array(48)));
                let challenge = b64(await crypto.subtle.digest('SHA-256', new TextEncoder().encode(verifier)));
                let frame = document.createElement('iframe');
                frame.style.display = 'none';
                let landed = new Promise(function(resolve) {
                    let onMessage = function(e) {
                        if (e.origin !== location.origin || e.source !== frame.contentWindow) return;
                        window.removeEventListener('message', onMessage);
                        resolve(String(e.data));
                    };
                    window.addEventListener('message', onMessage);
                    setTimeout(function() { resolve(''); }, 15000);
                });
                frame.src = '$AUTH?client_id=$CLIENT&redirect_uri=$SILENT_SSO_ENCODED&state=gamerlogue' +
                    '&response_mode=fragment&response_type=code&scope=openid&prompt=none' +
                    '&code_challenge=' + challenge + '&code_challenge_method=S256';
                document.body.appendChild(frame);
                let href = await landed;
                frame.remove();
                let code = new URLSearchParams(href.split('#')[1] || '').get('code');
                __ibBearer = '';
                if (code) {
                    let r = await fetch('$TOKEN', {
                        method: 'POST',
                        headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
                        body: new URLSearchParams({ grant_type: 'authorization_code', client_id: '$CLIENT',
                            code: code, redirect_uri: '$SILENT_SSO', code_verifier: verifier }),
                    });
                    __ibBearer = r.ok ? ((await r.json()).access_token || '') : '';
                }
                console.log('[GL] infinite backlog token=' + (__ibBearer ? 'yes' : 'no'));
                return __ibBearer;
            }
            async function __ibGet(url) {
                let token = await __ibToken();
                let r = await fetch(url, { credentials: 'include', headers: token ? { Authorization: 'Bearer ' + token } : {} });
                return r.ok ? r.json() : null;
            }
            async function __ibSend(method, url, body) {
                let token = await __ibToken();
                let r = await fetch(url, {
                    method: method,
                    credentials: 'include',
                    headers: Object.assign({ 'Content-Type': 'application/json' },
                        token ? { Authorization: 'Bearer ' + token } : {}),
                    body: JSON.stringify(body),
                });
                return r.ok;
            }
            async function __ibMe() {
                let j = await __ibGet('/api/users/me/complete');
                return (j && (j.user || j.data || j)) || {};
            }
            function __ibList(j) {
                return Array.isArray(j) ? j : (j && (j.data || j.items || j.results)) || [];
            }
            async function __ibPages(base) {
                let all = [], seen = {};
                for (let offset = 0; offset < 20000; offset += 50) {
                    let json = await __ibGet(base + '&limit=50&offset=' + offset);
                    // A failed page must fail the read: a partial library would be treated as the whole one.
                    if (json === null) throw new Error('Infinite Backlog request failed at offset ' + offset);
                    let page = __ibList(json);
                    // Stop when a page brings nothing new, in case the server repeats the last page.
                    let fresh = page.filter(function(it) {
                        let key = it.id !== undefined ? 'id:' + it.id : JSON.stringify(it);
                        if (seen[key]) return false;
                        seen[key] = true;
                        return true;
                    });
                    all = all.concat(fresh);
                    __glProgress(all.length, 0);
                    if (page.length < 50 || !fresh.length) break;
                }
                return all;
            }
            // The game's (= IGDB) id. An entry without one keeps a non-numeric uid, so it falls back to a name
            // match instead of having its own row id taken for an IGDB id.
            function __ibUid(it) {
                let id = (it.game && it.game.id) || it.game_id;
                return id ? String(id) : 'entry-' + it.id;
            }
            function __ibName(it) { return (it.game && (it.game.name || it.game.title)) || it.name || it.title || ''; }
        """.trimIndent()
    }
}
