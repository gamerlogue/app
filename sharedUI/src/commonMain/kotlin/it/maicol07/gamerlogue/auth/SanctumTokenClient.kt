package it.maicol07.gamerlogue.auth

import io.ktor.client.HttpClient
import io.ktor.client.call.NoTransformationFoundException
import io.ktor.client.call.body
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.request.forms.FormDataContent
import io.ktor.client.request.forms.submitForm
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.http.parameters
import it.maicol07.gamerlogue.extensions.runCatchingCancellable
import kotlinx.io.IOException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Calls the native Sanctum token endpoints without managing local session state. */
internal class SanctumTokenClient(private val httpClient: HttpClient, private val serverUrl: () -> String) {
    suspend fun exchange(code: String, verifier: String): TokenResponse = httpClient.submitForm(
        url = "${serverUrl()}/api/sanctum/token/exchange",
        formParameters = parameters {
            append("code", code)
            append("code_verifier", verifier)
        },
    ).body()

    suspend fun refresh(refreshToken: String): TokenResponse {
        val response = httpClient.post("${serverUrl()}/api/sanctum/token/refresh") {
            expectSuccess = false
            setBody(FormDataContent(parameters { append("refresh_token", refreshToken) }))
        }
        if (response.status == HttpStatusCode.OK) return tokensOf(response)
        // The server is busy or down: it said nothing about the refresh token, which may still be good.
        if (response.status == HttpStatusCode.TooManyRequests || response.status.value >= HttpStatusCode.InternalServerError.value) {
            throw TokenEndpointException(response.status, response.bodyAsText())
        }

        val error = runCatchingCancellable { response.body<TokenErrorResponse>().error }.getOrNull()
        throw AuthenticationLostException(error, response.status)
    }

    suspend fun revoke(refreshToken: String) {
        val response = httpClient.submitForm(
            url = "${serverUrl()}/api/sanctum/token/revoke",
            formParameters = parameters { append("refresh_token", refreshToken) },
        ) { expectSuccess = false }
        if (response.status.value !in SUCCESS_STATUS_CODES) {
            throw TokenEndpointException(response.status, response.bodyAsText())
        }
    }

    private suspend fun tokensOf(response: HttpResponse): TokenResponse = try {
        response.body()
    } catch (e: NoTransformationFoundException) { // A web page: not a Gamerlogue server, or a proxy's answer.
        throw TokenEndpointException(response.status, "not JSON", e)
    }
}

@Serializable
internal data class TokenResponse(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String,
    @SerialName("user_id") val userId: String,
    @SerialName("expires_at") val accessExpiresAt: String,
    @SerialName("refresh_expires_at") val refreshExpiresAt: String,
)

@Serializable
private data class TokenErrorResponse(val error: String)

// IOExceptions because any authenticated request can throw them: background work that tolerates a failed request
// must tolerate these too, or they end the desktop process.
internal class NotAuthenticatedException : IOException("No refreshable authentication session")

internal class AuthenticationLostException(error: String?, status: HttpStatusCode, cause: Throwable? = null) :
    IOException("Authentication lost: status=${status.value}, error=${error ?: "unknown"}", cause)

internal class TokenEndpointException(status: HttpStatusCode, body: String, cause: Throwable? = null) :
    IOException("Token endpoint failed: status=${status.value}, body=$body", cause)

private val SUCCESS_STATUS_CODES = HttpStatusCode.OK.value until HttpStatusCode.MultipleChoices.value
