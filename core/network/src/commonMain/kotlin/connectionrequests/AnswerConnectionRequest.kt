package ke.kotlinke.android254.core.network.connectionrequests

import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.post
import ke.kotlinke.android254.core.network.client.BackendClient
import ke.kotlinke.android254.core.network.community.ConnectionDto
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

interface AnswerConnectionRequest {
    suspend fun withdraw(memberId: String): NetworkResult<Unit>

    suspend fun accept(memberId: String): NetworkResult<ConnectionDto>

    suspend fun ignore(memberId: String): NetworkResult<Unit>

    suspend fun restore(memberId: String): NetworkResult<Unit>
}

internal class AnswerConnectionRequestImpl(
    private val client: BackendClient,
) : AnswerConnectionRequest {
    override suspend fun withdraw(memberId: String): NetworkResult<Unit> = safeRequest(block = { client.httpClient.delete("me/connection-requests/$memberId") })

    override suspend fun accept(memberId: String): NetworkResult<ConnectionDto> =
        safeRequest(
            block = { client.httpClient.post("me/connection-requests/$memberId/accept") },
            decode = { response -> response.body<ConnectionDto>() },
        )

    override suspend fun ignore(memberId: String): NetworkResult<Unit> = safeRequest(block = { client.httpClient.post("me/connection-requests/$memberId/ignore") })

    override suspend fun restore(memberId: String): NetworkResult<Unit> = safeRequest(block = { client.httpClient.post("me/connection-requests/$memberId/restore") })
}
