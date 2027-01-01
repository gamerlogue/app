package it.maicol07.gamerlogue.services.ai

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import io.ktor.serialization.ContentConvertException
import io.ktor.serialization.kotlinx.json.json
import it.maicol07.gamerlogue.core.AppPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** An online service, used with the user's own key. Stored in the settings by name: don't rename. */
enum class CloudProvider(val title: String, internal val api: CloudApi) : AiEngine {
    GEMINI("Google Gemini", GeminiApi),

    /** Also any server that speaks the same API, at the address in the settings. */
    OPENAI("OpenAI", OpenAiApi),
    CLAUDE("Claude", ClaudeApi),
}

/**
 * The online services. Texts leave the device only through here, and only for the provider the user chose: nothing
 * falls back to it when a model on the device fails.
 */
class CloudAi(private val preferences: AppPreferences, private val keys: CloudKeys, private val client: HttpClient) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** The keys in use, read from the credential store at start; kept out of every log and settings value. */
    private val storedKeys = MutableStateFlow<Map<CloudProvider, String>>(emptyMap())

    /** The providers with a key set. */
    val withKey: StateFlow<Set<CloudProvider>> = storedKeys.map { it.keys }.stateIn(scope, SharingStarted.Eagerly, emptySet())

    /** The providers with all they need: a model, and a key unless the server is the user's own. */
    val ready: StateFlow<Set<CloudProvider>> =
        combine(storedKeys, preferences.cloudModels, preferences.openAiBaseUrl) { keys, models, baseUrl ->
            CloudProvider.entries.filterTo(mutableSetOf()) { provider ->
                provider in models && (provider in keys || (provider == CloudProvider.OPENAI && baseUrl != null))
            }
        }.stateIn(scope, SharingStarted.Eagerly, emptySet())

    /** Whether a key set here outlives the app. */
    val persistsKeys: Boolean get() = keys.persists

    init {
        scope.launch {
            CloudProvider.entries.forEach { provider ->
                val key = keys.read(provider) ?: return@forEach
                // A key set meanwhile is newer.
                storedKeys.update { if (provider in it) it else it + (provider to key) }
            }
        }
    }

    /**
     * Points [CloudProvider.OPENAI] at another server, or back at OpenAI's own (null). The key and the model go: they
     * belong to the server they were set for, and the key must not reach another.
     */
    suspend fun setOpenAiServer(url: String?) {
        if (url == preferences.openAiBaseUrl.value) return
        removeKey(CloudProvider.OPENAI)
        preferences.setCloudModel(CloudProvider.OPENAI, null)
        preferences.setOpenAiBaseUrl(url)
    }

    suspend fun setKey(provider: CloudProvider, key: String) {
        storedKeys.update { it + (provider to key) }
        keys.save(provider, key)
    }

    suspend fun removeKey(provider: CloudProvider) {
        storedKeys.update { it - provider }
        keys.remove(provider)
    }

    /** The models [provider] offers to this key; also how a key is checked. */
    suspend fun models(provider: CloudProvider): List<String> = calling(provider) { provider.api.models(client, access(provider)) }

    /**
     * Verifies [key] (and [openAiServer] for [CloudProvider.OPENAI]) against [provider]'s models endpoint, saving
     * them only when the check returns at least one model so a failed attempt never wipes a working setup.
     */
    suspend fun connect(provider: CloudProvider, key: String?, openAiServer: String? = null): List<String> {
        val changingServer = provider == CloudProvider.OPENAI && openAiServer != preferences.openAiBaseUrl.value
        val candidateKey = key ?: storedKeys.value[provider].takeUnless { changingServer }
        validateKey(provider, candidateKey)
        val candidate = CloudAccess(
            key = candidateKey,
            baseUrl = openAiServer.takeIf { provider == CloudProvider.OPENAI },
        )
        val available = calling(provider) { provider.api.models(client, candidate) }
        if (available.isNotEmpty()) {
            if (provider == CloudProvider.OPENAI) setOpenAiServer(openAiServer)
            if (key != null) setKey(provider, key)
        }
        return available
    }

    fun generator(provider: CloudProvider): TextGenerator {
        val model = preferences.cloudModels.value[provider] ?: throw AiException("No model chosen for ${provider.title}")
        return object : TextGenerator {
            override val id = "${provider.name}/$model"
            override val maxPromptLength = MAX_PROMPT_LENGTH
            override val maxAnswerLength = MAX_ANSWER_LENGTH

            override suspend fun generate(prompt: String, onPartial: (String) -> Unit): String =
                calling(provider) { provider.api.generate(client, access(provider), model, prompt, onPartial) }
        }
    }

    private fun access(provider: CloudProvider): CloudAccess {
        val key = storedKeys.value[provider]
        validateKey(provider, key)
        return CloudAccess(
            key = key,
            baseUrl = preferences.openAiBaseUrl.value?.takeIf { provider == CloudProvider.OPENAI },
        )
    }

    private fun validateKey(provider: CloudProvider, key: String?) {
        if (key != null && !key.all { it in '\u0020'..'\u007E' }) {
            throw AiException("${provider.title} key contains invalid header characters", reason = AiException.Reason.KEY)
        }
    }

    private suspend fun <T> calling(provider: CloudProvider, request: suspend () -> T): T = try {
        request()
    } catch (e: ResponseException) {
        val status = e.response.status
        val reason = when {
            status == HttpStatusCode.Unauthorized || status == HttpStatusCode.Forbidden -> AiException.Reason.KEY
            // How Gemini refuses a wrong key.
            status == HttpStatusCode.BadRequest && "API_KEY_INVALID" in e.response.bodyAsText() -> AiException.Reason.KEY
            status == HttpStatusCode.TooManyRequests || status == HttpStatusCode.PaymentRequired -> AiException.Reason.QUOTA
            else -> AiException.Reason.OTHER
        }
        throw AiException("${provider.title} answered $status", e, reason)
    } catch (e: SerializationException) {
        throw AiException("${provider.title} answered something else", e)
    } catch (e: IllegalArgumentException) {
        throw AiException("${provider.title} rejected the request", e, AiException.Reason.KEY)
    } catch (e: IOException) {
        throw AiException("${provider.title} can't be reached", e, AiException.Reason.NETWORK)
    } catch (e: ContentConvertException) {
        throw AiException("${provider.title} answered something else", e)
    } catch (@Suppress("TooGenericExceptionCaught") e: Error) {
        // All a browser says when it can't connect; Ktor passes it on as a plain error.
        if (e.message != "Fail to fetch") throw e
        throw AiException("${provider.title} can't be reached", e, AiException.Reason.NETWORK)
    }

    private companion object {
        /** Far below what the services take: it bounds what one tap can cost. */
        const val MAX_PROMPT_LENGTH = 40_000
        const val MAX_ANSWER_LENGTH = 12_000
    }
}

/** A client of its own: the app's others add the user's Gamerlogue session, which must not reach these services. */
internal fun cloudAiClient() = HttpClient { configureCloudAi() }

internal fun HttpClientConfig<*>.configureCloudAi() {
    expectSuccess = true
    install(ContentNegotiation) { json(CloudJson) }
    install(HttpTimeout) {
        requestTimeoutMillis = 3.minutes.inWholeMilliseconds
        connectTimeoutMillis = 15.seconds.inWholeMilliseconds
        socketTimeoutMillis = 3.minutes.inWholeMilliseconds
    }
}

internal val CloudJson = Json { ignoreUnknownKeys = true }

/** Whether a key can be sent to [url]: encrypted, or a server on this device or the local network. */
internal fun isUsableServer(url: String): Boolean {
    val parsed = runCatching { Url(url) }.getOrNull() ?: return false
    val isLocal = parsed.host == "localhost" || LOCAL_ADDRESS.matches(parsed.host)
    return parsed.host.isNotBlank() && (url.startsWith("https://") || (url.startsWith("http://") && isLocal))
}

private val LOCAL_ADDRESS = Regex("""(127|10|192\.168|172\.(1[6-9]|2\d|3[01]))(\.\d{1,3})+""")
