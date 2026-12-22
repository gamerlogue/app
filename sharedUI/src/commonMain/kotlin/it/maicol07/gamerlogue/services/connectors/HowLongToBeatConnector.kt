package it.maicol07.gamerlogue.services.connectors

import it.maicol07.gamerlogue.data.LibraryEntrySchema.CompletionStatus
import it.maicol07.gamerlogue.services.ExternalGameRef
import it.maicol07.gamerlogue.services.ExternalService
import it.maicol07.gamerlogue.services.MetadataField
import it.maicol07.gamerlogue.services.ReviewChange
import it.maicol07.gamerlogue.services.ServiceConnector
import it.maicol07.gamerlogue.services.StatusChange
import it.maicol07.gamerlogue.services.SyncScripts
import it.maicol07.gamerlogue.services.WebStep
import it.maicol07.gamerlogue.services.jsonArray
import it.maicol07.gamerlogue.services.refsJson
import it.maicol07.gamerlogue.services.reviewsJson
import it.maicol07.gamerlogue.services.webProfile
import it.maicol07.gamerlogue.services.webRefs
import it.maicol07.gamerlogue.ui.views.library.GameLibraryStatus

/**
 * HowLongToBeat. Same-origin JSON endpoints used by the Next.js site (as in the Playnite HLTB plugin):
 * `/api/user` gives the signed-in user, `/api/user/{id}/games/list` the whole tracked list with one flag
 * per HLTB list. HLTB has no wishlist (its Backlog list is already part of the library read).
 *
 * Writes go through the site's own edit form data: `/api/submit` saves a whole entry (times, notes,
 * platform, review), so a status change loads the stored entry from `/submit/edit/{submissionId}`
 * (server-rendered `editData` in `__NEXT_DATA__`) and sends it back with only the lists changed, applying
 * the same tweaks the form does. Games not on HLTB yet aren't added ([canAddGames]): HLTB ids aren't IGDB
 * ids, so finding the game would mean trusting the first name-search hit.
 *
 * Matching uses each game's Steam app id (`profile_steam`) through IGDB's Steam mapping, falling back to the
 * **name** for games not on Steam.
 *
 * ponytail: submit payload reconstructed from the site's bundle (form `defaultValues: editData`), not a
 * live session — verify live.
 */
class HowLongToBeatConnector :
    ServiceConnector(ExternalService.HOWLONGTOBEAT, host = "howlongtobeat.com", externalGameSource = 0) {
    override val loginUrl = "https://howlongtobeat.com/login"

    // A Next.js app: signing in only changes the route client-side, which the WebView doesn't report.
    override val loginTriggerScript = SyncScripts.leaveLoginWhenSignedIn(
        "fetch('/api/user', { credentials: 'include' }).then(r => r.ok ? r.json() : {})" +
            ".then(j => !!(j.data && j.data[0] && j.data[0].user_id))",
        target = HOME,
    )

    override val profile = webProfile(
        WebStep(
            HOME,
            SyncScripts.wrap(
                """
        $API_JS
        let me = await __hlUser();
        let path = me.user_name ? '/user/' + encodeURIComponent(me.user_name) : '';
        let page = path ? await __hlPageProps(path) : null;
        let avatar = page && page.userData && page.userData.user_avatar;
        out = {
            username: me.user_name || '',
            avatarUrl: avatar ? 'https://howlongtobeat.com/avatars/' + encodeURIComponent(avatar) : '',
            profileUrl: path ? new URL(path, '$HOME').href : '',
        };
                """.trimIndent()
            )
        )
    )

    override val ownedGames = webRefs(WebStep(HOME, listScrape()))

    // Replay and the custom lists have no status of ours, so a write leaves them as they are.
    override val syncStatuses = setOf(
        GameLibraryStatus.PLAYING,
        GameLibraryStatus.COMPLETED,
        GameLibraryStatus.ABANDONED,
        GameLibraryStatus.BACKLOG,
    )

    override val canAddGames = false

    // Story, story + extras and 100% are the edit form's three single-player time slots.
    override val syncCompletions = CompletionStatus.entries.toSet()

    override val writableMetadata = MetadataField.entries.toSet()

    override val statusWrite: (List<StatusChange>) -> WebStep = { changes ->
        WebStep(
            HOME,
            SyncScripts.wrap(
                """
            $API_JS
            let me = await __hlUser();
            let entries = {};
            (await __hlList(me)).forEach(function(g) {
                if (!entries[String(g.game_id)]) entries[String(g.game_id)] = g;
            });
            let flag = { PLAYING: 'playing', BACKLOG: 'backlog', COMPLETED: 'completed', ABANDONED: 'retired' };
            const changes = ${changes.jsonArray()};
            out = [];
            for (const [n, c] of changes.entries()) {
                if (__glCancelled()) break;
                __glProgress(n, changes.length);
                let entry = me.user_id && c.uid ? entries[c.uid] : null;
                if (!entry || !flag[c.to]) continue;
                // A change that is only a completion level with no time to log it under has nothing to save.
                let onlyLevel = c.from === c.to && !c.playedMinutes && !c.startDate && !c.endDate;
                let noTime = false;
                let ok = await __hlSave(me, entry, function(body) {
                    body.lists = Object.assign({}, body.lists);
                    ['playing', 'backlog', 'completed', 'retired'].forEach(function(l) { body.lists[l] = l === flag[c.to]; });
                    noTime = !__hlMeta(body, c);
                    return !(noTime && onlyLevel);
                });
                if (noTime) __glSkip(c.name, 'NO_PLAY_TIME');
                if (ok) out.push({ uid: c.uid, name: c.name, gameId: c.gameId });
            }
                """.trimIndent()
            )
        )
    }

    // The edit form's Review tab: `review.score` (0–100, 0 = unrated) and `review.notes` (BBCode, up to 5000
    // characters), saved on the entry the read takes the review from, else the game's first one.
    override val reviewWrite: (List<ReviewChange>) -> WebStep = { changes ->
        WebStep(
            HOME,
            SyncScripts.wrap(
                """
            $API_JS
            let me = await __hlUser();
            if (!me.user_id) throw new Error('HowLongToBeat session is missing');
            let entries = {};
            (await __hlList(me)).forEach(function(g) {
                let key = String(g.game_id);
                if (!entries[key] || (!__hlReviewed(entries[key]) && __hlReviewed(g))) entries[key] = g;
            });
            const changes = ${changes.reviewsJson()};
            out = [];
            for (const [n, c] of changes.entries()) {
                if (__glCancelled()) break;
                __glProgress(n, changes.length);
                let entry = entries[c.uid];
                if (!entry) { __glSkip(c.name, 'NOT_FOUND'); continue; }
                // HLTB formats with BBCode: bold and italics carried over.
                let notes = (c.text || '').replace(/\*\*([^*]+)\*\*/g, '[b]${'$'}1[/b]').replace(/\*([^*]+)\*/g, '[i]${'$'}1[/i]');
                if (notes.length > 5000) { __glSkip(c.name, 'NOTES_TOO_LONG'); continue; }
                let ok = await __hlSave(me, entry, function(body) {
                    body.review = Object.assign({}, body.review, { score: c.rating || 0, notes: notes });
                });
                if (ok) out.push({ uid: c.uid, name: c.name, gameId: c.gameId });
                else __glSkip(c.name, 'REJECTED');
            }
                """.trimIndent()
            )
        )
    }

    // The site's delete button: one call per entry, so a game played several times loses every playthrough. A game
    // with no entry left is already removed.
    override val statusRemove: (List<ExternalGameRef>) -> WebStep = { refs ->
        WebStep(
            HOME,
            SyncScripts.wrap(
                """
            $API_JS
            let me = await __hlUser();
            if (!me.user_id) throw new Error('HowLongToBeat session is missing');
            let list = await __hlList(me);
            const refs = ${refs.refsJson()};
            out = [];
            for (const [n, r] of refs.entries()) {
                if (__glCancelled()) break;
                __glProgress(n, refs.length);
                let ok = true;
                for (const entry of list.filter(function(g) { return String(g.game_id) === r.uid; })) {
                    let res = await fetch('/api/game/' + r.uid + '/user/' + me.user_id + '/actionDelete', {
                        method: 'POST',
                        credentials: 'include',
                        headers: { 'Content-Type': 'application/json' },
                        body: JSON.stringify({ id: entry.id }),
                    });
                    ok = ok && res.ok;
                }
                if (ok) out.push({ uid: r.uid, name: r.name, gameId: r.gameId });
            }
                """.trimIndent()
            )
        )
    }

    // One flag per HLTB list; a game can sit on several, so the most "advanced" one wins.
    private fun listScrape() = SyncScripts.wrap(
        """
        $API_JS
        let me = await __hlUser();
        if (!me.user_id) throw new Error('HowLongToBeat session is missing');
        // One ref per game, from its first entry: the same playthrough statusWrite updates, so the two agree.
        // The review may sit on any of a game's entries: the first one that has a score or notes is taken.
        let first = {}, reviewed = {};
        let games = (await __hlList(me)).filter(function(g) {
            let key = String(g.game_id);
            if (!reviewed[key] && __hlReviewed(g)) reviewed[key] = g;
            if (first[key]) return false;
            first[key] = true;
            return true;
        });
        let on = function(g, f) { return Number(g[f]) > 0; };
        let status = function(g) {
            if (on(g, 'list_playing')) return 'PLAYING';
            if (on(g, 'list_comp') || on(g, 'list_replay')) return 'COMPLETED';
            if (on(g, 'list_retired')) return 'ABANDONED';
            return 'BACKLOG';
        };
        out = games.map(function(g) {
            let ref = { uid: String(g.game_id), name: g.custom_title || g.game_name || '', status: status(g) };
            if (Number(g.profile_steam) > 0) ref.steamAppId = String(g.profile_steam);
            // The user's own times, in seconds: the level they filled says how far they got, `invested_pro` is
            // the total played. `comp_all` and the `_g` fields are the site's averages, not theirs.
            if (Number(g.comp_100) > 0) ref.completion = 'FULL_100';
            else if (Number(g.comp_plus) > 0) ref.completion = 'MAIN_PLUS_SIDES';
            else if (Number(g.comp_main) > 0) ref.completion = 'MAIN_STORY';
            // Many entries log only a level's time and leave the total at 0: the longest level time stands in.
            let played = Number(g.invested_pro) || Math.max(Number(g.comp_main) || 0, Number(g.comp_plus) || 0, Number(g.comp_100) || 0);
            if (played > 0) ref.playedMinutes = Math.round(played / 60);
            if (g.platform) ref.platformNames = [String(g.platform)];
            // Unset dates come back as `0000-00-00`.
            let day = function(d) { return /^\d{4}-\d{2}-\d{2}${'$'}/.test(d || '') && d !== '0000-00-00' ? d : null; };
            if (day(g.date_start)) ref.startDate = g.date_start;
            if (day(g.date_complete)) ref.endDate = g.date_complete;
            ref.addedDate = __glDate(g.date_added);
            ref.updatedDate = __glDate(g.date_updated);
            // The review: a 0–100 score (0 = unrated) and its notes, BBCode bold and italics as Markdown.
            let rv = reviewed[String(g.game_id)];
            if (rv && Number(rv.review_score) > 0) ref.rating = Math.min(Math.round(Number(rv.review_score)), 100);
            if (rv && rv.review_notes) {
                ref.review = String(rv.review_notes).replace(/\[b\]([\s\S]*?)\[\/b\]/gi, '**${'$'}1**')
                    .replace(/\[i\]([\s\S]*?)\[\/i\]/gi, '*${'$'}1*');
            }
            return ref;
        });
        // A game's Steam app id (`profile_steam`, its "Steam" link) makes the match exact instead of by name. The
        // list may not carry it, so it's read from each game's submit-page props; a few run in parallel.
        let done = 0;
        await __glPool(out.filter(function(r) { return !r.steamAppId; }), 6, async function(ref) {
            let page = await __hlPageProps('/submit/game/' + ref.uid);
            let steam = page && page.gameData && Number(page.gameData.profile_steam);
            if (steam > 0) ref.steamAppId = String(steam);
            __glProgress(++done, out.length);
        });
        """.trimIndent()
    )

    private companion object {
        const val HOME = "https://howlongtobeat.com/"

        // `/api/user` answers `{data: [{user_id, user_name, …}]}` for the cookie session (the site's own
        // `currentUser`, incl. `user_rights` and the `set_customtab*` labels), `{}` when signed out. A
        // list entry's `id` is its submission id. Page props are the server-rendered `__NEXT_DATA__`.
        val API_JS = """
            async function __hlUser() {
                let r = await fetch('/api/user', { credentials: 'include' });
                let j = r.ok ? await r.json() : {};
                return (j.data && j.data[0]) || {};
            }
            async function __hlList(me) {
                if (!me.user_id) return [];
                let r = await fetch('/api/user/' + me.user_id + '/games/list', {
                    method: 'POST',
                    credentials: 'include',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ user_id: me.user_id,
                        lists: ['playing', 'backlog', 'replays', 'custom', 'custom2', 'custom3', 'completed', 'retired'],
                        set_playstyle: 'comp_all', name: '', platform: '', storefront: '', sortBy: '', sortFlip: 0,
                        view: '', random: 0, limit: 5000, currentUserHome: true }),
                });
                if (!r.ok) throw new Error('HowLongToBeat game list HTTP ' + r.status);
                return ((await r.json()).data || {}).gamesList || [];
            }
            // Gamerlogue's metadata onto an edit form body: the play time, the days the site has none of, and the
            // completion level, which the site tells by the highest single-player slot with a time — so the level's
            // slot takes a time (its own, else the longest of the other slots, else the total) and the slots above
            // it clear. False when there is no time at all to log the level under.
            function __hlMeta(body, c) {
                let general = body.general = Object.assign({}, body.general);
                let sp = body.singlePlayer = Object.assign({}, body.singlePlayer);
                let hms = function(s) { return { hours: Math.floor(s / 3600), minutes: Math.floor(s % 3600 / 60), seconds: s % 60 }; };
                let secs = function(t) {
                    t = t || {};
                    return (Number(t.hours) || 0) * 3600 + (Number(t.minutes) || 0) * 60 + (Number(t.seconds) || 0);
                };
                if (c.playedMinutes) general.progress = hms(c.playedMinutes * 60);
                let day = function(d) { let p = d.split('-'); return { year: p[0], month: p[1], day: p[2] }; };
                let unset = function(d) { return !d || !Number(d.year); };
                if (c.startDate && unset(general.startDate)) general.startDate = day(c.startDate);
                if (c.endDate && unset(general.completionDate)) general.completionDate = day(c.endDate);
                let slots = ['compMain', 'compPlus', 'comp100'];
                let level = slots[['MAIN_STORY', 'MAIN_PLUS_SIDES', 'FULL_100'].indexOf(c.completion)];
                if (!level) return true;
                let at = slots.indexOf(level);
                let time = secs((sp[level] || {}).time) ||
                    Math.max.apply(null, slots.map(function(k) { return secs((sp[k] || {}).time); })) ||
                    secs(general.progress);
                if (!time) return false;
                slots.forEach(function(k, i) {
                    if (i === at) sp[k] = Object.assign({}, sp[k], { time: hms(time) });
                    if (i > at) sp[k] = Object.assign({}, sp[k], { time: { hours: null, minutes: null, seconds: null } });
                });
                return true;
            }
            function __hlReviewed(g) { return Number(g.review_score) > 0 || !!g.review_notes; }
            // What the site's edit form sends: the stored entry (`/submit/edit/{id}` editData) with [change] applied
            // and the same tweaks the form makes. True when saved.
            async function __hlSave(me, entry, change) {
                let page = await __hlPageProps('/submit/edit/' + entry.id);
                let edit = page && page.editData, game = page && page.gameData;
                if (!edit || !game) return false;
                let body = JSON.parse(JSON.stringify(edit));
                delete body.highText;
                if (change(body) === false) return false;
                if (isNaN(body.userId)) body.userId = me.user_id;
                body.adminId = me.user_rights >= 10 ? me.user_id : null;
                body.gameId = game.game_id;
                body.customLabels = { custom: me.set_customtab, custom2: me.set_customtab2, custom3: me.set_customtab3 };
                body.general = Object.assign({}, body.general, { progressBefore: (edit.general || {}).progress });
                let r = await fetch('/api/submit', {
                    method: 'POST',
                    credentials: 'include',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify(body),
                });
                let j = r.ok ? await r.json() : { error: true };
                return !j.error;
            }
            // Next.js serves a page's server props as JSON at /_next/data/{buildId}{path}.json — far lighter than
            // the HTML; the HTML's __NEXT_DATA__ is the fallback when that route isn't available.
            async function __hlPageProps(path) {
                try {
                    let build = window.__NEXT_DATA__ && window.__NEXT_DATA__.buildId;
                    if (build) {
                        let j = await fetch('/_next/data/' + build + path + '.json', { credentials: 'include' });
                        if (j.ok) return (await j.json()).pageProps || null;
                    }
                    let r = await fetch(path, { credentials: 'include' });
                    if (!r.ok) return null;
                    let doc = new DOMParser().parseFromString(await r.text(), 'text/html');
                    return JSON.parse(doc.getElementById('__NEXT_DATA__').textContent).props.pageProps;
                } catch (e) { return null; }
            }
        """.trimIndent()
    }
}
