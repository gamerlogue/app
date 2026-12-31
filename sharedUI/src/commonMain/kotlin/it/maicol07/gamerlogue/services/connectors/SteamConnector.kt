package it.maicol07.gamerlogue.services.connectors

import it.maicol07.gamerlogue.services.ExternalGameRef
import it.maicol07.gamerlogue.services.ExternalService
import it.maicol07.gamerlogue.services.PC_PLATFORM_NAMES
import it.maicol07.gamerlogue.services.ReviewChange
import it.maicol07.gamerlogue.services.ServiceConnector
import it.maicol07.gamerlogue.services.SyncScripts
import it.maicol07.gamerlogue.services.WebStep
import it.maicol07.gamerlogue.services.WishlistWrite
import it.maicol07.gamerlogue.services.refsJson
import it.maicol07.gamerlogue.services.reviewsJson
import it.maicol07.gamerlogue.services.uidJsonArray
import it.maicol07.gamerlogue.services.webProfile
import it.maicol07.gamerlogue.services.webRefs

/**
 * Steam — one login whose cookie holds on both the store and the community domains.
 *
 * Owned games: the community games page server-renders its react-query state (`#valve-ssr-data`), whose
 * `OwnedGames` query carries appid, name and playtime. Wishlist read: appids from the store's
 * `dynamicstore/userdata`, names from the token-less `IStoreBrowseService/GetItems`; wishlist writes use
 * the store endpoint directly. Reviews: read from the community's list, updated there, created on the store
 * ([reviewCreate]). Since 2026-12 Steam hands web pages no WebAPI token, so none of this uses the WebAPI's own calls.
 */
class SteamConnector : ServiceConnector(
    service = ExternalService.STEAM,
    host = "store.steampowered.com",
    externalGameSource = 1,
    storeUrlTemplate = "https://store.steampowered.com/app/{id}",
) {
    override val platformChoices = PC_PLATFORM_NAMES.keys.toList()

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
                ),
                bounceUrl = COMMUNITY_LOGIN,
            )
        )

    override val ownedGames =
        webRefs(
            WebStep(
                COMMUNITY_GAMES,
                SyncScripts.wrap(
                    """
        $REVIEWS_READ
        $ITEMS_READ
        console.log('[GL] steam readOwned at ' + location.href);
        // The games page server-renders its react-query state: the OwnedGames query holds appid, name and playtime.
        // Hydration drops the tag from the live DOM, so read it from a fresh copy of the page.
        let html = await (await fetch(location.href, { credentials: 'include' })).text();
        let ssr = new DOMParser().parseFromString(html, 'text/html').getElementById('valve-ssr-data');
        if (!ssr) throw new Error('Steam games page without SSR data at ' + location.href);
        let games = null;
        (function find(v) {
            if (games || v === null) return;
            if (typeof v === 'string') {
                if (v[0] === '{' || v[0] === '[') try { find(JSON.parse(v)); } catch (e) {}
                return;
            }
            if (typeof v !== 'object') return;
            if (Array.isArray(v.queryKey) && v.queryKey[0] === 'OwnedGames') { games = v.state && v.state.data; return; }
            Object.values(v).forEach(find);
        })(JSON.parse(ssr.textContent));
        if (!Array.isArray(games)) throw new Error('Steam OwnedGames query not found');
        // `playtime_forever` is the account's total play time, in minutes; `rtime_last_played` is in epoch seconds,
        // 0 when Steam doesn't know.
        out = games.map(g => Object.assign({ uid: String(g.appid), name: g.name || '' },
            g.playtime_forever > 0 ? { playedMinutes: g.playtime_forever } : {},
            g.rtime_last_played > 0 ? { lastPlayedAt: g.rtime_last_played } : {}));
        // The account's apps include demos, playtests, software, videos and soundtracks too.
        let items = await __steamItems(out.map(g => g.uid));
        out = out.filter(function(g) {
            let reason = __steamExclusion(items[g.uid], g.name);
            if (reason) __glSkip(g.name, reason);
            return !reason;
        });
        console.log('[GL] steam games=' + out.length + ' of ' + games.length);
        // The user's reviews, best effort: a failure leaves the library read whole. Only the text: a thumb isn't a score.
        try {
            let reviews = await __steamReviews();
            out.forEach(function(ref) { let r = reviews[ref.uid]; if (r && r.text) ref.review = r.text; });
            console.log('[GL] steam reviews=' + Object.keys(reviews).length);
        } catch (e) { console.log('[GL] steam reviews err ' + e); }
                    """.trimIndent()
                ),
                bounceUrl = COMMUNITY_LOGIN,
            )
        )

    override val wishlist =
        webRefs(
            WebStep(
                HOME,
                SyncScripts.wrap(
                    """
        $ITEMS_READ
        console.log('[GL] steam readWishlist at ' + location.href);
        // The store's own userdata (cookie session, private wishlists included) gives the appids; GetItems, which
        // needs no token, resolves names in bulk. Steam no longer hands web pages a WebAPI token (2026-12).
        // Steam lets the browser cache it for an hour, which would hide the games a sync has just added.
        let ud = await (await fetch('/dynamicstore/userdata/', { credentials: 'include', cache: 'no-store' })).json();
        if (!ud.rgWishlist) throw new Error('Steam userdata without a wishlist (signed out?)');
        let ids = ud.rgWishlist.map(String);
        console.log('[GL] wishlist ids=' + ids.length);
        let items = await __steamItems(ids);
        console.log('[GL] wishlist names=' + Object.keys(items).length);
        out = ids.filter(id => !__steamExclusion(items[id])).map(id => ({ uid: id, name: (items[id] || {}).name || '' }));
                    """.trimIndent()
                )
            )
        )

    // No score, only a thumbs up or down: the sync sends it as `ReviewChange.recommended`, from the user's threshold.
    override val reviewRatingStep: Int? = null

    // An existing review is updated on the community, where the read found its id: `userreviews/update/{id}` with only
    // the text and the thumb keeps its visibility and language. The store can't update one, so new reviews go through
    // [reviewCreate]. Neither origin can call the other's endpoints.
    override val reviewWrite: (List<ReviewChange>) -> WebStep = { changes ->
        WebStep(
            COMMUNITY_REVIEWS,
            SyncScripts.wrap(
                """
                $REVIEWS_READ
                $REVIEWS_WRITE
                let mine = await __steamReviews();
                out = await __steamWriteAll(${changes.reviewsJson()}, async function(c, ping) {
                    let rec = mine[c.uid];
                    let up = c.recommended !== null && c.recommended !== undefined ? c.recommended : rec && rec.up;
                    if (!rec || up === undefined) return false;
                    return __steamSend('/userreviews/update/' + rec.id,
                        { review_text: __steamBbcode(c.text), voted_up: String(up), sessionid: window.g_sessionID || '' }, ping);
                });
                """.trimIndent()
            ),
            bounceUrl = COMMUNITY_LOGIN,
        )
    }

    // A new review is posted with the store's own `friends/recommendgame`, public as its form makes it, in the language
    // the game page's form sets for the account. It needs a thumb.
    override val reviewCreate: (List<ReviewChange>) -> WebStep = { changes ->
        WebStep(
            HOME,
            SyncScripts.wrap(
                """
                $REVIEWS_WRITE
                out = await __steamWriteAll(${changes.reviewsJson()}, async function(c, ping) {
                    if (c.recommended === null || c.recommended === undefined) return false;
                    let page = new DOMParser().parseFromString(
                        await (await fetch('/app/' + c.uid + '/', { credentials: 'include' })).text(), 'text/html');
                    let language = (page.getElementById('ReviewLanguage') || {}).value || 'english';
                    return __steamSend('/friends/recommendgame', {
                        appid: c.uid, steamworksappid: c.uid, comment: __steamBbcode(c.text), rated_up: String(c.recommended),
                        is_public: 'true', language: language, received_compensation: '0', disable_comments: '0',
                        sessionid: window.g_sessionID || '',
                    }, ping);
                });
                """.trimIndent()
            ),
        )
    }

    override val wishlistWrite = WishlistWrite.Batch { refs ->
        WebStep(
            HOME,
            SyncScripts.wrap(
                """
            $ITEMS_READ
            const refs = ${refs.refsJson()};
            const ids = refs.map(r => r.uid);
            const refused = [];
            for (const id of ids) {
                if (__glCancelled()) break;
                // Sent one at a time: without a progress ping a long backlog trips the step's idle timeout.
                __glProgress(out.length, ids.length);
                const body = new URLSearchParams({ sessionid: window.g_sessionID || '', appid: id });
                let r = await fetch('https://store.steampowered.com/api/addtowishlist',
                    { method: 'POST', body, credentials: 'include' });
                let j = r.ok ? await r.json().catch(function() { return null; }) : null;
                if (j && j.success) out.push({ uid: id, name: '' });
                else {
                    refused.push(id);
                    console.log('[GL] steam wishlist add ' + id + ' refused: HTTP ' + r.status + ' ' + JSON.stringify(j));
                }
            }
            // A refusal gives no reason: a game the wishlist holds anyway counts as added; one
            // the account owns or Steam no longer sells is reported as such, the others are logged.
            if (refused.length) try {
                let ud = await (await fetch('/dynamicstore/userdata/', { credentials: 'include', cache: 'no-store' })).json();
                let listed = (ud.rgWishlist || []).map(String);
                let owned = (ud.rgOwnedApps || []).map(String);
                let cookie = (document.cookie.match(/(?:^|; )sessionid=([^;]*)/) || [])[1];
                console.log('[GL] steam wishlist recheck: listed=' + listed.length
                    + ' session matches=' + (!!cookie && cookie === window.g_sessionID));
                let items = await __steamItems(refused);
                for (const id of refused) {
                    let name = refs.find(r => r.uid === id).name, item = items[id];
                    if (listed.includes(id)) out.push({ uid: id, name: '' });
                    else if (owned.includes(id)) __glSkip(name, 'ALREADY_PRESENT');
                    else if (item && (item.success !== 1 || item.unlisted)) __glSkip(name, 'DELISTED');
                    else console.log('[GL] steam wishlist ' + id + ' not listed, ignored=' + (id in (ud.rgIgnoredApps || {})));
                }
            } catch (e) { console.log('[GL] steam wishlist recheck err ' + e); }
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

        // The community's own sign-in, which renews an expired session from the store's and goes on to the page asked.
        const val COMMUNITY_LOGIN = "https://steamcommunity.com/login/"
        const val COMMUNITY_GAMES = "https://steamcommunity.com/my/games/?tab=all"
        const val COMMUNITY_REVIEWS = "https://steamcommunity.com/my/recommended/"

        // Defines `__steamItems(ids)`, the store items by appid (best effort: those of a failed batch are missing, a
        // removed app has no name or type and a `success` other than 1), and `__steamExclusion(item, name)`, the
        // `SkipReason` for an item the store types as something else than a game, else null. The kept types are game 0,
        // mod 2 and DLC 4; demo is 1, software 6, music 11, beta and playtest 12, videos 3 and 7 to 9.
        // An untyped item (delisted) is kept unless its name ends as a demo's, a beta's or a playtest's.
        val ITEMS_READ = """
            async function __steamItems(ids) {
                let found = {};
                for (let i = 0; i < ids.length; i += 100) {
                    let input = {
                        ids: ids.slice(i, i + 100).map(a => ({ appid: Number(a) })),
                        context: { language: 'english', country_code: 'US', steam_realm: 1 },
                        data_request: { include_basic_info: true },
                    };
                    try {
                        let u = 'https://api.steampowered.com/IStoreBrowseService/GetItems/v1/?input_json='
                            + encodeURIComponent(JSON.stringify(input));
                        let j = await (await fetch(u, { credentials: 'omit' })).json();
                        for (const it of (j && j.response && j.response.store_items) || []) {
                            if (it.id) found[String(it.id)] = it;
                        }
                    } catch (e) { console.log('[GL] steam items err ' + e); }
                }
                return found;
            }
            function __steamExclusion(item, name) {
                if (!item || item.type === undefined) {
                    return /\b(beta|demo|playtest)$/i.test((name || '').trim()) ? 'TEST_VERSION' : null;
                }
                if ([0, 2, 4].includes(item.type)) return null;
                return { 1: 'TEST_VERSION', 6: 'SOFTWARE', 12: 'TEST_VERSION' }[item.type] || 'NOT_A_GAME';
            }
        """.trimIndent()

        // Defines `__steamReviews()`, run on a community page: the user's reviews by appid, from the community's paged
        // list, each with its id (the list's per-review controls carry it), thumb and text. Bold and italics come back
        // as Markdown, the reverse of the write. A text the list hides after Steam's automated check is read from the
        // review's own page.
        val REVIEWS_READ = """
            function __steamMarkdown(el) {
                if (!el) return '';
                el.querySelectorAll('br').forEach(function(b) { b.replaceWith('\n'); });
                el.querySelectorAll('b').forEach(function(b) { b.replaceWith('**' + b.textContent + '**'); });
                el.querySelectorAll('i').forEach(function(i) { i.replaceWith('*' + i.textContent + '*'); });
                return el.textContent.trim();
            }
            async function __steamDoc(url) {
                return new DOMParser().parseFromString(await (await fetch(url, { credentials: 'include' })).text(), 'text/html');
            }
            async function __steamReviews() {
                let all = {};
                // A page past the last lists nothing new.
                for (let p = 1; p <= 100; p++) {
                    let found = 0;
                    for (const box of (await __steamDoc('$COMMUNITY_REVIEWS?p=' + p)).querySelectorAll('.review_box')) {
                        let link = box.querySelector('.thumb a');
                        let appid = link && (link.href.match(/recommended\/(\d+)/) || [])[1];
                        let vis = box.querySelector('input[id^="ReviewVisibility"]');
                        if (!appid || !vis || all[appid]) continue;
                        let content = box.querySelector('.content');
                        if (content && content.classList.contains('failed_content_check')) {
                            content = (await __steamDoc(link.href)).getElementById('ReviewText');
                        }
                        all[appid] = {
                            id: vis.id.replace('ReviewVisibility', ''),
                            up: !!box.querySelector('.thumb img[src*="thumbsUp"]'),
                            text: __steamMarkdown(content),
                        };
                        found++;
                    }
                    if (!found) break;
                }
                return all;
            }
        """.trimIndent()

        // Defines `__steamWriteAll(changes, write)`: writes each change that has a text with `write(change, ping)` (true:
        // written), spaced out, and delivers the written refs. `__steamSend` posts a form and tells whether Steam took it;
        // it answers `success: 84` when writes come too fast, so it waits (pinging, or the step's idle timeout would end
        // it) and tries once more. Steam formats with BBCode: bold and italics carried over.
        val REVIEWS_WRITE = """
            function __steamBbcode(t) {
                return t.replace(/\*\*([^*]+)\*\*/g, '[b]${'$'}1[/b]').replace(/\*([^*]+)\*/g, '[i]${'$'}1[/i]');
            }
            async function __steamSend(url, body, ping) {
                for (let attempt = 0; attempt < 2; attempt++) {
                    let r = await fetch(url, { method: 'POST', credentials: 'include', body: new URLSearchParams(body) });
                    let j = r.ok ? await r.json().catch(function() { return {}; }) : {};
                    if (j.success !== 84) return j.success === 1 || j.success === true;
                    for (let s = 0; s < 12; s++) { ping(); await __glSleep(5000); }
                }
                return false;
            }
            // An index loop: the community's review pages load Prototype.js, whose `Array.prototype.entries` is no iterator.
            async function __steamWriteAll(changes, write) {
                let written = [];
                for (let n = 0; n < changes.length; n++) {
                    let c = changes[n];
                    if (__glCancelled()) break;
                    let ping = function() { __glProgress(n, changes.length); };
                    ping();
                    if (c.text && await write(c, ping)) written.push({ uid: c.uid, name: c.name, gameId: c.gameId });
                    else __glSkip(c.name, 'REJECTED');
                    await __glSleep(2000);
                }
                return written;
            }
        """.trimIndent()
    }
}
