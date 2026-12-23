package it.maicol07.gamerlogue.services

import co.touchlab.kermit.Logger
import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import it.maicol07.gamerlogue.extensions.runCatchingCancellable
import it.maicol07.gamerlogue.services.connectors.XboxConnector
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/**
 * Minimal Xbox Live API client, run from Kotlin so it isn't subject to browser CORS — mirrors [PsnApi].
 *
 * The only browser step is grabbing the MSA `access_token` from a logged-in session (see [XboxConnector]).
 * From it, we run the standard Xbox Live auth chain — user token → XSTS token (+ userhash/xuid) — then list
 * the user's games from the **titlehub title history** (every title launched on the account). Names drive
 * the IGDB name-fallback match (`external_game_source=11`).
 */
class XboxApi(private val http: HttpClient) {

    /**
     * Run the full chain (access token → user token → XSTS → titlehub) and return the owned titles, each with the
     * user's store review when it has one (best effort: a failed review read leaves the titles without). The apps and
     * the demos go to [onSkip] instead.
     */
    suspend fun ownedGames(accessToken: String, onSkip: (SkippedWrite) -> Unit): List<ExternalGameRef> {
        val userToken = userToken(accessToken)
        val (uhs, xsts, xuid) = xstsToken(userToken, XBOX_LIVE)
        val (apps, played) = titleHistory(uhs, xsts, xuid).partition { it.isApp }
        val demoIds = demos(played.mapNotNull { it.productId })
        val (demos, titles) = played.partition { it.productId in demoIds }
        apps.forEach { onSkip(SkippedWrite(it.ref.name, SkipReason.SOFTWARE)) }
        demos.forEach { onSkip(SkippedWrite(it.ref.name, SkipReason.TEST_VERSION)) }
        val reviews = runCatchingCancellable { reviews(userToken, titles.mapNotNull { it.productId }) }
            .onFailure { Logger.w(it) { "Xbox reviews read failed" } }
            .getOrDefault(emptyMap())
        return titles.map { title ->
            val review = title.productId?.let { reviews[it] } ?: return@map title.ref
            title.ref.copy(rating = review.rating, review = review.text)
        }
    }

    /**
     * Write the [changes] as the user's store reviews (stars 1–5, title + text), as xbox.com's review form does:
     * `PUT ratingsandreviews/submitreview/{productId}` with an XSTS token for the store (`mp.microsoft.com`). A
     * change's uid is a title id, mapped to its product through the title history. Returns a ref per review written.
     */
    suspend fun writeReviews(accessToken: String, changes: List<ReviewChange>): List<ExternalGameRef> {
        val userToken = userToken(accessToken)
        val (uhs, xsts, xuid) = xstsToken(userToken, XBOX_LIVE)
        val products = titleHistory(uhs, xsts, xuid).mapNotNull { t -> t.productId?.let { t.ref.uid to it } }.toMap()
        val (storeUhs, store, _) = xstsToken(userToken, STORE)
        return changes.mapNotNull { change ->
            val product = products[change.uid] ?: return@mapNotNull null
            // The store requires a rating with every review.
            val stars = change.rating?.let { (it / STAR_STEP).coerceIn(1, MAX_STARS) } ?: return@mapNotNull null
            val (title, text) = reviewParts(change.text)
            val body = buildJsonObject {
                put("title", title)
                put("rating", stars)
                put("reviewText", text)
            }
            val ok = runCatchingCancellable {
                http.put("$REVIEWS/submitreview/$product") {
                    parameter("locale", LOCALE)
                    parameter("deviceFamily", DEVICE_FAMILY)
                    storeHeaders(storeUhs, store)
                    contentType(ContentType.Application.Json)
                    setBody(apiJson.encodeToString(JsonObject.serializer(), body))
                }.status.isSuccess()
            }.getOrDefault(false)
            if (ok) ExternalGameRef(change.uid, change.name, gameId = change.gameId) else null
        }
    }

    /**
     * The demos among the store [products]: the title history doesn't tell them apart, the store's public catalog does.
     * Best effort: the products of a failed read count as full games.
     */
    private suspend fun demos(products: List<String>): Set<String> =
        products.distinct().chunked(CATALOG_CHUNK).flatMapTo(mutableSetOf()) { chunk ->
            runCatchingCancellable {
                val resp = http.get(CATALOG) {
                    parameter("bigIds", chunk.joinToString(","))
                    parameter("market", "US")
                    parameter("languages", LOCALE)
                }
                apiJson.parseToJsonElement(resp.bodyAsText()).jsonObject["Products"]?.jsonArray.orEmpty()
                    .map { it.jsonObject }
                    .filter { it["Properties"]?.jsonObject?.get("IsDemo")?.jsonPrimitive?.booleanOrNull == true }
                    .mapNotNull { it.string("ProductId") }
            }.onFailure { Logger.w(it) { "Xbox catalog read failed" } }.getOrDefault(emptyList())
        }

    /** The user's store review of each of the [products], by product id. */
    private suspend fun reviews(userToken: String, products: List<String>): Map<String, ReviewValue> {
        val (uhs, store, _) = xstsToken(userToken, STORE)
        val inFlight = Semaphore(PARALLEL_READS)
        return coroutineScope {
            products.distinct().map { product ->
                async {
                    inFlight.withPermit {
                        runCatchingCancellable {
                            val resp = http.get("$REVIEWS/userreview/$product") {
                                parameter("locale", LOCALE)
                                storeHeaders(uhs, store)
                            }
                            // No review answers `{}`.
                            val review = apiJson.parseToJsonElement(resp.bodyAsText()).jsonObject["review"]?.jsonObject
                            review?.let { product to it.toReviewValue() }
                        }.getOrNull()
                    }
                }
            }.awaitAll().filterNotNull().toMap()
        }
    }

    /** A store review (`{rating: 1–5, title, reviewText}`) as Markdown, its title as a leading bold paragraph. */
    private fun JsonObject.toReviewValue(): ReviewValue {
        val stars = this["rating"]?.jsonPrimitive?.intOrNull
        val title = string("title")?.takeIf { it.isNotBlank() }
        val text = string("reviewText")?.takeIf { it.isNotBlank() }
        val markdown = listOfNotNull(title?.let { "**$it**" }, text).joinToString("\n\n").ifBlank { null }
        return ReviewValue(stars?.takeIf { it in 1..MAX_STARS }?.let { it * STAR_STEP }, markdown)
    }

    /** The (title, text) of a Markdown review: a leading bold paragraph is its title, as [toReviewValue] writes it. */
    private fun reviewParts(markdown: String?): Pair<String, String> {
        val text = markdown.orEmpty()
        val match = TITLE_PREFIX.find(text) ?: return "" to text
        return match.groupValues[1] to text.substring(match.range.last + 1)
    }

    /** The store endpoints want a correlation vector besides the token. */
    private fun HttpRequestBuilder.storeHeaders(uhs: String, store: String) {
        header(HttpHeaders.Authorization, "XBL3.0 x=$uhs;$store")
        header("MS-CV", "gamerlogue.1")
    }

    /** The signed-in user's profile (gamertag + avatar) via the same user→XSTS chain as [ownedGames]. */
    suspend fun profile(accessToken: String): ServiceProfile? {
        val userToken = userToken(accessToken)
        val (uhs, xsts, _) = xstsToken(userToken, XBOX_LIVE)
        val resp = http.get(PROFILE) {
            header(HttpHeaders.Authorization, "XBL3.0 x=$uhs;$xsts")
            header("x-xbl-contract-version", "2")
        }
        val settings = apiJson.parseToJsonElement(resp.bodyAsText()).jsonObject["profileUsers"]?.jsonArray
            ?.firstOrNull()?.jsonObject?.get("settings")?.jsonArray ?: return null
        val byId = settings.associate {
            it.jsonObject.string("id") to it.jsonObject.string("value")
        }
        val gamertag = byId["Gamertag"] ?: return null
        return ServiceProfile(
            username = gamertag,
            avatarUrl = byId["GameDisplayPicRaw"],
            profileUrl = "https://account.xbox.com/en-us/profile?gamertag=$gamertag",
        )
    }

    /** Exchange the MSA [accessToken] for an Xbox Live user token. */
    private suspend fun userToken(accessToken: String): String {
        // ponytail: RPS RpsTicket is the raw MBI_SSL token. If a token from the modern OAuth (d=) flow is
        // used instead, this needs the "d=$accessToken" prefix — tune live if auth fails here.
        val body = buildJsonObject {
            putJsonObject("Properties") {
                put("AuthMethod", "RPS")
                put("SiteName", "user.auth.xboxlive.com")
                put("RpsTicket", accessToken)
            }
            put("RelyingParty", "http://auth.xboxlive.com")
            put("TokenType", "JWT")
        }
        val resp = http.post(USER_AUTH) {
            contentType(ContentType.Application.Json)
            header("x-xbl-contract-version", "1")
            setBody(apiJson.encodeToString(JsonObject.serializer(), body))
        }
        return apiJson.parseToJsonElement(resp.bodyAsText()).jsonObject
            .requireString("Token", "Xbox user token: no Token (access_token invalid?)")
    }

    /** Exchange the [userToken] for an XSTS token for [relyingParty], returning (userhash, xstsToken, xuid). */
    private suspend fun xstsToken(userToken: String, relyingParty: String): Triple<String, String, String> {
        val body = buildJsonObject {
            putJsonObject("Properties") {
                put("SandboxId", "RETAIL")
                putJsonArray("UserTokens") { add(userToken) }
            }
            put("RelyingParty", relyingParty)
            put("TokenType", "JWT")
        }
        val resp = http.post(XSTS_AUTH) {
            contentType(ContentType.Application.Json)
            header("x-xbl-contract-version", "1")
            setBody(apiJson.encodeToString(JsonObject.serializer(), body))
        }
        val obj = apiJson.parseToJsonElement(resp.bodyAsText()).jsonObject
        val token = obj.requireString("Token", "Xbox XSTS: no Token")
        val xui = obj["DisplayClaims"]?.jsonObject?.get("xui")?.jsonArray?.firstOrNull()?.jsonObject
            ?: error("Xbox XSTS: no DisplayClaims")
        val uhs = xui.requireString("uhs", "Xbox XSTS: no uhs")
        // The store's token carries no xuid.
        val xuid = xui.string("xid").orEmpty()
        return Triple(uhs, token, xuid)
    }

    /** A title of the history: its [ref], its store product, when it has one (reviews are by product), and whether it
     *  [isApp] (streaming services, the store itself). */
    private data class Title(val ref: ExternalGameRef, val productId: String?, val isApp: Boolean)

    /** The user's title history (every game launched on the account). */
    private suspend fun titleHistory(uhs: String, xsts: String, xuid: String): List<Title> {
        val resp = http.get(titleHistoryUrl(xuid)) {
            header(HttpHeaders.Authorization, "XBL3.0 x=$uhs;$xsts")
            header("x-xbl-contract-version", "2")
            header(HttpHeaders.AcceptLanguage, "en-US")
        }
        val titles = apiJson.parseToJsonElement(resp.bodyAsText()).jsonObject["titles"]?.jsonArray
            ?: return emptyList()
        return titles.mapNotNull { entry ->
            val o = entry.jsonObject
            // titleHistory spans every title the account ever launched, incl. non-Microsoft ones. Keep
            // only store-packaged titles: those carry a Package Family Name (`pfn`); the rest don't.
            if (o.string("pfn").isNullOrBlank()) return@mapNotNull null
            val name = o.string("name") ?: return@mapNotNull null
            val uid = o.string("titleId") ?: name
            val product = o["detail"]?.jsonObject?.get("availabilities")?.jsonArray?.firstOrNull()?.jsonObject
                ?.string("ProductId")
            Title(ExternalGameRef(uid, name), product, o.string("type").orEmpty().startsWith("App", ignoreCase = true))
        }
    }

    private companion object {
        const val USER_AUTH = "https://user.auth.xboxlive.com/user/authenticate"
        const val XSTS_AUTH = "https://xsts.auth.xboxlive.com/xsts/authorize"
        const val PROFILE = "https://profile.xboxlive.com/users/me/profile/settings" +
            "?settings=Gamertag,GameDisplayPicRaw"
        const val XBOX_LIVE = "http://xboxlive.com"
        const val STORE = "http://mp.microsoft.com/"
        const val REVIEWS = "https://emerald.xboxservices.com/xboxcomfd/ratingsandreviews"
        const val CATALOG = "https://displaycatalog.mp.microsoft.com/v7.0/products"
        const val CATALOG_CHUNK = 20
        const val LOCALE = "en-US"
        const val DEVICE_FAMILY = "Windows.Xbox"
        const val STAR_STEP = 20
        const val MAX_STARS = 5
        const val PARALLEL_READS = 6
        val TITLE_PREFIX = Regex("""^\*\*([^*\n]+)\*\*\n\n""")

        // `detail` also carries the store availabilities, whose product the reviews are keyed by.
        fun titleHistoryUrl(xuid: String) =
            "https://titlehub.xboxlive.com/users/xuid($xuid)/titles/titleHistory/decoration/scid,detail"
    }
}
