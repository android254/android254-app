package ke.kotlinke.android254.core.network.auth

import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import ke.kotlinke.android254.core.network.auth.models.AuthTokensDto
import ke.kotlinke.android254.core.network.auth.models.SupabaseSessionDto
import ke.kotlinke.android254.core.network.client.AuthClient
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest
import kotlinx.serialization.json.JsonObject

fun interface SignInAnonymously {
    suspend operator fun invoke(): NetworkResult<AuthTokensDto>
}

internal class SignInAnonymouslyImpl(
    private val client: AuthClient,
) : SignInAnonymously {
    override suspend fun invoke(): NetworkResult<AuthTokensDto> =
        safeRequest(
            block = { client.httpClient.post("signup") { setBody(JsonObject(emptyMap())) } },
            decode = { response -> response.body<SupabaseSessionDto>().toAuthTokens() },
        )
}
