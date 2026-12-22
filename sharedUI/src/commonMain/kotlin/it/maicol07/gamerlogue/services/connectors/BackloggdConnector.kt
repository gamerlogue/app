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
 * Backloggd. A Rails/Turbo site with no JSON list API: reads scrape the server-rendered shelf pages
 * (`/u/{user}/games/`, `/u/{user}/wishlist/`) fetched same-origin and parsed with DOMParser.
 *
 * Backloggd's game ids ARE IGDB ids ([IgdbKey.GAME_ID]) — the site is built on IGDB — so matching is exact and
 * the wishlist write needs no store page: `POST /log/` with the IGDB id and the page's CSRF token.
 *
 * ponytail: the selectors/endpoints come from third-party clients (backloggd-mcp, csv importers), not a live
 * session — verify live. `POST /log/` is a toggle, which is safe only because the push skips games already
 * on the wishlist.
 */
class BackloggdConnector : ServiceConnector(ExternalService.BACKLOGGD, host = "backloggd.com", externalGameSource = 0) {
    override val igdbKey = IgdbKey.GAME_ID

    override val loginUrl = "https://backloggd.com/users/sign_in"

    // Turbo can finish the sign-in without a full page load; /settings/ exists only for a signed-in user.
    override val loginTriggerScript = SyncScripts.leaveLoginWhenSignedIn(
        "fetch('/settings/', { credentials: 'include' }).then(r => r.ok)",
        target = HOME,
    )

    // The sign-in path is "sign_in", which the default "signin" marker doesn't catch.
    override suspend fun isLoggedIn(currentUrl: String) =
        super.isLoggedIn(currentUrl) && !currentUrl.contains("sign_in")

    override val profile = webProfile(
        WebStep(
            HOME,
            SyncScripts.wrap(
                """
        $API_JS
        let user = await __blUser();
        let doc = user ? await __glDoc('/u/' + user + '/') : null;
        let og = doc && doc.querySelector('meta[property="og:image"]');
        out = {
            username: user,
            avatarUrl: og ? og.getAttribute('content') || '' : '',
            profileUrl: user ? 'https://backloggd.com/u/' + user + '/' : '',
        };
                """.trimIndent()
            )
        )
    )

    // "games" lists only the played shelf: playing and backlog games have pages of their own.
    // Reviews have pages of their own too (see REVIEWS_JS), and so do the logs (see LOGS_JS).
    override val ownedGames = webRefs(
        WebStep(
            HOME,
            SyncScripts.wrap(shelfScrape(listOf("games", "playing", "backlog"), withStatus = true) + LOGS_JS + REVIEWS_JS),
        ),
    )

    override val wishlist = webRefs(
        WebStep(HOME, SyncScripts.wrap(shelfScrape(listOf("wishlist"), withStatus = false))),
    )

    override val wishlistWrite = WishlistWrite.ById { ids ->
        WebStep(
            HOME,
            SyncScripts.wrap(
                """
            $API_JS
            out = [];
            const ids = $ids;
            for (const [n, id] of ids.entries()) {
                if (__glCancelled()) break;
                __glProgress(n, ids.length);
                if (await __blSet('wishlist', id, true)) out.push({ uid: String(id), name: '' });
            }
                """.trimIndent()
            )
        )
    }

    // The wishlist shelf toggled off, as the add toggled it on.
    override val wishlistRemove: (ExternalGameRef) -> WebStep = { ref ->
        WebStep(
            HOME,
            SyncScripts.wrap(
                """
            $API_JS
            const id = ${listOf(ref).uidJsonArray()}[0];
            out = (await __blSet('wishlist', id, false)) ? [{ uid: id, name: '' }] : [];
                """.trimIndent()
            )
        )
    }

    // Backloggd keeps "playing" and "backlog" as shelves and every finished state under the "played" shelf
    // with a sub-status (completed=0, abandoned=2, shelved=4). The new shelf is switched on before the old one is
    // switched off, so a game is never left on none (which drops its log); a move between played sub-statuses only
    // patches it.
    // OWNED has no counterpart on this tracker: such a game stays out of the sync.
    override val syncStatuses = GameLibraryStatus.entries.toSet() - GameLibraryStatus.OWNED

    // A completed log is the story; "mastered" is 100%. There is no level in between.
    override val syncCompletions = setOf(CompletionStatus.MAIN_STORY, CompletionStatus.FULL_100)

    // The play time lives on the log's playthroughs. The start and finish days don't: the site derives them from
    // the calendar's play dates, which the log save doesn't take.
    override val writableMetadata = setOf(MetadataField.PLAY_TIME)

    override val statusWrite: (List<StatusChange>) -> WebStep = { changes ->
        WebStep(
            HOME,
            SyncScripts.wrap(
                """
            $API_JS
            let played = { COMPLETED: 0, ABANDONED: 2, PAUSED: 4 };
            let shelf = function(s) { return s in played ? 'play' : (s === 'PLAYING' ? 'playing' : 'backlog'); };
            out = [];
            const changes = ${changes.jsonArray()};
            for (const [n, c] of changes.entries()) {
                if (__glCancelled()) break;
                __glProgress(n, changes.length);
                // The tracker entry's own id (an edition entry differs from the base game's IGDB id).
                let id = c.uid || c.gameId;
                let from = c.from ? shelf(c.from) : null, to = shelf(c.to), ok = true;
                if (from !== to) {
                    ok = await __blSet(to, id, true);
                    if (ok && from) ok = await __blSet(from, id, false);
                }
                if (ok && to === 'play') {
                    ok = (await __blSend('PATCH', '/log/status/', 'game_id=' + id + '&status_id=' + played[c.to])).ok;
                }
                if (ok) ok = await __blMeta(id, c);
                if (ok) out.push({ uid: String(id), name: c.name, gameId: c.gameId });
            }
                """.trimIndent()
            )
        )
    }

    // A game on no shelf has no log left: switching off the one it's on removes it.
    override val reviewRatingStep = 10

    // The site's own log editor, which any page can open (`openLogModal`): the rating radios (half stars, the cancel
    // button for none) and the review box, saved as the editor saves them, so the log keeps its status and play data.
    override val reviewWrite: (List<ReviewChange>) -> WebStep = { changes ->
        WebStep(
            HOME,
            SyncScripts.wrap(
                """
                const changes = ${changes.reviewsJson()};
                out = [];
                for (const [n, c] of changes.entries()) {
                    if (__glCancelled()) break;
                    __glProgress(n, changes.length);
                    if (typeof window.openLogModal !== 'function') throw new Error('Backloggd log editor is missing');
                    window.openLogModal(c.uid);
                    let modal = await __glWaitFor(function() {
                        let m = document.querySelector('#journal-game-modal.show');
                        let save = m && m.querySelector('.save-log');
                        return m && m.querySelector('#review') && save && !save.disabled ? m : null;
                    }, 40, 250);
                    if (!modal || !modal.querySelector) { __glSkip(c.name, 'UNREADABLE'); continue; }
                    let stars = c.rating ? Math.round(c.rating / 10) : 0;
                    if (stars > 0) {
                        modal.querySelector('label[for=rating_modal_' + stars + ']').click();
                    } else {
                        let cancel = modal.querySelector('#cancel-journal-rating');
                        if (cancel) cancel.click();
                        modal.querySelectorAll('input[name=rating_modal]').forEach(function(i) { i.checked = false; });
                    }
                    let box = modal.querySelector('#review');
                    box.value = c.text || '';
                    box.dispatchEvent(new Event('input', { bubbles: true }));
                    modal.querySelector('.save-log').click();
                    let closed = await __glWaitFor(function() {
                        return !document.querySelector('#journal-game-modal.show');
                    }, 40, 250);
                    if (closed) out.push({ uid: c.uid, name: c.name, gameId: c.gameId });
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
            let shelf = function(s) {
                return s === 'PLAYING' ? 'playing' : (s === 'BACKLOG' || !s ? 'backlog' : 'play');
            };
            out = [];
            const refs = ${refs.refsJson()};
            for (const [n, r] of refs.entries()) {
                if (__glCancelled()) break;
                __glProgress(n, refs.length);
                if (await __blSet(shelf(r.status), r.uid, false)) out.push({ uid: String(r.uid), name: r.name, gameId: r.gameId });
            }
                """.trimIndent()
            )
        )
    }

    // Every shelf page is the same card grid: `.card.game-cover[game_id]` with the title in the cover's alt
    // and the user's log state in a sibling `#preloaded-log-{id}`, on an inner element whose shelf attributes are
    // timestamps or empty strings (non-empty = on that shelf). Paginated until a page has no new cards; a failed
    // page throws, so the read reports an error instead of a partial library.
    // A script body, for SyncScripts.wrap.
    private fun shelfScrape(shelves: List<String>, withStatus: Boolean) = """
        $API_JS $DATES_JS
        let user = await __blUser();
        out = [];
        let on = function(el, attr) { return !!(el && el.getAttribute(attr)); };
        let status = function(log) {
            if (on(log, 'data-is-playing')) return 'PLAYING';
            if (on(log, 'data-is-play')) {
                let sub = ((log && log.getAttribute('data-status-title')) || '').toLowerCase();
                if (sub.indexOf('abandon') >= 0) return 'ABANDONED';
                if (sub.indexOf('shelve') >= 0) return 'PAUSED';
                // completed / retired (finished an endless game) / plain played
                return 'COMPLETED';
            }
            if (on(log, 'data-is-backlog')) return 'BACKLOG';
            return null;
        };
        if (!user) throw new Error('Backloggd session is missing');
        // A game on several shelves is read once; `onShelf` only tells when a shelf's paginator runs out.
        let seen = {};
        for (const shelf of [${shelves.joinToString { "'$it'" }}]) {
            let onShelf = {};
            for (let page = 1; page <= 200; page++) {
                let doc;
                try {
                    doc = await __glFetchDoc('/u/' + user + '/' + shelf + '/?page=' + page);
                } catch (e) {
                    // Some paginators answer 404 past the last page; that is the end, any other failure is not.
                    if (page > 1 && e.status === 404) break;
                    throw e;
                }
                let added = 0;
                doc.querySelectorAll('.card.game-cover[game_id]').forEach(function(card) {
                    let id = card.getAttribute('game_id');
                    if (onShelf[id]) return;
                    onShelf[id] = true;
                    added++;
                    if (seen[id]) return;
                    seen[id] = true;
                    let img = card.querySelector('img');
                    let ref = { uid: id, name: img ? img.getAttribute('alt') || '' : '' };
                    if ($withStatus) {
                        // The shelf attributes and the user's rating (`data-rating`, half stars, 0 = unrated) sit on the
                        // log's inner element (`[data-log-id]`); older pages put them on the wrapper itself.
                        let wrapper = doc.getElementById('preloaded-log-' + id);
                        let log = wrapper && (wrapper.querySelector('[data-log-id]') || wrapper), st = status(log);
                        // Wishlist-only games belong to the wishlist read, not the tracked library.
                        if (!st) return;
                        ref.status = st;
                        let stars = Number(log.getAttribute('data-rating'));
                        if (stars > 0 && stars <= 10) ref.rating = stars * 10;
                        __blDates(ref, log);
                    }
                    out.push(ref);
                });
                __glProgress(out.length, 0);
                if (!added) break;
            }
        }
    """.trimIndent() + "\n"

    private companion object {
        const val HOME = "https://backloggd.com/"

        // When the game went on each shelf (see shelfScrape): the first is when it was added, the last its latest change.
        val DATES_JS = """
            function __blDates(ref, log) {
                let dates = ['data-is-playing', 'data-is-play', 'data-is-backlog']
                    .map(function(attr) { return __glDate(log.getAttribute(attr)); }).filter(Boolean).sort();
                if (!dates.length) return;
                ref.addedDate = dates[0];
                ref.updatedDate = dates[dates.length - 1];
            }
        """.trimIndent() + "\n"

        // Each logged game's log, `GET /log/edit/{id}` (the JSON the site's log editor loads; one request per game, so
        // backlog games, which have none, are skipped): its playthroughs' platform (an IGDB id), time played, start
        // and finish days, and the "mastered" flag, which is 100% where a plain completion is the story. Best effort:
        // a failed request leaves that game without them.
        val LOGS_JS = """
            try {
                let logged = out.filter(function(ref) { return ref.status && ref.status !== 'BACKLOG'; }), done = 0;
                let day = function(d) { return /^\d{4}-\d{2}-\d{2}${'$'}/.test(d || '') ? d : null; };
                // Two at a time, and a reply that isn't the JSON (the site answers a burst with an HTML page) is
                // asked once more after a pause.
                let fetchLog = async function(uid) {
                    for (let attempt = 0; attempt < 2; attempt++) {
                        let r = await fetch('/log/edit/' + uid, {
                            credentials: 'include',
                            headers: { 'Accept': 'application/json', 'X-Requested-With': 'XMLHttpRequest' },
                        });
                        let j = r.ok ? await r.json().catch(function() { return null; }) : null;
                        if (j) return j;
                        await new Promise(function(done) { setTimeout(done, 3000); });
                    }
                    return null;
                };
                await __glPool(logged, 2, async function(ref) {
                    try {
                        let j = await fetchLog(ref.uid);
                        let log = (j && j.game_log) || {}, runs = Object.values((j && j.playthroughs) || {});
                        let minutes = runs.reduce(function(sum, p) {
                            return sum + (Number(p.hours_played) || 0) * 60 + (Number(p.mins_played) || 0);
                        }, 0) || (Number(log.total_hours) || 0) * 60 + (Number(log.total_minutes) || 0);
                        if (minutes > 0) ref.playedMinutes = minutes;
                        let platforms = runs.map(function(p) { return Number(p.platform || p.played_platform); })
                            .filter(function(id, i, all) { return id > 0 && all.indexOf(id) === i; });
                        if (platforms.length) ref.platformIds = platforms;
                        let starts = runs.map(function(p) { return day(p.start_date); }).filter(Boolean).sort();
                        let ends = runs.map(function(p) { return day(p.finish_date); }).filter(Boolean).sort();
                        if (starts.length) ref.startDate = starts[0];
                        if (ends.length) ref.endDate = ends[ends.length - 1];
                        let mastered = runs.some(function(p) { return p.is_master; });
                        if (mastered) ref.completion = 'FULL_100';
                        else if (log.status === 'completed') ref.completion = 'MAIN_STORY';
                    } catch (e) {
                        console.log('[GL] backloggd log ' + ref.uid + ' failed: ' + e);
                    }
                    __glProgress(++done, logged.length);
                });
            } catch (e) {
                console.log('[GL] backloggd logs failed: ' + e);
            }
        """.trimIndent() + "\n"

        // The user's reviews, `/u/{user}/reviews/?page=N`: each `.review-card` holds its game's cover (`game_id`) and
        // the text as HTML (`.review-body .card-text`, whole even when collapsed). A game logged more than once can
        // have several: the newest, listed first, wins. Best effort: a failed page ends the review reads.
        val REVIEWS_JS = """
            try {
                let byId = {};
                out.forEach(function(ref) { byId[ref.uid] = ref; });
                for (let page = 1; page <= 100; page++) {
                    let doc = await __glFetchDoc('/u/' + user + '/reviews/?page=' + page);
                    let cards = doc.querySelectorAll('.review-card');
                    cards.forEach(function(card) {
                        let cover = card.querySelector('.game-cover[game_id]');
                        let ref = cover && byId[cover.getAttribute('game_id')];
                        let text = __glHtmlText((card.querySelector('.review-body .card-text') || {}).innerHTML);
                        if (ref && text && !ref.review) ref.review = text;
                    });
                    if (!cards.length) break;
                }
            } catch (e) {
                console.log('[GL] backloggd reviews stopped: ' + e);
            }
        """.trimIndent()

        // The signed-in username: the settings form holds it; the navbar profile link is the fallback.
        val API_JS = """
            function __blSend(method, path, body) {
                return fetch(path, {
                    method: method,
                    credentials: 'include',
                    headers: {
                        'X-CSRF-Token': (document.querySelector('meta[name="csrf-token"]') || {}).content || '',
                        'X-Requested-With': 'XMLHttpRequest',
                        'Content-Type': 'application/x-www-form-urlencoded',
                    },
                    body: body,
                });
            }
            // Gamerlogue's play time and completion onto the game's log, saved as the site's log editor does
            // (`POST /api/user/{userId}/log/{gameId}`, jQuery-encoded): the newest playthrough takes the time the
            // others don't account for, and "mastered" is the 100% completion. A game with no playthrough gets one,
            // which leaves its shelves and status alone; a story completion with no time needs none (the completed
            // status already says it). True when there was nothing to save or it saved.
            async function __blMeta(id, c) {
                let time = Number(c.playedMinutes) || 0, full = c.completion === 'FULL_100';
                if (!c.completion && !time) return true;
                let param = (window.jQuery || window.${'$'} || {}).param;
                if (!window.__glBlUserId) {
                    let editor = await __blSend('POST', '/render-editor/' + id, 'editor_type=full');
                    let html = editor.ok ? await editor.text() : '';
                    let m = html.match(/save-log[^>]*user_id="(\d+)"/) || html.match(/user_id="(\d+)"[^>]*save-log/);
                    window.__glBlUserId = m ? m[1] : '';
                }
                if (!window.__glBlUserId || !param) return false;
                let r = await fetch('/log/edit/' + id, {
                    credentials: 'include',
                    headers: { 'Accept': 'application/json', 'X-Requested-With': 'XMLHttpRequest' },
                });
                let j = r.ok ? await r.json().catch(function() { return null; }) : null;
                if (!j || !j.game_log) return false;
                let runs = Object.values(j.playthroughs || {}).sort(function(a, b) { return b.id - a.id; });
                if (!runs.length && !time && !full) return true;
                let run = Object.assign(runs[0] ? {} : {
                    id: -1, title: 'Log', rating: 0, review: '', review_spoilers: false, medium_id: null,
                    storefront_id: null, platform: null, played_platform: null, sync_sessions: false, hours_played: 0,
                    mins_played: 0, hours_finished: 0, mins_finished: 0, hours_mastered: 0, mins_mastered: 0,
                    is_master: false, is_replay: false, start_date: null, finish_date: null, edition_id: null,
                }, runs[0] || {});
                delete run.play_dates;
                if (c.completion) run.is_master = full;
                if (time) {
                    let others = runs.slice(1).reduce(function(sum, p) {
                        return sum + (Number(p.hours_played) || 0) * 60 + (Number(p.mins_played) || 0);
                    }, 0);
                    let own = Math.max(0, time - others);
                    run.hours_played = Math.floor(own / 60);
                    run.mins_played = own % 60;
                }
                let saved = await __blSend('POST', '/api/user/' + window.__glBlUserId + '/log/' + id,
                    param({ game_id: id, playthroughs: [run], dates: {}, log: j.game_log, modal_type: 'full' }));
                return saved.ok;
            }
            // The log endpoint toggles a shelf and answers which way (`action`): a reply the wrong way means the shelf
            // already was as wanted, so it is toggled back. A reply with no `action` is taken as done.
            async function __blSet(type, id, wanted) {
                for (let attempt = 0; attempt < 2; attempt++) {
                    let r = await __blSend('POST', '/log/', 'type=' + type + '&game_id=' + id);
                    if (!r.ok) return false;
                    let reply = await r.json().catch(function() { return null; });
                    if (!reply || reply.action === undefined || reply.action === wanted) return true;
                }
                return false;
            }
            async function __blUser() {
                let settings = await __glDoc('/settings/');
                let input = settings && settings.querySelector('input[name="user[username]"]');
                if (input && input.value) return input.value;
                let a = document.querySelector('nav a[href^="/u/"]');
                let m = a && a.getAttribute('href').match(/^\/u\/([^\/?#]+)/);
                return m ? m[1] : '';
            }
        """.trimIndent()
    }
}
