package it.maicol07.gamerlogue.services

/** Shared JS plumbing for connectors: bridge delivery and DOM waiting helpers. */
object SyncScripts {
    /** Injected JS object name: `GlBridge.call(method, data)` sends `data` to Kotlin. */
    const val BRIDGE_OBJECT = "GlBridge"

    /** Native-interface object name the bridge proxies to (must match the bridge's nativeInterfaceName). */
    const val BRIDGE_NATIVE = "GlBridgeNative"

    /** Bridge method the wrapped scripts call to deliver their `[{uid,name}, …]` result. */
    const val RESULT_METHOD = "glResult"

    /** Bridge method scripts call (via [HELPERS]' `__glProgress`) to report `{done, total}` games so far. */
    const val PROGRESS_METHOD = "glProgress"

    /** Bridge method scripts call (via [HELPERS]' `__glSkip`) to report a `{name, reason}` game they didn't write. */
    const val SKIP_METHOD = "glSkip"

    /** True on an anti-bot challenge page (Cloudflare's `_cf_chl_opt` / challenge containers, or Anubis). */
    const val CHALLENGE_CHECK = "typeof window._cf_chl_opt !== 'undefined' || " +
        "document.querySelector('#challenge-running, #challenge-stage, #anubis_challenge') !== null"

    /** Default polling budget of the wait helpers: tries × interval ≈ 15s, under the Kotlin script timeout. */
    private const val DEFAULT_TRIES = 30
    private const val POLL_MS = 500

    /** Default click-then-verify budget of [HELPERS]' `__glClickUntil`. */
    private const val CLICK_ATTEMPTS = 5
    private const val CLICK_SETTLE_MS = 1200

    /**
     * DOM helpers every injected script gets, so no connector hand-rolls a poll loop.
     *
     * - `__glSleep(ms)`
     * - `__glWaitFor(find, tries?, interval?)` — polls `find()` until it returns a truthy value (a
     *   collection must be non-empty) and resolves it; on timeout resolves whatever the last call gave.
     * - `__glWaitForEl(selector, …)` / `__glWaitForAll(selector, …)` — selector shorthands.
     * - `__glVisible(selector)` — first match that is actually rendered, skipping hidden duplicates.
     * - `__glClickUntil(find, confirmed, attempts?, settle?)` — click then verify, with retry: the
     *   React/SSR stores render the button before binding its handler, so a single early click hits a
     *   dead handler and silently does nothing. Resolves `confirmed()`.
     * - `__glFetchDoc(path)` — same-origin GET parsed as an HTML document; throws an Error carrying `status` on a
     *   non-OK response. `__glDoc(path)` is the soft variant: null on a non-OK response.
     * - `__glPool(items, size, task)` — runs `task(item)` over `items` with `size` parallel workers.
     * - `__glCancelled()` — true once Kotlin timed the step out; write loops stop starting new writes.
     * - `__glProgress(done, total)` — report how many games were read/written so far for the progress
     *   bar; `total` 0 when not known yet (e.g. paginated reads). Best-effort: never throws.
     * - `__glSkip(name, reason)` — report a game the write or the read left out, with a [SkipReason] name. Best-effort.
     * - `__glHtmlText(html)` — a review's HTML as Markdown text: paragraphs and line breaks kept, bold and italics
     *   marked, every other tag dropped. Parsed inert (DOMParser runs no scripts).
     * - `__glMdHtml(md)` — the reverse for a write: escaped Markdown as paragraphs, line breaks, bold and italics.
     * - `__glReviewParts(text)` — `{title, body}` of a review text: a leading `**title**` paragraph, as the reads write
     *   a service's review title, else no title.
     * - `__glPlainText(md)` — a Markdown review as trimmed plain text for a service with no markup: bold and italics
     *   markers dropped.
     * - `__glDate(value)` — a service's date (plain day, date-time text, epoch seconds or milliseconds) in the shapes of
     *   [ExternalGameRef.addedDate]; null when unset, zeroed or unreadable.
     */
    val HELPERS = """
        function __glSleep(ms) { return new Promise(function(r) { setTimeout(r, ms); }); }
        async function __glFetchDoc(path) {
            let r = await fetch(path, { credentials: 'include' });
            // A site behind Cloudflare answers 403 to the first fetches after a navigation, until the clearance
            // the page load is still obtaining lands (Stash). Give it a moment rather than failing the read.
            for (let i = 0; i < 3 && r.status === 403; i++) {
                await __glSleep(2000);
                r = await fetch(path, { credentials: 'include' });
            }
            if (!r.ok) { let e = new Error('HTTP ' + r.status + ' ' + path); e.status = r.status; throw e; }
            let doc = new DOMParser().parseFromString(await r.text(), 'text/html');
            // An anti-bot challenge (Anubis) answers 200 with a page of its own: a failure, never an empty page.
            if (doc.getElementById('anubis_challenge')) throw new Error('Bot challenge instead of ' + path);
            return doc;
        }
        async function __glDoc(path) {
            try { return await __glFetchDoc(path); } catch (e) { if (e.status) return null; throw e; }
        }
        function __glCancelled() { return window.__glCancel === true; }
        function __glHtmlText(html) {
            let doc = new DOMParser().parseFromString(String(html || ''), 'text/html');
            doc.querySelectorAll('br').forEach(function(e) { e.replaceWith('\n'); });
            doc.querySelectorAll('strong, b').forEach(function(e) { e.replaceWith('**' + e.textContent + '**'); });
            doc.querySelectorAll('em, i').forEach(function(e) { e.replaceWith('*' + e.textContent + '*'); });
            doc.querySelectorAll('p, div, li').forEach(function(e) { e.append('\n\n'); });
            return doc.body.textContent.replace(/\n{3,}/g, '\n\n').trim();
        }
        function __glMdHtml(md) {
            let esc = String(md || '').replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
            return esc.split(/\n{2,}/).map(function(p) {
                return '<p>' + p.replace(/\*\*([^*]+)\*\*/g, '<strong>${'$'}1</strong>')
                    .replace(/\*([^*]+)\*/g, '<em>${'$'}1</em>').replace(/\n/g, '<br>') + '</p>';
            }).join('');
        }
        function __glReviewParts(text) {
            let m = String(text || '').match(/^\*\*([^*\n]+)\*\*\n\n([\s\S]*)${'$'}/);
            return m ? { title: m[1], body: m[2] } : { title: '', body: String(text || '') };
        }
        function __glPlainText(md) {
            return String(md || '').replace(/\*\*([^*]+)\*\*/g, '${'$'}1').replace(/\*([^*]+)\*/g, '${'$'}1').trim();
        }
        function __glDate(value) {
            let text = String(value || '').trim(), n = Number(text);
            // `yyyy-MM-dd HH:mm:ss[ UTC]`: only its ISO form parses in every engine.
            let iso = /^\d{4}-\d{2}-\d{2} \d/.test(text) ? text.replace(' UTC', 'Z').replace(' ', 'T') : text;
            let ms = n ? (n > 1e11 ? n : n * 1000) : Date.parse(iso);
            // Before 1980 it's a flag or a zeroed date, not a day anyone added a game.
            if (!(ms > 315532800000 && ms < 8.64e15)) return null;
            return /^\d{4}-\d{2}-\d{2}${'$'}/.test(text) ? text : new Date(ms).toISOString();
        }
        async function __glPool(items, size, task) {
            let queue = items.slice();
            await Promise.all(Array.from({ length: size }, async function() {
                while (queue.length && !__glCancelled()) await task(queue.shift());
            }));
        }
        function __glProgress(done, total) {
            try {
                window.$BRIDGE_OBJECT.call('$PROGRESS_METHOD', { done: done, total: total || 0 });
            } catch (e) {}
        }
        function __glSkip(name, reason) {
            console.log('[GL] skip ' + reason + ': ' + name);
            try {
                window.$BRIDGE_OBJECT.call('$SKIP_METHOD', { name: String(name || ''), reason: reason });
            } catch (e) {}
        }
        async function __glWaitFor(find, tries, interval) {
            var max = tries || $DEFAULT_TRIES, every = interval || $POLL_MS;
            for (var i = 0; i < max; i++) {
                var found = find();
                // A NodeList/array counts as found only once non-empty; a single element just has to exist.
                if (found && (found.length === undefined || found.length > 0)) return found;
                await __glSleep(every);
            }
            return find();
        }
        function __glWaitForEl(selector, tries, interval) {
            return __glWaitFor(function() { return document.querySelector(selector); }, tries, interval);
        }
        function __glWaitForAll(selector, tries, interval) {
            return __glWaitFor(function() { return document.querySelectorAll(selector); }, tries, interval);
        }
        function __glVisible(selector) {
            return Array.prototype.find.call(
                document.querySelectorAll(selector),
                function(e) { return e.offsetParent !== null; }
            );
        }
        async function __glClickUntil(find, confirmed, attempts, settle) {
            var max = attempts || $CLICK_ATTEMPTS, pause = settle || $CLICK_SETTLE_MS;
            var tried = 0;
            for (var i = 0; i < max && !confirmed(); i++) {
                var el = find();
                if (!el) { await __glSleep($POLL_MS); continue; } // still rendering
                tried++;
                el.click();
                await __glSleep(pause); // let the framework handle the click and its request fire
            }
            console.log('[GL] clickUntil attempts=' + tried + ' ok=' + confirmed());
            return confirmed();
        }
    """.trimIndent()

    /**
     * Fire-and-forget script that clicks the element [finder] returns as soon as it appears, for
     * [ServiceConnector.loginTriggerScript]. That one is injected raw (it delivers no bridge result and
     * so never goes through [wrap]), hence it carries its own copy of [HELPERS]. A no-op when the
     * element never shows up, so it is safe to inject on any load during the login wait.
     */
    fun clickWhenPresent(label: String, finder: String, tries: Int = LOGIN_TRIES): String = """
        (function() {
            $HELPERS
            __glWaitFor($finder, $tries).then(function(el) {
                if (el) { console.log('[GL] $label click'); el.click(); }
            });
        })();
    """.trimIndent()

    /** Logins can sit on a slow redirect chain, so the trigger waits longer than a DOM read. */
    private const val LOGIN_TRIES = 40

    /** How often [leaveLoginWhenSignedIn] checks the session. */
    private const val SESSION_POLL_MS = 1500

    /**
     * A [ServiceConnector.loginTriggerScript] for single-page sites, whose sign-in ends with a client-side
     * route change: the WebView reports only real page loads, so the login-URL check would never see the
     * user leave the login page. Polls [isSignedIn] (a JS expression resolving to a boolean, typically the
     * site's own "current user" API) and, once true, does a real navigation to [target]. A session that
     * already exists leaves the login page straight away.
     */
    fun leaveLoginWhenSignedIn(isSignedIn: String, target: String): String = """
        (function() {
            var timer = setInterval(check, $SESSION_POLL_MS);
            async function check() {
                try {
                    if (await ($isSignedIn)) { clearInterval(timer); location.href = '$target'; }
                } catch (e) {}
            }
            check();
        })();
    """.trimIndent()

    /**
     * Wrap a body that assigns the `out` array into the bridge-delivery protocol: wait for the bridge,
     * run the (possibly async) body, then push `out` to Kotlin. Always sends something (empty on error)
     * so the Kotlin side never waits forever. [HELPERS] are in scope for the body.
     */
    @Suppress("LongMethod") // A JS template.
    fun wrap(body: String): String = """
        (function() {
            $HELPERS
            // This run's step token (set by Kotlin just before injection), echoed back so a late reply is dropped.
            var __glTok = window.__glToken;
            function __glSend(out) {
                try {
                    console.log('[GL] send ' + (out ? out.length : 'null'));
                    // Pass the plain value: the bridge JSON-stringifies its `data` argument itself, so
                    // pre-stringifying here would double-encode and break the native-side decode.
                    window.$BRIDGE_OBJECT.call('$RESULT_METHOD', { token: __glTok, out: out || [] });
                } catch (e) { console.log('[GL] send error ' + e); }
            }
            function __glRun() {
                (async function() {
                    let out = [];
                    try { $body } catch (e) {
                        console.log('[GL] body error ' + e);
                        __glSend({ error: String(e), written: Array.isArray(out) ? out : [] });
                        return;
                    }
                    __glSend(out);
                })();
            }
            if (window.$BRIDGE_OBJECT && window.$BRIDGE_OBJECT.call) {
                console.log('[GL] bridge ready'); __glRun();
            } else {
                // Don't wait on the bridge-ready event: the library dispatches a fixed 'AppBridgeReady'
                // (not '${BRIDGE_OBJECT}Ready') and it may have already fired before this listener runs.
                // Poll for the injected object instead — robust on SPA pages that install it late (e.g. GOG).
                console.log('[GL] waiting bridge');
                let __glTries = 0;
                const __glPoll = setInterval(function() {
                    if (window.$BRIDGE_OBJECT && window.$BRIDGE_OBJECT.call) {
                        clearInterval(__glPoll);
                        console.log('[GL] bridge ready (poll)'); __glRun();
                    } else if (++__glTries > 200) { // ~20s, under the Kotlin script timeout
                        clearInterval(__glPoll);
                        console.log('[GL] bridge never appeared'); __glSend([]);
                    }
                }, 100);
            }
        })();
    """.trimIndent()
}
