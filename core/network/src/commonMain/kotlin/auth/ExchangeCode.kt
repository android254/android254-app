package ke.kotlinke.android254.core.network.auth

import io.ktor.client.call.body
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import ke.kotlinke.android254.core.network.auth.models.AuthTokensDto
import ke.kotlinke.android254.core.network.auth.models.PkceTokenRequestDto
import ke.kotlinke.android254.core.network.auth.models.SupabaseSessionDto
import ke.kotlinke.android254.core.network.client.AuthClient
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

fun interface ExchangeCode {
    suspend operator fun invoke(
        authCode: String,
        codeVerifier: String,
    ): NetworkResult<AuthTokensDto>
}

internal class ExchangeCodeImpl(
    private val client: AuthClient,
) : ExchangeCode {
    override suspend fun invoke(
        authCode: String,
        codeVerifier: String,
    ): NetworkResult<AuthTokensDto> =
        safeRequest(
            block = {
                client.httpClient.post("token") {
                    parameter("grant_type", "pkce")
                    setBody(PkceTokenRequestDto(authCode, codeVerifier))
                }
            },
            decode = { response -> response.body<SupabaseSessionDto>().toAuthTokens() },
        )
}
