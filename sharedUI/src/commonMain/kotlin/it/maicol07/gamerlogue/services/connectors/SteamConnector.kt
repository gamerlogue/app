package it.maicol07.gamerlogue.services.connectors

import it.maicol07.gamerlogue.services.ExternalGameRef
import it.maicol07.gamerlogue.services.ExternalService
import it.maicol07.gamerlogue.services.ReviewChange
import it.maicol07.gamerlogue.services.ServiceConnector
import it.maicol07.gamerlogue.services.SyncScripts
import it.maicol07.gamerlogue.services.WebStep
import it.maicol07.gamerlogue.services.WishlistWrite
import it.maicol07.gamerlogue.services.reviewsJson
import it.maicol07.gamerlogue.services.uidJsonArray
import it.maicol07.gamerlogue.services.webProfile
import it.maicol07.gamerlogue.services.webRefs

/**
 * Steam — everything runs on the **store** domain (single login, no cross-domain SSO).
 *
 * Owned games: the modern games page is a React SPA (no `rgGames`) and the legacy `?xml=1` feed is
 * gone, so we use the official WebAPI `IPlayerService/GetOwnedGames` (appid + name in one call). The
 * access token comes from the store's own `pointssummary/ajaxgetasyncconfig`; the steamid is decoded
 * from that token's JWT `sub` claim. Wishlist read reuses the same token (GetWishlist + GetItems);
 * wishlist writes use the store endpoint directly.
 */
class SteamConnector : ServiceConnector(
    service = ExternalService.STEAM,
    host = "store.steampowered.com",
    externalGameSource = 1,
    storeUrlTemplate = "https://store.steampowered.com/app/{id}",
) {
    override val loginUrl = "https://store.steampowered.com/login/"

    // The login cookie (steamLoginSecure) is set on both the store and community origins.
    override val sessionUrls = listOf("https://store.steampowered.com/", "https://steamcommunity.com/")

    override fun uidFromUrl(url: String) = Regex("/app/(\\d+)").find(url)?.groupValues?.get(1)

    // The store WebAPI token isn't valid for ISteamUser/GetPlayerSummaries (that needs a publisher key),
    // and fetching the community XML fails (the /my redirect goes cross-origin). Instead, navigate top-level
    // to the community profile page (/my resolves to the logged-in profile) and read the data Steam puts
    // inline: g_rgProfileData (persona name + profile URL) and the avatar <img> in the profile header.
    override val profile =
        webProfile(
            WebStep(
                "https://steamcommunity.com/my/",
                SyncScripts.wrap(
                    """
        let d = window.g_rgProfileData || {};
        let img = document.querySelector('.playerAvatarAutoSizeInner img, .playerAvatar img, .profile_header .playerAvatar img');
        out = {
            username: d.personaname || '',
            avatarUrl: img ? (img.getAttribute('src') || '') : '',
            profileUrl: d.url || (d.steamid ? 'https://steamcommunity.com/profiles/' + d.steamid : ''),
        };
        console.log('[GL] steam profile user=' + out.username + ' at ' + location.href);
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
        console.log('[GL] steam readOwned at ' + location.href);
        $TOKEN_PREAMBLE
        if (token && steamid) {
            let u = 'https://api.steampowered.com/IPlayerService/GetOwnedGames/v1/?access_token='
                + encodeURIComponent(token) + '&steamid=' + steamid
                + '&include_appinfo=1&include_played_free_games=1&format=json';
            let r = await fetch(u, { credentials: 'omit' });
            console.log('[GL] api status ' + r.status);
            let j = await r.json();
            let games = (j && j.response && j.response.games) || [];
            // `playtime_forever` is the account's total play time, in minutes.
            out = games.map(g => Object.assign({ uid: String(g.appid), name: g.name || '' },
                g.playtime_forever > 0 ? { playedMinutes: g.playtime_forever } : {}));
            console.log('[GL] api games=' + out.length);
            // The user's reviews of their games, as the store's "your review" box asks for them; best effort, so a
            // failure leaves the library read whole. Only the text: a thumbs up/down isn't a score.
            let byApp = {};
            out.forEach(function(ref) { byApp[ref.uid] = ref; });
            try {
                for (let i = 0; i < out.length; i += 50) {
                    let input = { requests: out.slice(i, i + 50).map(ref => ({ steamid: steamid, appid: Number(ref.uid) })) };
                    let rr = await fetch('https://api.steampowered.com/IUserReviewsService/GetIndividualRecommendations/v1/'
                        + '?access_token=' + encodeURIComponent(token)
                        + '&input_json=' + encodeURIComponent(JSON.stringify(input)), { credentials: 'omit' });
                    if (!rr.ok) throw new Error('HTTP ' + rr.status);
                    let rj = await rr.json();
                    for (const rec of ((rj && rj.response && rj.response.recommendations) || [])) {
                        let ref = byApp[String(rec.appid)];
                        // BBCode bold and italics as Markdown, the reverse of the review write.
                        if (ref && rec.review) {
                            ref.review = String(rec.review).replace(/\[b\]([\s\S]*?)\[\/b\]/gi, '**${'$'}1**')
                                .replace(/\[i\]([\s\S]*?)\[\/i\]/gi, '*${'$'}1*');
                        }
                    }
                    __glProgress(Math.min(i + 50, out.length), out.length);
                }
            } catch (e) { console.log('[GL] reviews err ' + e); }
        }
                    """.trimIndent()
                )
            )
        )

    override val wishlist =
        webRefs(
            WebStep(
                HOME,
                SyncScripts.wrap(
                    """
        console.log('[GL] steam readWishlist at ' + location.href);
        // Wishlist moved off dynamicstore, so read it from the current WebAPI: GetWishlist gives the
        // appids, GetItems resolves names in bulk. Both use the store WebAPI token (as readOwned) and
        // the steamid decoded from that token's JWT `sub` claim.
        $TOKEN_PREAMBLE
        let ids = [];
        if (token && steamid) {
            let r = await fetch('https://api.steampowered.com/IWishlistService/GetWishlist/v1/?access_token='
                + encodeURIComponent(token) + '&steamid=' + steamid, { credentials: 'omit' });
            console.log('[GL] wishlist status ' + r.status);
            let j = await r.json();
            ids = (((j && j.response && j.response.items) || [])).map(it => String(it.appid));
        }
        console.log('[GL] wishlist ids=' + ids.length);
        let names = {};
        for (let i = 0; token && i < ids.length; i += 100) {
            let chunk = ids.slice(i, i + 100);
            let input = {
                ids: chunk.map(a => ({ appid: Number(a) })),
                context: { language: 'english', country_code: 'US', steam_realm: 1 },
                data_request: { include_basic_info: true },
            };
            try {
                let u = 'https://api.steampowered.com/IStoreBrowseService/GetItems/v1/?access_token='
                    + encodeURIComponent(token) + '&input_json=' + encodeURIComponent(JSON.stringify(input));
                let r = await fetch(u, { credentials: 'omit' });
                let j = await r.json();
                let items = (j && j.response && j.response.store_items) || [];
                for (const it of items) if (it.appid) names[String(it.appid)] = it.name || '';
            } catch (e) { console.log('[GL] names err ' + e); }
        }
        console.log('[GL] wishlist names=' + Object.keys(names).length);
        out = ids.map(id => ({ uid: id, name: names[id] || '' }));
                    """.trimIndent()
                )
            )
        )

    // No score, only a thumbs up or down: the sync sends it as `ReviewChange.recommended`, from the user's threshold.
    override val reviewRatingStep: Int? = null

    // The store's own calls: an existing review (found by GetIndividualRecommendations, like the read) is updated with
    // `userreviews/update/{id}`, keeping its visibility; a new one is posted with `friends/recommendgame`, public as
    // the store's form makes it. A review needs a text and a thumb. Steam answers `success: 84` when writes come too
    // fast: wait and try once more.
    override val reviewWrite: (List<ReviewChange>) -> WebStep = { changes ->
        WebStep(
            HOME,
            SyncScripts.wrap(
                """
                $TOKEN_PREAMBLE
                const changes = ${changes.reviewsJson()};
                if (!token || !steamid) throw new Error('Steam session is missing');
                let input = { requests: changes.map(function(c) { return { steamid: steamid, appid: Number(c.uid) }; }) };
                let mine = {};
                let rr = await fetch('https://api.steampowered.com/IUserReviewsService/GetIndividualRecommendations/v1/'
                    + '?access_token=' + encodeURIComponent(token)
                    + '&input_json=' + encodeURIComponent(JSON.stringify(input)), { credentials: 'omit' });
                (((rr.ok ? await rr.json() : {}).response || {}).recommendations || [])
                    .forEach(function(rec) { mine[String(rec.appid)] = rec; });
                let language = window.g_strLanguage || 'english';
                async function send(url, body) {
                    for (let attempt = 0; attempt < 2; attempt++) {
                        let r = await fetch(url, { method: 'POST', credentials: 'include', body: new URLSearchParams(body) });
                        let j = r.ok ? await r.json().catch(function() { return {}; }) : {};
                        if (j.success !== 84) return j.success === 1 || j.success === true;
                        // Pinged meanwhile, or the step's idle timeout would end it.
                        for (let s = 0; s < 12; s++) { __glProgress(done, changes.length); await __glSleep(5000); }
                    }
                    return false;
                }
                out = [];
                let done = 0;
                for (const [n, c] of changes.entries()) {
                    if (__glCancelled()) break;
                    done = n;
                    __glProgress(n, changes.length);
                    let rec = mine[c.uid];
                    let up = c.recommended !== null && c.recommended !== undefined ? c.recommended : rec && rec.voted_up;
                    if (!c.text || up === undefined) { __glSkip(c.name, 'REJECTED'); continue; }
                    // Steam formats with BBCode: bold and italics carried over.
                    let text = c.text.replace(/\*\*([^*]+)\*\*/g, '[b]${'$'}1[/b]').replace(/\*([^*]+)\*/g, '[i]${'$'}1[/i]');
                    let ok = rec
                        ? await send('/userreviews/update/' + rec.recommendationid, {
                            review_text: text, voted_up: String(up), is_public: String(rec.is_public),
                            language: rec.language || language, received_compensation: rec.received_compensation ? '1' : '0',
                            comments_disabled: String(!!rec.comments_disabled), sessionid: window.g_sessionID || '',
                        })
                        : await send('/friends/recommendgame', {
                            appid: c.uid, steamworksappid: c.uid, comment: text, rated_up: String(up), is_public: 'true',
                            language: language, received_compensation: '0', disable_comments: '0',
                            sessionid: window.g_sessionID || '',
                        });
                    if (ok) out.push({ uid: c.uid, name: c.name, gameId: c.gameId });
                    else __glSkip(c.name, 'REJECTED');
                    await __glSleep(2000);
                }
                """.trimIndent()
            ),
        )
    }

    override val wishlistWrite = WishlistWrite.Batch { refs ->
        WebStep(
            HOME,
            SyncScripts.wrap(
                """
            const ids = ${refs.uidJsonArray()};
            for (const id of ids) {
                const body = new URLSearchParams({ sessionid: window.g_sessionID || '', appid: id });
                await fetch('https://store.steampowered.com/api/addtowishlist',
                    { method: 'POST', body, credentials: 'include' });
            }
            out = ids.map(id => ({ uid: id, name: '' }));
                """.trimIndent()
            )
        )
    }

    // The store's own remove call, the twin of addtowishlist; it answers { success: true }.
    override val wishlistRemove: (ExternalGameRef) -> WebStep = { ref ->
        WebStep(
            HOME,
            SyncScripts.wrap(
                """
            const id = ${listOf(ref).uidJsonArray()}[0];
            const body = new URLSearchParams({ sessionid: window.g_sessionID || '', appid: id });
            let r = await fetch('https://store.steampowered.com/api/removefromwishlist',
                { method: 'POST', body, credentials: 'include' });
            let j = r.ok ? await r.json().catch(function() { return {}; }) : {};
            out = j.success ? [{ uid: id, name: '' }] : [];
                """.trimIndent()
            )
        )
    }

    private companion object {
        const val HOME = "https://store.steampowered.com/"

        // Shared by ownedGames + wishlist: decodes the store WebAPI token (from the site's own
        // pointssummary endpoint) and the steamid from that token's JWT `sub` claim. Leaves `token`
        // and `steamid` in scope for the caller.
        val TOKEN_PREAMBLE = """
            function __b64(s) { s = s.replace(/-/g, '+').replace(/_/g, '/'); while (s.length % 4) s += '='; return atob(s); }
            let token = '';
            try {
                let cr = await fetch('/pointssummary/ajaxgetasyncconfig', { credentials: 'include' });
                let cj = await cr.json();
                token = (cj && cj.data && cj.data.webapi_token) || '';
            } catch (e) { console.log('[GL] token err ' + e); }
            console.log('[GL] token=' + (token ? 'ok' : 'empty'));
            let steamid = '';
            try { steamid = JSON.parse(__b64(token.split('.')[1])).sub || ''; } catch (e) {}
            console.log('[GL] steamid=' + steamid);
        """.trimIndent()
    }
}
