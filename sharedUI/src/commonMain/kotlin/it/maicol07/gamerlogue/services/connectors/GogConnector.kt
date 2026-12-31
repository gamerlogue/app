package it.maicol07.gamerlogue.services.connectors

import it.maicol07.gamerlogue.services.ExternalGameRef
import it.maicol07.gamerlogue.services.ExternalService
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
 * GOG. Reads come from same-origin www.gog.com account JSON endpoints used by the site itself.
 *
 * GOG's numeric product id can't be turned into a store URL (GOG pages are slug-based), so we match
 * IGDB on the `uid` field ([idMatchesUid]) — IGDB's GOG `external_games.uid` is that same product id.
 * Wishlist read/write are best-effort and may need live tuning.
 */
class GogConnector : ServiceConnector(ExternalService.GOG, host = "www.gog.com", externalGameSource = 5) {
    override val idMatchesUid = true

    override val loginUrl = "https://www.gog.com/account"

    // Logged-out, /account redirects to a hash-based login modal (e.g. www.gog.com/en##openlogin) rather
    // than a /login path, so the default marker check misreads it as signed in. Treat it as logged out.
    override suspend fun isLoggedIn(currentUrl: String) =
        super.isLoggedIn(currentUrl) && !currentUrl.contains("openlogin", ignoreCase = true)

    /** Recognise a GOG store page (returns its slug) so IGDB `websites` URLs are matched for push. */
    override fun uidFromUrl(url: String) = Regex(
        "gog\\.com/(?:[a-z]{2}/)?game/([^/?#]+)"
    ).find(url)?.groupValues?.get(1)

    // Same-origin userData.json the site uses for the header; avatar is protocol-relative, username maps
    // to the public /u/ page. ponytail: best-effort like the rest of this connector — tune if GOG changes.
    override val profile = webProfile(
        WebStep(
            ACCOUNT,
            SyncScripts.wrap(
                """
        let r = await fetch('https://www.gog.com/userData.json', { credentials: 'include' });
        let j = await r.json();
        let av = j.avatar ? (j.avatar.indexOf('http') === 0 ? j.avatar : 'https:' + j.avatar) : '';
        // GOG now returns the bare image hash; images.gog.com 404s without a format extension.
        if (av && !/\.(png|jpg|jpeg|webp)$/i.test(av)) av += '.png';
        out = {
            username: j.username || '',
            avatarUrl: av,
            profileUrl: j.username ? 'https://www.gog.com/u/' + j.username : '',
        };
                """.trimIndent()
            )
        )
    )

    // A product's `rating` here is the community's (every owned game has one), so the user's own review is read per
    // product from the reviews service, as the product page does (`/products/{id}/users/{userId}/reviews`, with the
    // page's `gogAccessToken`): `review.rating.value` in stars (1–5) and `review.content` (title, description).
    // Best effort: a failure leaves the library read whole.
    override val ownedGames = webRefs(
        WebStep(
            ACCOUNT,
            SyncScripts.wrap(
                paginated("https://www.gog.com/account/getFilteredProducts?mediaType=1&page=") + """
        try {
            let token = window.gogAccessToken, user = window.gogAccessTokenUserId, done = 0;
            if (!token || !user) throw new Error('no access token on the page');
            await __glPool(out, 6, async function(ref) {
                let r = await fetch('https://reviews.gog.com/v1/products/' + ref.uid + '/users/' + user + '/reviews',
                    { credentials: 'omit', headers: { Authorization: 'Bearer ' + token } });
                let rv = r.ok ? (await r.json()).review : null;
                __glProgress(++done, out.length);
                if (!rv) return;
                let stars = Number(rv.rating && rv.rating.value);
                if (stars >= 1 && stars <= 5) ref.rating = Math.round(stars * 20);
                let c = rv.content || {};
                let text = [c.title ? '**' + c.title + '**' : '', c.description || ''].filter(Boolean).join('\n\n').trim();
                if (text) ref.review = text;
            });
        } catch (e) {
            console.log('[GL] gog reviews failed: ' + e);
        }
        // The products carry no date: the orders that bought them do (`date`, in seconds). An order often holds a pack's
        // id instead of the game's, so the title is tried too, without the store it was claimed on ("… - Amazon Luna").
        // Best effort, like the reviews. ponytail: a bundle's games are left undated, its order names only the bundle.
        try {
            let key = function(title) { return String(title || '').toLowerCase().replace(/( -)? amazon (prime|luna).*/, '').replace(/[^a-z0-9]+/g, ''); };
            let bought = {}, page = 1, totalPages = 1;
            do {
                let r = await fetch('https://www.gog.com/account/settings/orders/data?canceled=0&completed=1&in_progress=1'
                    + '&not_redeemed=1&pending=1&redeemed=1&page=' + page, { credentials: 'include' });
                let j = await r.json();
                totalPages = j.totalPages || 1;
                (j.orders || []).forEach(function(order) {
                    let date = __glDate(order.date);
                    (order.products || []).forEach(function(p) {
                        [String(p.id), key(p.title)].forEach(function(k) {
                            if (k && date && (!bought[k] || date < bought[k])) bought[k] = date;
                        });
                    });
                });
            } while (++page <= totalPages);
            out.forEach(function(ref) { ref.addedDate = bought[ref.uid] || bought[key(ref.name)]; });
        } catch (e) {
            console.log('[GL] gog orders failed: ' + e);
        }
                """.trimIndent(),
            )
        )
    )

    override val reviewRatingStep = 20

    // The product page's own save (`PATCH /products/{id}/reviews`, with the page's token): stars 1–5, and a text as
    // title + description; a rating alone goes with no content, like the page's star widget. GOG wants a rating with
    // every review.
    override val reviewWrite: (List<ReviewChange>) -> WebStep = { changes ->
        WebStep(
            ACCOUNT,
            SyncScripts.wrap(
                """
                const changes = ${changes.reviewsJson()};
                let token = window.gogAccessToken;
                if (!token) throw new Error('GOG access token is missing');
                out = [];
                for (const [n, c] of changes.entries()) {
                    if (__glCancelled()) break;
                    __glProgress(n, changes.length);
                    if (!c.rating) { __glSkip(c.name, 'REJECTED'); continue; }
                    let body = { rating: { value: Math.min(5, Math.max(1, Math.round(c.rating / 20))) } };
                    let parts = __glReviewParts(c.text);
                    if (parts.body.trim()) {
                        let title = parts.title || parts.body.split('\n')[0].slice(0, 60);
                        body.content = { title: title, description: parts.body, language: navigator.language || 'en-US' };
                    }
                    let r = await fetch('https://reviews.gog.com/v1/products/' + c.uid + '/reviews', {
                        method: 'PATCH',
                        credentials: 'omit',
                        headers: { Authorization: 'Bearer ' + token, 'Content-Type': 'application/json' },
                        body: JSON.stringify(body),
                    });
                    if (r.ok) out.push({ uid: c.uid, name: c.name, gameId: c.gameId });
                    else { console.log('[GL] gog review ' + c.uid + ' HTTP ' + r.status); __glSkip(c.name, 'REJECTED'); }
                }
                """.trimIndent()
            ),
        )
    }

    override val wishlist = webRefs(
        WebStep(
            ACCOUNT,
            SyncScripts.wrap(
                paginated("https://www.gog.com/account/wishlist/search?sortBy=date_added&page="),
            )
        )
    )

    override val wishlistWrite = WishlistWrite.Batch { refs ->
        WebStep(
            ACCOUNT,
            SyncScripts.wrap(
                """
            const refs = ${refs.refsJson()};
            const refused = [];
            out = [];
            for (const ref of refs) {
                const id = ref.uid;
                // Answers the whole wishlist after the change.
                let r = await fetch('https://www.gog.com/user/wishlist/add/' + id, { credentials: 'include' });
                let j = r.ok ? await r.json().catch(function() { return {}; }) : {};
                if ((j.wishlist || {})[id]) out.push({ uid: id, name: '' });
                else refused.push(ref);
            }
            // A refusal gives no reason: a game the account owns or GOG no longer sells is reported as such. An upcoming
            // game isn't for sale yet either, but the catalog shows it.
            if (refused.length) try {
                let mine = await (await fetch('/user/data/games', { credentials: 'include' })).json();
                let owned = (mine.owned || []).map(String);
                for (const ref of refused) {
                    __glProgress(out.length, refs.length);
                    if (owned.includes(ref.uid)) { __glSkip(ref.name, 'ALREADY_PRESENT'); continue; }
                    let r = await fetch('https://api.gog.com/v2/games/' + ref.uid, { credentials: 'omit' });
                    let product = r.ok ? ((await r.json())._embedded || {}).product || {} : {};
                    if (r.status === 404 || product.isVisibleInCatalog === false) __glSkip(ref.name, 'DELISTED');
                    else console.log('[GL] gog wishlist add ' + ref.uid + ' refused, product HTTP ' + r.status);
                }
            } catch (e) { console.log('[GL] gog wishlist recheck err ' + e); }
                """.trimIndent()
            )
        )
    }

    // Shared by ownedGames + wishlist: same paginated products endpoint shape, only the URL differs. A script body, for
    // SyncScripts.wrap.
    private fun paginated(url: String) = """
        out = [];
        let page = 1, totalPages = 1;
        do {
            let r = await fetch('$url' + page,
                { credentials: 'include', headers: { 'X-Requested-With': 'XMLHttpRequest' } });
            let j = await r.json();
            totalPages = j.totalPages || 1;
            out = out.concat((j.products || []).map(p => ({ uid: String(p.id), name: p.title || '' })));
        } while (++page <= totalPages);
    """.trimIndent() + "\n"

    // The twin of /user/wishlist/add: removed once the wishlist it answers no longer has the game.
    override val wishlistRemove: (ExternalGameRef) -> WebStep = { ref ->
        WebStep(
            ACCOUNT,
            SyncScripts.wrap(
                """
            const id = ${listOf(ref).uidJsonArray()}[0];
            let r = await fetch('https://www.gog.com/user/wishlist/remove/' + id, { credentials: 'include' });
            let j = r.ok ? await r.json().catch(function() { return null; }) : null;
            out = j && j.wishlist && !j.wishlist[id] ? [{ uid: id, name: '' }] : [];
                """.trimIndent()
            )
        )
    }

    private companion object {
        const val ACCOUNT = "https://www.gog.com/account"
    }
}
