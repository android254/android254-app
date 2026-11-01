package ke.kotlinke.android254.core.network.auth

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.URLBuilder
import ke.kotlinke.android254.core.network.NetworkConfig
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

/** The auth-flow endpoints of `docs/api/contract.md` → Auth. None of them carries a bearer token. */
interface AuthApi {
    /**
     * Builds the GitHub sign-in URL for `GET /v1/auth/github/authorize`, which the app opens in a browser. No request
     * is made.
     *
     * @param redirectUri the app's callback URI, for example `android254://auth/callback`.
     * @param state a value the app generates and checks on the callback.
     */
    fun gitHubAuthorizeUrl(
        redirectUri: String,
        state: String,
    ): String

    /**
     * `POST /v1/auth/github/token`: exchanges the GitHub code from the callback for a token pair.
     *
     * @param code the one-time code from the callback.
     * @param redirectUri the redirect URI the sign-in URL was built with.
     */
    suspend fun exchangeGitHubCode(
        code: String,
        redirectUri: String,
    ): NetworkResult<AuthTokensDto>

    /**
     * `POST /v1/auth/sign-out`: revokes [refreshToken]. The reply is `204`.
     *
     * @param refreshToken the refresh token to revoke.
     */
    suspend fun signOut(refreshToken: String): NetworkResult<Unit>
}

/** The Ktor-backed [AuthApi]. Paths resolve under `/v1/` through the client's default request. */
internal class KtorAuthApi(
    private val client: HttpClient,
    private val config: NetworkConfig,
) : AuthApi {
    override fun gitHubAuthorizeUrl(
        redirectUri: String,
        state: String,
    ): String =
        URLBuilder("${config.baseUrl.trimEnd('/')}/v1/auth/github/authorize")
            .apply {
                parameters.append("redirectUri", redirectUri)
                parameters.append("state", state)
            }.buildString()

    override suspend fun exchangeGitHubCode(
        code: String,
        redirectUri: String,
    ): NetworkResult<AuthTokensDto> =
        safeRequest(
            block = {
                client.post("auth/github/token") {
                    setBody(GitHubTokenRequestDto(code, redirectUri))
                }
            },
            decode = { response -> response.body<AuthTokensDto>() },
        )

    override suspend fun signOut(refreshToken: String): NetworkResult<Unit> =
        safeRequest {
            client.post("auth/sign-out") {
                setBody(SignOutRequestDto(refreshToken))
            }
        }
}
