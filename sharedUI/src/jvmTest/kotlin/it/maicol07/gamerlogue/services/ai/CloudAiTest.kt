package it.maicol07.gamerlogue.services.ai

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import it.maicol07.gamerlogue.core.AppPreferences
import it.maicol07.gamerlogue.services.backup.SessionBackupSecrets
import it.maicol07.gamerlogue.ui.FakeLocalAi
import it.maicol07.gamerlogue.ui.defaultPreferences
import kotlinx.coroutines.flow.first
import java.io.IOException

private const val KEY = "test-key"

private val CLAUDE_ANSWER = """
    event: message_start
    data: {"type":"message_start","message":{"content":[],"stop_reason":null}}

    event: content_block_delta
    data: {"type":"content_block_delta","index":0,"delta":{"type":"thinking_delta","thinking":"hm"}}

    event: ping
    data: {"type":"ping"}

    event: content_block_delta
    data: {"type":"content_block_delta","index":1,"delta":{"type":"text_delta","text":"Ci"}}

    event: content_block_delta
    data: {"type":"content_block_delta","index":1,"delta":{"type":"text_delta","text":"ao"}}

    event: message_delta
    data: {"type":"message_delta","delta":{"stop_reason":"end_turn"},"usage":{"output_tokens":2}}

    event: message_stop
    data: {"type":"message_stop"}

""".trimIndent()
private val GEMINI_ANSWER = """
    data: {"candidates":[{"content":{"parts":[{"text":"hm","thought":true},{"text":"Ci"}]}}]}

    data: {"candidates":[{"content":{"parts":[{"text":"ao"}]},"finishReason":"STOP"}]}

""".trimIndent()
private val OPENAI_ANSWER = """
    data: {"choices":[{"delta":{"role":"assistant","content":""},"finish_reason":null}]}

    data: {"choices":[{"delta":{"content":"Ci"},"finish_reason":null}]}

    data: {"choices":[{"delta":{"content":"ao"},"finish_reason":null}]}

    data: {"choices":[{"delta":{},"finish_reason":"stop"}]}

    data: [DONE]

""".trimIndent()

class CloudAiTest : StringSpec({
    "Claude is asked with its key, low effort and a fallback" {
        val service = FakeService(CLAUDE_ANSWER)
        service.ai(CloudProvider.CLAUDE, "claude-opus-5-6").generator(CloudProvider.CLAUDE).generate("Hi") shouldBe "Ciao"

        val request = service.requests.single()
        request.url.toString() shouldBe "https://api.anthropic.com/v1/messages"
        request.headers["x-api-key"] shouldBe KEY
        request.headers["anthropic-beta"] shouldBe "server-side-fallback-2026-07-01"
        val body = request.body.toByteArray().decodeToString()
        body shouldContain """"fallbacks":"default""""
        body shouldContain """"effort":"low""""
    }

    "a Claude model without them is asked plainly" {
        val service = FakeService(CLAUDE_ANSWER)
        service.ai(CloudProvider.CLAUDE, "claude-haiku-4-5").generator(CloudProvider.CLAUDE).generate("Hi") shouldBe "Ciao"

        service.requests.single().headers["anthropic-beta"] shouldBe null
        service.requests.single().body.toByteArray().decodeToString() shouldNotContain "fallbacks"
    }

    "Gemini is asked with the key in a header, and its thoughts are left out" {
        val service = FakeService(GEMINI_ANSWER)
        service.ai(CloudProvider.GEMINI, "gemini-x").generator(CloudProvider.GEMINI).generate("Hi") shouldBe "Ciao"

        val request = service.requests.single()
        request.url.toString() shouldBe "https://generativelanguage.googleapis.com/v1beta/models/gemini-x:streamGenerateContent?alt=sse"
        request.headers["x-goog-api-key"] shouldBe KEY
    }

    "OpenAI is asked at its own address, or at the compatible server's, which never gets OpenAI's key" {
        val service = FakeService(OPENAI_ANSWER)
        val ai = service.ai(CloudProvider.OPENAI, "m")
        ai.generator(CloudProvider.OPENAI).generate("Hi") shouldBe "Ciao"
        service.requests.last().url.toString() shouldBe "https://api.openai.com/v1/chat/completions"
        service.requests.last().headers[HttpHeaders.Authorization] shouldBe "Bearer $KEY"

        ai.setOpenAiServer("http://localhost:1234/v1/")
        service.preferences.openAiBaseUrl.first { it != null }
        service.preferences.cloudModels.first { it.isEmpty() }
        service.preferences.setCloudModel(CloudProvider.OPENAI, "local")
        service.preferences.cloudModels.first { it.isNotEmpty() }
        ai.generator(CloudProvider.OPENAI).generate("Hi")
        service.requests.last().url.toString() shouldBe "http://localhost:1234/v1/chat/completions"
        service.requests.last().headers[HttpHeaders.Authorization] shouldBe null
    }

    "Gemini and OpenAI are asked to think little, only with the models that take it" {
        suspend fun bodyFor(provider: CloudProvider, model: String, answer: String): String {
            val service = FakeService(answer)
            service.ai(provider, model).generator(provider).generate("Hi")
            return service.requests.single().body.toByteArray().decodeToString()
        }
        bodyFor(CloudProvider.GEMINI, "gemini-4-neon", GEMINI_ANSWER) shouldContain """"thinkingConfig":{"thinkingLevel":"LOW"}"""
        bodyFor(CloudProvider.GEMINI, "gemini-2.5-flash", GEMINI_ANSWER) shouldNotContain "thinkingLevel"
        bodyFor(CloudProvider.OPENAI, "gpt-5.5", OPENAI_ANSWER) shouldContain """"reasoning_effort":"low""""
        bodyFor(CloudProvider.OPENAI, "gpt-4o", OPENAI_ANSWER) shouldNotContain "reasoning_effort"
    }

    "each service's answer comes a piece at a time" {
        val answers = mapOf(
            CloudProvider.CLAUDE to CLAUDE_ANSWER,
            CloudProvider.GEMINI to GEMINI_ANSWER,
            CloudProvider.OPENAI to OPENAI_ANSWER,
        )
        answers.forEach { (provider, answer) ->
            val partials = mutableListOf<String>()
            FakeService(answer).ai(provider, "m").generator(provider).generate("Hi", partials::add) shouldBe "Ciao"
            partials shouldContainExactly listOf("Ci", "Ciao")
        }
    }

    "an answer that breaks off, or is blocked, is no answer" {
        reasonOf(CLAUDE_ANSWER.substringBefore("event: message_delta")) shouldBe AiException.Reason.OTHER
        reasonOf(
            CLAUDE_ANSWER.substringBefore("event: message_delta") +
                """data: {"type":"error","error":{"type":"overloaded_error","message":"Overloaded"}}""" + "\n\n"
        ) shouldBe AiException.Reason.OTHER
        val blocked = FakeService("""data: {"promptFeedback":{"blockReason":"SAFETY"}}""" + "\n\n").ai(CloudProvider.GEMINI, "m")
        shouldThrow<AiException> { blocked.generator(CloudProvider.GEMINI).generate("Hi") }.reason shouldBe AiException.Reason.REFUSED
    }

    "a refusal, a cut answer and a wrong key are told apart" {
        reasonOf(CLAUDE_ANSWER.replace("end_turn", "refusal")) shouldBe AiException.Reason.REFUSED
        reasonOf(CLAUDE_ANSWER.replace("end_turn", "max_tokens")) shouldBe AiException.Reason.OTHER
        reasonOf("{}", HttpStatusCode.Unauthorized) shouldBe AiException.Reason.KEY
        reasonOf("{}", HttpStatusCode.TooManyRequests) shouldBe AiException.Reason.QUOTA
        reasonOf("""{"error":{"details":[{"reason":"API_KEY_INVALID"}]}}""", HttpStatusCode.BadRequest) shouldBe AiException.Reason.KEY
        reasonOf("<html>") shouldBe AiException.Reason.OTHER
        reasonOf(null) shouldBe AiException.Reason.NETWORK
    }

    "nothing is sent while AI is off, nor when a model on the device fails" {
        val service = FakeService(CLAUDE_ANSWER)
        val ai = service.ai(CloudProvider.CLAUDE, "claude-opus-5-6")
        val preferences = service.preferences
        preferences.setAiEngine(CloudProvider.CLAUDE)
        preferences.aiEngine.first { it != null }
        val assistant = AiAssistant(preferences, FakeLocalAi { throw AiException("Broken") }, ai)
        shouldThrow<AiException> { assistant.ask("Hi") }

        preferences.setAiEnabled(true)
        preferences.setAiEngine(LocalModel.GEMMA_4_E4B)
        preferences.aiEnabled.first { it }
        preferences.aiEngine.first { it == LocalModel.GEMMA_4_E4B }
        shouldThrow<AiException> { assistant.ask("Hi") }

        service.requests.shouldBeEmpty()
    }

    "the models listed are the ones that write text" {
        val models = """{"models":[{"name":"models/a","supportedGenerationMethods":["generateContent"]},{"name":"models/b"}]}"""
        FakeService(models).ai(CloudProvider.GEMINI, "a").models(CloudProvider.GEMINI) shouldContainExactly listOf("a")
    }

    "a key goes in the clear only to this device or the local network" {
        listOf("https://example.org/v1", "http://localhost:11434/v1", "http://192.168.1.4:8080").forEach { isUsableServer(it) shouldBe true }
        listOf("http://example.org/v1", "http://10.0.0.1.example.org", "example.org", "ftp://localhost", "").forEach {
            isUsableServer(it) shouldBe false
        }
    }

    "a failed connect keeps the working key, server and model" {
        val service = FakeService("{}", HttpStatusCode.Unauthorized)
        val ai = service.ai(CloudProvider.OPENAI, "gpt-4o")
        shouldThrow<AiException> {
            ai.connect(CloudProvider.OPENAI, key = "bad-key", openAiServer = "http://localhost:1234/v1")
        }.reason shouldBe AiException.Reason.KEY

        service.preferences.openAiBaseUrl.value shouldBe null
        service.preferences.cloudModels.value[CloudProvider.OPENAI] shouldBe "gpt-4o"
        (CloudProvider.OPENAI in ai.withKey.value) shouldBe true
        service.requests.single().headers[HttpHeaders.Authorization] shouldBe "Bearer bad-key"
    }

    "a key with non-ASCII or control characters is rejected before hitting HTTP" {
        val service = FakeService("""{"data":[{"id":"m"}]}""")
        val ai = service.ai(CloudProvider.OPENAI, "m")
        shouldThrow<AiException> {
            ai.connect(CloudProvider.OPENAI, key = "sk-\u201Csmart\u201D")
        }.reason shouldBe AiException.Reason.KEY
        shouldThrow<AiException> {
            ai.connect(CloudProvider.OPENAI, key = "sk-line\nbreak")
        }.reason shouldBe AiException.Reason.KEY
        service.requests.shouldBeEmpty()
    }
})

/** A service that always gives [answer], or can't be reached when it is null. */
private class FakeService(answer: String?, status: HttpStatusCode = HttpStatusCode.OK) {
    val requests = mutableListOf<HttpRequestData>()
    lateinit var preferences: AppPreferences
        private set

    private val engine = MockEngine { request ->
        requests += request
        respond(answer ?: throw IOException("Offline"), status, headersOf(HttpHeaders.ContentType, "application/json"))
    }

    suspend fun ai(provider: CloudProvider, model: String): CloudAi {
        preferences = defaultPreferences { setCloudModel(provider, model) }
        return CloudAi(preferences, CloudKeys { SessionBackupSecrets() }, HttpClient(engine) { configureCloudAi() }).also {
            it.setKey(provider, KEY)
            it.ready.first { ready -> provider in ready }
        }
    }
}

private suspend fun reasonOf(answer: String?, status: HttpStatusCode = HttpStatusCode.OK): AiException.Reason {
    val ai = FakeService(answer, status).ai(CloudProvider.CLAUDE, "claude-opus-5-6")
    return shouldThrow<AiException> { ai.generator(CloudProvider.CLAUDE).generate("Hi") }.reason
}
