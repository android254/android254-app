package ke.kotlinke.android254.core.network.auth

import io.ktor.client.call.body
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import ke.kotlinke.android254.core.network.auth.models.AuthTokensDto
import ke.kotlinke.android254.core.network.auth.models.RefreshTokenRequestDto
import ke.kotlinke.android254.core.network.auth.models.SupabaseSessionDto
import ke.kotlinke.android254.core.network.client.AuthClient
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

// Internal: only BackendClient's bearer plugin refreshes, so two refreshes can't race and rotate the token twice.
internal fun interface RefreshSession {
    suspend operator fun invoke(refreshToken: String): NetworkResult<AuthTokensDto>
}

internal class RefreshSessionImpl(
    private val client: AuthClient,
) : RefreshSession {
    override suspend fun invoke(refreshToken: String): NetworkResult<AuthTokensDto> =
        safeRequest(
            block = {
                client.httpClient.post("token") {
                    parameter("grant_type", "refresh_token")
                    setBody(RefreshTokenRequestDto(refreshToken))
                }
            },
            decode = { response -> response.body<SupabaseSessionDto>().toAuthTokens() },
        )
}
