package it.maicol07.gamerlogue.services.ai

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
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

    suspend fun generate(client: HttpClient, access: CloudAccess, model: String, prompt: String): String
}

/** https://ai.google.dev/api: its own API, as the OpenAI-compatible one refuses requests from a web page. */
internal object GeminiApi : CloudApi {
    private const val URL = "https://generativelanguage.googleapis.com/v1beta"

    override suspend fun models(client: HttpClient, access: CloudAccess): List<String> =
        client.get("$URL/models") {
            authorize(access)
            parameter("pageSize", "1000")
        }.body<Models>().models
            .filter { "generateContent" in it.supportedGenerationMethods }
            .map { it.name.removePrefix("models/") }

    override suspend fun generate(client: HttpClient, access: CloudAccess, model: String, prompt: String): String {
        val answer = client.post("$URL/models/$model:generateContent") {
            authorize(access)
            jsonBody { putJsonArray("contents") { addJsonObject { putJsonArray("parts") { addJsonObject { put("text", prompt) } } } } }
        }.body<Answer>()
        // A blocked prompt has no candidate at all.
        val candidate = answer.candidates.firstOrNull() ?: refused()
        return completeAnswer(
            candidate.content?.parts.orEmpty().filterNot { it.thought }.joinToString("") { it.text },
            stop = candidate.finishReason,
            complete = "STOP",
            truncated = "MAX_TOKENS",
        )
    }

    private fun HttpRequestBuilder.authorize(access: CloudAccess) = header("x-goog-api-key", access.key)

    @Serializable
    private class Models(val models: List<Model> = emptyList())

    @Serializable
    private class Model(val name: String, val supportedGenerationMethods: List<String> = emptyList())

    @Serializable
    private class Answer(val candidates: List<Candidate> = emptyList())

    @Serializable
    private class Candidate(val content: Content? = null, val finishReason: String? = null)

    @Serializable
    private class Content(val parts: List<Part> = emptyList())

    @Serializable
    private class Part(val text: String = "", val thought: Boolean = false)
}

/** Chat Completions, the API the compatible servers copy. */
internal object OpenAiApi : CloudApi {
    override suspend fun models(client: HttpClient, access: CloudAccess): List<String> =
        client.get("${access.url}/models") { authorize(access) }.body<Models>().data.map { it.id }.sorted()

    override suspend fun generate(client: HttpClient, access: CloudAccess, model: String, prompt: String): String {
        val choice = client.post("${access.url}/chat/completions") {
            authorize(access)
            jsonBody {
                put("model", model)
                userMessage(prompt)
            }
        }.body<Answer>().choices.firstOrNull() ?: refused()
        return completeAnswer(choice.message.content.orEmpty(), stop = choice.finishReason, complete = "stop", truncated = "length")
    }

    private val CloudAccess.url get() = baseUrl?.trimEnd('/') ?: "https://api.openai.com/v1"

    private fun HttpRequestBuilder.authorize(access: CloudAccess) = access.key?.let { header("Authorization", "Bearer $it") }

    @Serializable
    private class Models(val data: List<Model> = emptyList())

    @Serializable
    private class Model(val id: String)

    @Serializable
    private class Answer(val choices: List<Choice> = emptyList())

    @Serializable
    private class Choice(val message: Message, @SerialName("finish_reason") val finishReason: String? = null)

    @Serializable
    private class Message(val content: String? = null)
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

    override suspend fun generate(client: HttpClient, access: CloudAccess, model: String, prompt: String): String {
        val answer = client.post("$URL/messages") {
            authorize(access)
            if (model in WITH_EFFORT_AND_FALLBACK) header("anthropic-beta", "server-side-fallback-2026-07-01")
            jsonBody {
                put("model", model)
                put("max_tokens", MAX_TOKENS)
                if (model in WITH_EFFORT_AND_FALLBACK) {
                    putJsonObject("output_config") { put("effort", "low") }
                    put("fallbacks", "default")
                }
                userMessage(prompt)
            }
        }.body<Answer>()
        return completeAnswer(
            answer.content.filter { it.type == "text" }.joinToString("") { it.text.orEmpty() },
            stop = answer.stopReason,
            complete = "end_turn",
            truncated = "max_tokens",
        )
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
    private class Answer(val content: List<Block> = emptyList(), @SerialName("stop_reason") val stopReason: String? = null)

    @Serializable
    private class Block(val type: String, val text: String? = null)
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

/** [text] when the answer is whole: half a translation or a refusal must not pass for one. */
private fun completeAnswer(text: String, stop: String?, complete: String, truncated: String): String = when (stop) {
    complete, null -> text
    truncated -> throw AiException("The answer was cut short")
    else -> refused()
}

private fun refused(): Nothing = throw AiException("The service refused to answer", reason = AiException.Reason.REFUSED)
