package it.maicol07.gamerlogue.services

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.decodeFromJsonElement

private val resultJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
    // An unknown status from a tracker script falls back to null instead of failing the whole list.
    coerceInputValues = true
}

/** Unwrap one optional layer of JSON-string quoting some transports add around the bridge result. */
internal fun cleanJsResult(raw: String?): String? {
    val s = raw?.trim()?.takeUnless { it.isEmpty() || it == "null" } ?: return null
    return runCatching { resultJson.decodeFromString<String>(s) }.getOrDefault(s)
}

/**
 * Unwrap a `{token, out}` bridge reply: the `out` JSON of the reply for step [token], or null for a reply
 * from another (earlier, timed-out) step or a malformed one.
 */
internal fun unwrapBridgeReply(json: String?, token: Int): String? {
    val reply = json?.let { runCatching { resultJson.parseToJsonElement(it) as? JsonObject }.getOrNull() } ?: return null
    return reply["out"]?.toString().takeIf { (reply["token"] as? JsonPrimitive)?.content == token.toString() }
}

/** A store read that failed (timeout, script error, unreadable payload) rather than found nothing. */
class ServiceReadException(message: String, cause: Throwable? = null) : IllegalStateException(message, cause)

private fun decodeRefs(element: JsonElement): List<ExternalGameRef> = resultJson.decodeFromJsonElement(element)

/**
 * Parse the `[{uid,name}, …]` JSON a connector script delivers through the WebView JS bridge. A failure (no
 * result, an `{error}` payload, invalid JSON or a malformed ref) throws [ServiceReadException]: it must never
 * look like an empty library, which sync would treat as authoritative. Only a successful `[]` is empty.
 */
@Suppress("ThrowsCount")
internal fun parseRefsJson(raw: String?): List<ExternalGameRef> {
    val s = cleanJsResult(raw) ?: throw ServiceReadException("Service read timed out")
    try {
        val element = resultJson.parseToJsonElement(s)
        if (element is JsonObject) {
            throw ServiceReadException(
                (element["error"] as? JsonPrimitive)?.content ?: "Unexpected service read result",
            )
        }
        return decodeRefs(element)
    } catch (e: SerializationException) {
        throw ServiceReadException("Unreadable service read result: ${e.message}", e)
    }
}

/**
 * Why a write left a selected game out: reported by its script (`__glSkip`) or, for [UNCONFIRMED], inferred. The
 * [fromRead] ones say instead why a library read left out something the account holds. A [settled] one leaves nothing
 * to write, so it's no failure of the sync.
 */
enum class SkipReason(val fromRead: Boolean = false, val settled: Boolean = false) {
    ALREADY_PRESENT(settled = true),

    /** The service doesn't sell or show the game any more. */
    DELISTED(settled = true),
    NO_PLATFORM,
    PLATFORM_REJECTED,
    REJECTED,
    NOTES_TOO_LONG,
    UNREADABLE,
    NOT_FOUND,
    UNCONFIRMED,
    UNSUPPORTED_ACCOUNT,

    /** The review text is too short for the service: only the rating went. */
    TEXT_TOO_SHORT,

    /** The review waits for the user to approve its translation (see [ReviewTranslations]). */
    TRANSLATION_TO_APPROVE,

    /** The service tells a completion level by the time logged for it, and the game has none: the level wasn't set. */
    NO_PLAY_TIME,

    /** A demo, a beta or a playtest. */
    TEST_VERSION(fromRead = true),
    SOFTWARE(fromRead = true),

    /** A video, a soundtrack or anything else the store sells besides games. */
    NOT_A_GAME(fromRead = true),
}

/**
 * A game a write (or a read, see [SkipReason.fromRead]) left out, by [name] as the script reports it; the IGDB game and
 * its cover once the sync knows them.
 */
@Serializable
data class SkippedWrite(
    val name: String,
    val reason: SkipReason,
    val gameId: Int? = null,
    val coverImageId: String? = null,
)

internal class ScriptWriteException(
    message: String,
    val written: List<ExternalGameRef>,
    cause: Throwable? = null,
) : IllegalStateException(message, cause)

/** A failed write retains the confirmed prefix so it can be checkpointed before surfacing the error. */
@Suppress("ThrowsCount")
internal fun parseWriteResult(raw: String?): List<ExternalGameRef> {
    val value = cleanJsResult(raw) ?: throw ScriptWriteException("Tracker write timed out", emptyList())
    try {
        val result = resultJson.parseToJsonElement(value)
        if (result is JsonObject) {
            val written = try {
                result["written"]?.let(::decodeRefs).orEmpty()
            } catch (ignored: SerializationException) {
                emptyList()
            }
            throw ScriptWriteException(
                (result["error"] as? JsonPrimitive)?.content ?: "Unexpected tracker write result",
                written,
            )
        }
        return decodeRefs(result)
    } catch (e: SerializationException) {
        throw ScriptWriteException("Unreadable tracker write result: ${e.message}", emptyList(), e)
    }
}

/** Parse the `{username, avatarUrl, profileUrl}` JSON a [ServiceConnector.profile] script delivers
 *  through the bridge. Null on error or an empty username. */
internal fun parseProfileJson(raw: String?): ServiceProfile? {
    val s = cleanJsResult(raw) ?: return null
    return runCatching { resultJson.decodeFromString<ServiceProfile>(s) }
        .getOrNull()?.takeIf { it.username.isNotBlank() }
        // Scripts send "" for a missing avatar/page; that is "none", not an image URL to load.
        ?.let { it.copy(avatarUrl = it.avatarUrl?.ifBlank { null }, profileUrl = it.profileUrl?.ifBlank { null }) }
}

/**
 * Parse the credential a [DataSource.Api] credential script delivers through the bridge: a plain
 * string (`out = token`). Blank when the script found none — an empty or missing value makes the
 * wrapper fall back to its `[]` sentinel, as a thrown error does.
 */
internal fun parseCredentialJson(raw: String?): String {
    val s = cleanJsResult(raw) ?: return ""
    return if (s.startsWith("[")) "" else s
}
