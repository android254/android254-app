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
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.encodedPath
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import ke.kotlinke.android254.core.network.auth.AuthTokensDto
import ke.kotlinke.android254.core.network.auth.RefreshRequestDto
import ke.kotlinke.android254.core.network.auth.TokenStore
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
 * Exchanges the stored refresh token at `auth/refresh`. On a 2xx reply the new pair, with its rotated refresh token,
 * is saved and returned. Any other reply, or any exception, clears the store and returns `null`, so the failed call
 * comes back as `Unauthorized` with no second refresh.
 */
private suspend fun RefreshTokensParams.refreshAccessTokens(tokenStore: TokenStore): BearerTokens? {
    val refreshToken = tokenStore.tokens.value?.refreshToken ?: return null
    return try {
        val response =
            client.post("auth/refresh") {
                markAsRefreshTokenRequest()
                setBody(RefreshRequestDto(refreshToken))
            }
        if (!response.status.isSuccess()) {
            tokenStore.clear()
            return null
        }
        val fresh = response.body<AuthTokensDto>()
        tokenStore.save(fresh)
        fresh.toBearerTokens()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        tokenStore.clear()
        null
    }
}

private fun AuthTokensDto.toBearerTokens(): BearerTokens = BearerTokens(accessToken, refreshToken)
