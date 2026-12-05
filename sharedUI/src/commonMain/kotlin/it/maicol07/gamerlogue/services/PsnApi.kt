package it.maicol07.gamerlogue.services

import co.touchlab.kermit.Logger
import io.ktor.client.HttpClient
import io.ktor.client.request.forms.FormDataContent
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.Parameters
import it.maicol07.gamerlogue.extensions.runCatchingCancellable
import it.maicol07.gamerlogue.services.connectors.PsnConnector
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Minimal PSN API client (psn-api style), run from Kotlin so it isn't subject to browser CORS.
 *
 * The only browser step is grabbing the `npsso` cookie from a logged-in session (see [PsnConnector]).
 * Owned games come from **trophy titles** (every game played on any console — PS3/Vita/PS4/PS5,
 * incl. disc games — unlike the purchased GraphQL, which is PS4/PS5 digital only). The HTTP client must
 * NOT follow redirects (the auth code is read from the authorizing 302 `Location`).
 */
class PsnApi(private val http: HttpClient) {

    /** Exchange an [npsso] cookie for a bearer access token (authorize → code → token). */
    suspend fun accessToken(npsso: String): String {
        val authResp = http.get(AUTHORIZE) {
            parameter("access_type", "offline")
            parameter("client_id", CLIENT_ID)
            parameter("redirect_uri", REDIRECT)
            parameter("response_type", "code")
            parameter("scope", SCOPE)
            header(HttpHeaders.Cookie, "npsso=$npsso")
        }
        val location = authResp.headers[HttpHeaders.Location] ?: error("PSN authorize: no redirect (npsso invalid?)")
        val code = CODE_REGEX.find(location)?.groupValues?.get(1) ?: error("PSN authorize: no code")

        val tokenResp = http.post(TOKEN) {
            header(HttpHeaders.Authorization, "Basic $BASIC")
            setBody(
                FormDataContent(
                    Parameters.build {
                        append("grant_type", "authorization_code")
                        append("code", code)
                        append("redirect_uri", REDIRECT)
                        append("token_format", "jwt")
                    },
                ),
            )
        }
        return apiJson.parseToJsonElement(tokenResp.bodyAsText()).jsonObject
            .requireString("access_token", "PSN token: no access_token")
    }

    /** The signed-in user's profile (onlineId + avatar). PSN profiles aren't publicly web-linkable. */
    suspend fun profile(token: String): ServiceProfile? {
        // The profiles endpoint rejects "me" (400); it needs the numeric accountId from the account service first.
        val accountResp = http.get(MY_ACCOUNT) {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        val accountId = apiJson.parseToJsonElement(accountResp.bodyAsText()).jsonObject
            .requireString("accountId", "PSN account: no accountId")

        val resp = http.get("$PROFILE_BASE/$accountId/profiles") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        val obj = apiJson.parseToJsonElement(resp.bodyAsText()).jsonObject
        val onlineId = obj.string("onlineId") ?: return null
        val avatar = obj["avatars"]?.jsonArray
            ?.map { it.jsonObject }
            ?.firstOrNull { it["size"]?.jsonPrimitive?.content == "xl" || it["size"]?.jsonPrimitive?.content == "l" }
            ?.get("url")?.jsonPrimitive?.content
            ?.replaceFirst("http://", "https://") // PSN returns cleartext avatar URLs, blocked on Android
        return ServiceProfile(username = onlineId, avatarUrl = avatar)
    }

    /** The user's games via trophy titles (paginated). Names drive the IGDB name-fallback match. */
    suspend fun ownedGames(token: String): List<ExternalGameRef> {
        val out = mutableListOf<ExternalGameRef>()
        var offset = 0
        repeat(MAX_PAGES) {
            val resp = http.get(TROPHY_TITLES) {
                parameter("limit", PAGE_SIZE)
                parameter("offset", offset)
                header(HttpHeaders.Authorization, "Bearer $token")
            }
            val obj = apiJson.parseToJsonElement(resp.bodyAsText()).jsonObject
            val titles = obj["trophyTitles"]?.jsonArray ?: return out
            titles.forEach { entry ->
                val o = entry.jsonObject
                val name = o.string("trophyTitleName") ?: return@forEach
                val uid = o.string("npCommunicationId") ?: name
                out.add(ExternalGameRef(uid, name))
            }
            val total = obj["totalItemCount"]?.jsonPrimitive?.intOrNull ?: out.size
            offset += titles.size
            if (titles.isEmpty() || offset >= total) return withReviews(token, out)
        }
        return withReviews(token, out)
    }

    /** The [refs] with the user's PlayStation Store reviews, matched by name (best effort: none on a failure). */
    private suspend fun withReviews(token: String, refs: List<ExternalGameRef>): List<ExternalGameRef> {
        val reviews = runCatchingCancellable { reviews(token) }
            .onFailure { Logger.w(it) { "PSN reviews read failed" } }
            .getOrDefault(emptyMap())
        return refs.map { ref -> reviews[nameKey(ref.name)]?.let { ref.copy(rating = it.rating, review = it.text) } ?: ref }
    }

    /**
     * The user's store reviews by game name, as the PlayStation app reads them: the game list gives each purchased
     * game's concept, and the store GraphQL (`wcaProductUserReviewRetrieveByConceptId`, with the app's bearer token)
     * its review — `{rating, title, comment}`, all null when there is none. Trophy titles carry no concept, hence
     * the names. ponytail: the rating is taken as stars 1–5, as the store shows it; no account had one to check.
     */
    private suspend fun reviews(token: String): Map<String, ReviewValue> {
        val titles = apiJson.parseToJsonElement(
            http.get(GAME_LIST) {
                parameter("categories", "ps4_game,ps5_native_game")
                parameter("limit", GAME_LIST_SIZE)
                header(HttpHeaders.Authorization, "Bearer $token")
            }.bodyAsText(),
        ).jsonObject["titles"]?.jsonArray.orEmpty().map { it.jsonObject }
        val inFlight = Semaphore(PARALLEL_READS)
        return coroutineScope {
            titles.mapNotNull { title ->
                val name = title.string("name") ?: return@mapNotNull null
                val concept = title["concept"]?.jsonObject?.get("id")?.jsonPrimitive?.content ?: return@mapNotNull null
                async {
                    val review = inFlight.withPermit { runCatchingCancellable { review(token, concept) }.getOrNull() }
                    review?.let { nameKey(name) to it }
                }
            }.awaitAll().filterNotNull().toMap()
        }
    }

    private suspend fun review(token: String, concept: String): ReviewValue? {
        val body = http.get(STORE_GRAPHQL) {
            parameter("operationName", "wcaProductUserReviewRetrieveByConceptId")
            parameter("variables", """{"conceptId":"$concept"}""")
            parameter("extensions", """{"persistedQuery":{"version":1,"sha256Hash":"$USER_REVIEW_HASH"}}""")
            header(HttpHeaders.Authorization, "Bearer $token")
            header(HttpHeaders.ContentType, "application/json")
        }.bodyAsText()
        val review = apiJson.parseToJsonElement(body).jsonObject["data"]?.jsonObject
            ?.get("myReviewForProductByConceptIdRetrieve") as? JsonObject ?: return null
        val stars = review["rating"]?.jsonPrimitive?.intOrNull?.takeIf { it in 1..MAX_STARS }
        val title = review.string("title")?.takeIf { it.isNotBlank() }
        val comment = review.string("comment")?.takeIf { it.isNotBlank() }
        val text = listOfNotNull(title?.let { "**$it**" }, comment).joinToString("\n\n").ifBlank { null }
        return ReviewValue(stars?.let { it * STAR_STEP }, text).takeUnless { it.isEmpty }
    }

    /** A game name as both lists can match it: case, symbols (® ™) and spacing ignored. */
    private fun nameKey(name: String) = name.lowercase().filter { it.isLetterOrDigit() }

    private companion object {
        const val CLIENT_ID = "09515159-7237-4370-9b40-3806e67c0891"
        const val CLIENT_SECRET = "ucPjka5tntB2KqsP"
        const val REDIRECT = "com.scee.psxandroid.scecompcall://redirect"
        const val SCOPE = "psn:mobile.v2.core psn:clientapp"
        const val AUTHORIZE = "https://ca.account.sony.com/api/authz/v3/oauth/authorize"
        const val TOKEN = "https://ca.account.sony.com/api/authz/v3/oauth/token"
        const val TROPHY_TITLES = "https://m.np.playstation.com/api/trophy/v1/users/me/trophyTitles"
        const val MY_ACCOUNT = "https://dms.api.playstation.com/api/v1/devices/accounts/me"
        const val PROFILE_BASE = "https://m.np.playstation.com/api/userProfile/v1/internal/users"
        const val PAGE_SIZE = 100
        const val GAME_LIST = "https://m.np.playstation.com/api/gamelist/v2/users/me/titles"
        const val GAME_LIST_SIZE = 500
        const val STORE_GRAPHQL = "https://m.np.playstation.com/api/graphql/v1/op"
        const val USER_REVIEW_HASH = "e34a6ccfda7e0244d0ed35cec16c71be51aeb61a8b57fbb67f092e452b6043be"
        const val PARALLEL_READS = 6
        const val MAX_STARS = 5
        const val STAR_STEP = 20
        const val MAX_PAGES = 50
        val CODE_REGEX = Regex("code=([^&]+)")
        val BASIC = basicAuth(CLIENT_ID, CLIENT_SECRET)
    }
}
