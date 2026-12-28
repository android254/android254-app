package ke.kotlinke.android254.core.network.auth

import io.ktor.client.request.bearerAuth
import io.ktor.client.request.post
import ke.kotlinke.android254.core.network.client.AuthClient
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

fun interface SignOut {
    suspend operator fun invoke(accessToken: String): NetworkResult<Boolean>
}

internal class SignOutImpl(
    private val client: AuthClient,
) : SignOut {
    override suspend fun invoke(accessToken: String): NetworkResult<Boolean> =
        safeRequest(
            block = { client.httpClient.post("logout") { bearerAuth(accessToken) } },
            decode = { true },
        )
}
