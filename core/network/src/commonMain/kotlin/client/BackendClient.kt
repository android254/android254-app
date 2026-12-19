package ke.kotlinke.android254.core.network.client

import io.ktor.client.HttpClient
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.authProviders
import io.ktor.client.plugins.auth.providers.BearerAuthProvider
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.request
import io.ktor.http.HttpStatusCode
import io.ktor.http.encodedPath
import ke.kotlinke.android254.core.network.NetworkConfig
import ke.kotlinke.android254.core.network.TokenRefreshFailure
import ke.kotlinke.android254.core.network.auth.GITHUB_LINK_PATH
import ke.kotlinke.android254.core.network.auth.RefreshSession
import ke.kotlinke.android254.core.network.auth.TokenStore
import ke.kotlinke.android254.core.network.auth.models.AuthTokensDto
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult

internal interface BackendClient {
    val httpClient: HttpClient
}

internal class BackendClientImpl(
    config: NetworkConfig,
    private val tokenStore: TokenStore,
    private val refreshSession: RefreshSession,
    builder: HttpClientBuilder,
) : BackendClient {
    override val httpClient: HttpClient =
        builder.build("${config.baseUrl.trimEnd('/')}/v1/") {
            install(tokenSyncPlugin())

            install(Auth) {
                reAuthorizeOnResponse { it.isSessionRejected() }
                bearer {
                    sendWithoutRequest { true }
                    loadTokens {
                        tokenStore.awaitLoaded()
                        tokenStore.tokens.value?.toBearerTokens()
                    }
                    refreshTokens { refreshAccessTokens() }
                }
            }
        }

    // Ktor caches the bearer token after the first load; drop that cache whenever the stored tokens change.
    private fun tokenSyncPlugin() =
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

    // A rejected refresh token clears the store and returns null, so the call fails as Unauthorized with no retry.
    // A transient failure keeps the tokens and throws, so the call fails with that error and a later call can retry.
    private suspend fun refreshAccessTokens(): BearerTokens? {
        val refreshToken = tokenStore.tokens.value?.refreshToken ?: return null
        return when (val result = refreshSession(refreshToken)) {
            is NetworkResult.Success -> {
                tokenStore.save(result.value)
                result.value.toBearerTokens()
            }

            is NetworkResult.Failure -> {
                if (result.error.isRejectedRefresh()) {
                    tokenStore.clear()
                    null
                } else {
                    throw TokenRefreshFailure(result.error.asTransientRefreshError())
                }
            }
        }
    }
}

// Supabase Auth answers an expired access token with 403, where the backend answers 401.
private fun HttpResponse.isSessionRejected(): Boolean =
    status == HttpStatusCode.Unauthorized ||
        (status == HttpStatusCode.Forbidden && request.url.encodedPath == GITHUB_LINK_PATH)

private fun NetworkError.isRejectedRefresh(): Boolean =
    when (this) {
        NetworkError.Unauthorized, is NetworkError.Validation -> true
        is NetworkError.Unknown -> status == 400 || status in 200..299
        else -> false
    }

private fun NetworkError.asTransientRefreshError(): NetworkError =
    if (this is NetworkError.Unknown && status != null && status in 500..599) {
        NetworkError.Server(status, message)
    } else {
        this
    }

private fun AuthTokensDto.toBearerTokens(): BearerTokens = BearerTokens(accessToken, refreshToken)
