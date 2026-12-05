package it.maicol07.gamerlogue.services

import co.touchlab.kermit.Logger
import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.http.URLBuilder
import io.ktor.http.URLProtocol
import io.ktor.http.appendPathSegments
import io.ktor.http.isSuccess
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import io.ktor.websocket.send
import it.maicol07.gamerlogue.core.AppPreferences
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.retryWhen
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.koin.core.annotation.Single
import kotlin.time.Duration.Companion.seconds

/**
 * Live game lists of IGDB events, pushed by the backend's Reverb server over the Pusher protocol 7
 * (public channels `events.{id}`, no authentication; see `docs/CONTRACTS.md`, "Event streaming").
 */
@Single
class EventGamesStream(private val preferences: AppPreferences) {
    private val client = HttpClient { install(WebSockets) }

    /**
     * The whole game id list of event [eventId] each time it changes; nothing on subscribe.
     *
     * A dropped connection is retried with backoff, and every reconnection emits `null`: a message may
     * have been missed meanwhile, so the list must be re-read. Completes at once when the server has no
     * Reverb. The key is read before each connection, as the server can be changed in the settings.
     */
    fun gameIds(eventId: Int): Flow<List<Int>?> {
        val channel = "events.$eventId"
        var subscriptions = 0
        // Failures since the last successful subscription: a socket that ran fine starts the backoff over.
        var failures = 0
        return flow {
            val serverUrl = preferences.serverUrl.value
            val response = client.get("$serverUrl/api/broadcasting")
            if (response.status == HttpStatusCode.NotFound) return@flow
            check(response.status.isSuccess()) { "Broadcasting config answered ${response.status}" }
            val key = Json.parseToJsonElement(response.bodyAsText()).jsonObject.getValue("key").jsonPrimitive.content
            client.webSocket(socketUrl(serverUrl, key)) {
                for (frame in incoming) {
                    if (frame !is Frame.Text) continue
                    val message = Json.parseToJsonElement(frame.readText()).jsonObject
                    when (message["event"]?.jsonPrimitive?.content) {
                        "pusher:connection_established" ->
                            send("""{"event":"pusher:subscribe","data":{"channel":"$channel"}}""")
                        "pusher:ping" -> send("""{"event":"pusher:pong","data":{}}""")
                        "pusher_internal:subscription_succeeded" -> {
                            failures = 0
                            if (subscriptions++ > 0) emit(null)
                        }
                        // Pusher sends `data` as a JSON-encoded string.
                        "games.updated" -> emit(
                            Json.parseToJsonElement(message.getValue("data").jsonPrimitive.content)
                                .jsonObject.getValue("games").jsonArray.map { it.jsonPrimitive.int }
                        )
                    }
                }
            }
            error("Reverb closed the connection")
        }.retryWhen { cause, _ ->
            Logger.w(cause, tag = "EventGamesStream") { "Event stream dropped, reconnecting" }
            delay(minOf(1L shl failures++.coerceAtMost(MAX_BACKOFF_SHIFT), MAX_BACKOFF_SECONDS).seconds)
            true
        }
    }

    private fun socketUrl(serverUrl: String, key: String): String = URLBuilder(serverUrl).apply {
        protocol = if (protocol == URLProtocol.HTTPS) URLProtocol.WSS else URLProtocol.WS
        appendPathSegments("app", key)
        parameters.append("protocol", "7")
        parameters.append("client", "gamerlogue")
        parameters.append("version", "1")
    }.buildString()

    private companion object {
        const val MAX_BACKOFF_SHIFT = 6
        const val MAX_BACKOFF_SECONDS = 60L
    }
}
