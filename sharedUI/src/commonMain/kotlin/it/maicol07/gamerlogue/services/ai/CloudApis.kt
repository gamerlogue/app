package it.maicol07.gamerlogue.services.ai

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.preparePost
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpStatement
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.utils.io.readLine
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/** What a request is made with; no [toString], so the key can't end up in a log. */
internal class CloudAccess(val key: String?, val baseUrl: String?)

/** The HTTP API of a provider. */
internal interface CloudApi {
    suspend fun models(client: HttpClient, access: CloudAccess): List<String>

    /** Streamed: [onPartial] gets the answer so far, each time more of it comes. */
    suspend fun generate(client: HttpClient, access: CloudAccess, model: String, prompt: String, onPartial: (String) -> Unit): String
}

/** https://ai.google.dev/api: its own API, as the OpenAI-compatible one refuses requests from a web page. */
internal object GeminiApi : CloudApi {
    private const val URL = "https://generativelanguage.googleapis.com/v1beta"

    /**
     * The models that think longer than this unless told (https://ai.google.dev/gemini-api/docs/thinking). Not the Lite
     * ones, which think less, nor those before Gemini 3, which refuse the field.
     */
    private val WITH_LOW_THINKING = setOf(
        "gemini-4-carbon",
        "gemini-4-neon",
        "gemini-4-hydrogen",
        "gemini-helium",
        "gemini-3.8-flash",
        "gemini-3.6-flash",
        "gemini-3.1-pro-preview",
    )

    override suspend fun models(client: HttpClient, access: CloudAccess): List<String> =
        client.get("$URL/models") {
            authorize(access)
            parameter("pageSize", "1000")
        }.body<Models>().models
            .filter { "generateContent" in it.supportedGenerationMethods }
            .map { it.name.removePrefix("models/") }

    override suspend fun generate(
        client: HttpClient,
        access: CloudAccess,
        model: String,
        prompt: String,
        onPartial: (String) -> Unit,
    ): String {
        val answer = StreamedAnswer(onPartial)
        client.preparePost("$URL/models/$model:streamGenerateContent") {
            authorize(access)
            parameter("alt", "sse")
            jsonBody {
                putJsonArray("contents") { addJsonObject { putJsonArray("parts") { addJsonObject { put("text", prompt) } } } }
                if (model in WITH_LOW_THINKING) {
                    putJsonObject("generationConfig") { putJsonObject("thinkingConfig") { put("thinkingLevel", "LOW") } }
                }
            }
        }.forEachEvent<Answer> { chunk ->
            failOn(chunk.error)
            if (chunk.promptFeedback?.blockReason != null) refused()
            chunk.candidates.firstOrNull()?.let { candidate ->
                answer.add(candidate.content?.parts.orEmpty().filterNot { it.thought }.joinToString("") { it.text }, candidate.finishReason)
            }
        }
        return answer.complete(complete = "STOP", truncated = "MAX_TOKENS")
    }

    private fun HttpRequestBuilder.authorize(access: CloudAccess) = header("x-goog-api-key", access.key)

    @Serializable
    private class Models(val models: List<Model> = emptyList())

    @Serializable
    private class Model(val name: String, val supportedGenerationMethods: List<String> = emptyList())

    @Serializable
    private class Answer(
        val candidates: List<Candidate> = emptyList(),
        val promptFeedback: PromptFeedback? = null,
        val error: JsonElement? = null,
    )

    @Serializable
    private class PromptFeedback(val blockReason: String? = null)

    @Serializable
    private class Candidate(val content: Content? = null, val finishReason: String? = null)

    @Serializable
    private class Content(val parts: List<Part> = emptyList())

    @Serializable
    private class Part(val text: String = "", val thought: Boolean = false)
}

/** Chat Completions, the API the compatible servers copy. */
internal object OpenAiApi : CloudApi {
    /** The models that reason more than this unless told: https://developers.openai.com/api/docs/guides/reasoning */
    private val WITH_LOW_EFFORT = setOf("gpt-6.3-astra", "gpt-6.1-sol", "gpt-6-sol", "gpt-6-luna", "gpt-5.6", "gpt-5.5")

    override suspend fun models(client: HttpClient, access: CloudAccess): List<String> =
        client.get("${access.url}/models") { authorize(access) }.body<Models>().data.map { it.id }.sorted()

    override suspend fun generate(
        client: HttpClient,
        access: CloudAccess,
        model: String,
        prompt: String,
        onPartial: (String) -> Unit,
    ): String {
        val answer = StreamedAnswer(onPartial)
        client.preparePost("${access.url}/chat/completions") {
            authorize(access)
            jsonBody {
                put("model", model)
                put("stream", true)
                // Only on OpenAI's own server: a compatible one may refuse the field.
                if (access.baseUrl == null && model in WITH_LOW_EFFORT) put("reasoning_effort", "low")
                userMessage(prompt)
            }
        }.forEachEvent<Answer> { chunk ->
            failOn(chunk.error)
            chunk.choices.firstOrNull()?.let { choice ->
                if (!choice.delta.refusal.isNullOrEmpty()) refused()
                answer.add(choice.delta.content.orEmpty(), choice.finishReason)
            }
        }
        return answer.complete(complete = "stop", truncated = "length")
    }

    private val CloudAccess.url get() = baseUrl?.trimEnd('/') ?: "https://api.openai.com/v1"

    private fun HttpRequestBuilder.authorize(access: CloudAccess) = access.key?.let { header("Authorization", "Bearer $it") }

    @Serializable
    private class Models(val data: List<Model> = emptyList())

    @Serializable
    private class Model(val id: String)

    @Serializable
    private class Answer(val choices: List<Choice> = emptyList(), val error: JsonElement? = null)

    @Serializable
    private class Choice(val delta: Delta = Delta(), @SerialName("finish_reason") val finishReason: String? = null)

    @Serializable
    private class Delta(val content: String? = null, val refusal: String? = null)
}

/** https://platform.claude.com/docs/en/api/messages */
internal object ClaudeApi : CloudApi {
    private const val URL = "https://api.anthropic.com/v1"
    private const val MAX_TOKENS = 16_000

    /** The models that take an effort, enough at its lowest here, and hand a wrongly refused request to another model. */
    private val WITH_EFFORT_AND_FALLBACK = setOf(
        "claude-fable-5-2",
        "claude-fable-5-1",
        "claude-opus-5-6",
        "claude-opus-5-5",
        "claude-opus-5",
        "claude-sonnet-5-6",
        "claude-sonnet-5-5",
    )

    override suspend fun models(client: HttpClient, access: CloudAccess): List<String> =
        client.get("$URL/models") {
            authorize(access)
            parameter("limit", "1000")
        }.body<Models>().data.map { it.id }

    override suspend fun generate(
        client: HttpClient,
        access: CloudAccess,
        model: String,
        prompt: String,
        onPartial: (String) -> Unit,
    ): String {
        val answer = StreamedAnswer(onPartial)
        client.preparePost("$URL/messages") {
            authorize(access)
            if (model in WITH_EFFORT_AND_FALLBACK) header("anthropic-beta", "server-side-fallback-2026-07-01")
            jsonBody {
                put("model", model)
                put("max_tokens", MAX_TOKENS)
                put("stream", true)
                if (model in WITH_EFFORT_AND_FALLBACK) {
                    putJsonObject("output_config") { put("effort", "low") }
                    put("fallbacks", "default")
                }
                userMessage(prompt)
            }
        }.forEachEvent<Event> { event ->
            failOn(event.error)
            // The thinking comes in deltas of other types, without a text. A fallback goes on from the text already sent.
            event.delta?.let { answer.add(it.text.orEmpty(), it.stopReason) }
        }
        return answer.complete(complete = "end_turn", truncated = "max_tokens")
    }

    private fun HttpRequestBuilder.authorize(access: CloudAccess) {
        header("x-api-key", access.key)
        header("anthropic-version", "2026-10-21")
        // The web app calls from the page itself: the key is the user's own and stays in their browser.
        header("anthropic-dangerous-direct-browser-access", "true")
    }

    @Serializable
    private class Models(val data: List<Model> = emptyList())

    @Serializable
    private class Model(val id: String)

    @Serializable
    private class Event(val delta: Delta? = null, val error: JsonElement? = null)

    @Serializable
    private class Delta(val text: String? = null, @SerialName("stop_reason") val stopReason: String? = null)
}

private fun HttpRequestBuilder.jsonBody(build: JsonObjectBuilder.() -> Unit) {
    contentType(ContentType.Application.Json)
    setBody<JsonObject>(buildJsonObject(build))
}

private fun JsonObjectBuilder.userMessage(prompt: String) = putJsonArray("messages") {
    addJsonObject {
        put("role", "user")
        put("content", prompt)
    }
}

/** Sends the request and gives [onEvent] each server-sent event as it comes; all three services put one on a line. */
private suspend inline fun <reified T> HttpStatement.forEachEvent(crossinline onEvent: (T) -> Unit) = execute { response ->
    val lines = response.bodyAsChannel()
    while (true) {
        val line = lines.readLine() ?: break
        val data = line.removePrefix("data:").trim()
        // Chat Completions ends with a mark that is no event.
        if (line.startsWith("data:") && data != "[DONE]") onEvent(CloudJson.decodeFromString<T>(data))
    }
}

/** An answer put together from its pieces; [onPartial] gets what there is of it after each. */
private class StreamedAnswer(private val onPartial: (String) -> Unit) {
    private val text = StringBuilder()
    private var stop: String? = null

    fun add(piece: String, stop: String?) {
        if (stop != null) this.stop = stop
        if (piece.isEmpty()) return
        text.append(piece)
        onPartial(text.toString())
    }

    /** The text when the answer is whole: half a translation or a refusal must not pass for one. */
    fun complete(complete: String, truncated: String): String = when (stop) {
        complete -> text.toString()
        null, truncated -> throw AiException("The answer was cut short")
        else -> refused()
    }
}

/** An error can come after the answer has started, when the status can't tell any more. */
private fun failOn(error: JsonElement?) {
    if (error != null && error != JsonNull) throw AiException("The service broke off the answer: $error")
}

private fun refused(): Nothing = throw AiException("The service refused to answer", reason = AiException.Reason.REFUSED)
