package ke.kotlinke.android254.core.network

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.authProviders
import io.ktor.client.plugins.auth.providers.BearerAuthProvider
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.RefreshTokensParams
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.encodedPath
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import ke.kotlinke.android254.core.network.auth.AuthTokensDto
import ke.kotlinke.android254.core.network.auth.RefreshRequestDto
import ke.kotlinke.android254.core.network.auth.TokenStore
import ke.kotlinke.android254.core.network.result.NetworkError
import kotlinx.coroutines.CancellationException

/** The engine for the current platform: OkHttp on Android, Darwin on iOS. */
internal expect fun platformEngine(): HttpClientEngine

/** Path prefix of the auth-flow endpoints, which never carry a bearer token. */
private const val AUTH_PATH_PREFIX = "/v1/auth/"

/**
 * Builds the HTTP client for the backend. Every request goes to `<baseUrl>/v1/` as JSON. Member calls carry
 * `Authorization: Bearer <accessToken>` whenever [tokenStore] holds tokens, and the `/v1/auth/...` calls never do.
 *
 * @param config the backend origin.
 * @param tokenStore the tokens to send; read on every request.
 * @param engine the HTTP engine. Defaults to the platform engine.
 */
fun createHttpClient(
    config: NetworkConfig,
    tokenStore: TokenStore,
    engine: HttpClientEngine = platformEngine(),
): HttpClient =
    HttpClient(engine) {
        install(ContentNegotiation) {
            json(NetworkJson)
        }

        defaultRequest {
            url("${config.baseUrl.trimEnd('/')}/v1/")
            contentType(ContentType.Application.Json)
        }

        install(tokenSyncPlugin(tokenStore))

        install(Auth) {
            bearer {
                sendWithoutRequest { request ->
                    !request.url.encodedPath.startsWith(AUTH_PATH_PREFIX)
                }
                loadTokens {
                    tokenStore.awaitLoaded()
                    tokenStore.tokens.value?.toBearerTokens()
                }
                refreshTokens { refreshAccessTokens(tokenStore) }
            }
        }
    }

/**
 * Ktor caches the bearer token after the first load. This plugin runs before [Auth] on every request and drops that
 * cache when the store's tokens have changed, so the next load reads the store again.
 */
private fun tokenSyncPlugin(tokenStore: TokenStore) =
    createClientPlugin("TokenSync") {
        val owner = client
        var seen: AuthTokensDto? = tokenStore.tokens.value
        onRequest { _, _ ->
            tokenStore.awaitLoaded()
            val current = tokenStore.tokens.value
            if (current != seen) {
                seen = current
                owner.authProviders
                    .filterIsInstance<BearerAuthProvider>()
                    .forEach { it.clearToken() }
            }
        }
    }

/**
 * Thrown from a refresh that failed for a transient reason. The tokens stay in the store, and [safeRequest] turns this
 * into the [error] for the original call.
 */
internal class TokenRefreshFailure(
    val error: NetworkError,
) : Exception()

/**
 * Exchanges the stored refresh token at `auth/refresh`. A 2xx reply saves the new pair, with its rotated refresh
 * token, and returns it. A 400 or 401 means the refresh token is no longer valid: the store is cleared and `null` is
 * returned, so the failed call comes back as `Unauthorized` with no second refresh. Any other reply, and any
 * exception (timeout, no connection), keeps the tokens and throws [TokenRefreshFailure], so the original call fails
 * with the matching [NetworkError] and a later call can refresh again.
 */
private suspend fun RefreshTokensParams.refreshAccessTokens(tokenStore: TokenStore): BearerTokens? {
    val refreshToken = tokenStore.tokens.value?.refreshToken ?: return null
    val response =
        try {
            client.post("auth/refresh") {
                markAsRefreshTokenRequest()
                setBody(RefreshRequestDto(refreshToken))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw TokenRefreshFailure(NetworkError.Unreachable)
        }

    val status = response.status.value
    return when {
        response.status.isSuccess() -> {
            saveRotatedTokens(response, tokenStore)
        }

        status == 400 || status == 401 -> {
            tokenStore.clear()
            null
        }

        else -> {
            throw TokenRefreshFailure(refreshError(status))
        }
    }
}

/** Saves the pair from a 2xx refresh reply. A reply whose body doesn't decode clears the store and gives `null`. */
private suspend fun saveRotatedTokens(
    response: HttpResponse,
    tokenStore: TokenStore,
): BearerTokens? {
    val fresh =
        try {
            response.body<AuthTokensDto>()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            tokenStore.clear()
            return null
        }
    tokenStore.save(fresh)
    return fresh.toBearerTokens()
}

/** The error for a refresh that failed with [status] and kept the tokens: a 5xx is a server error, anything else unknown. */
private fun refreshError(status: Int): NetworkError =
    if (status in 500..599) {
        NetworkError.Server(status, null)
    } else {
        NetworkError.Unknown(status, null)
    }

private fun AuthTokensDto.toBearerTokens(): BearerTokens = BearerTokens(accessToken, refreshToken)
