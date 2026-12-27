package ke.kotlinke.android254.core.network.connectionrequests

import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import ke.kotlinke.android254.core.network.client.BackendClient
import ke.kotlinke.android254.core.network.common.idempotencyKey
import ke.kotlinke.android254.core.network.community.ConnectionStateDto
import ke.kotlinke.android254.core.network.connectionrequests.models.SendConnectionRequestBodyDto
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

fun interface SendConnectionRequest {
    suspend operator fun invoke(
        memberId: String,
        note: String?,
        idempotencyKey: String,
    ): NetworkResult<ConnectionStateDto>
}

internal class SendConnectionRequestImpl(
    private val client: BackendClient,
) : SendConnectionRequest {
    override suspend fun invoke(
        memberId: String,
        note: String?,
        idempotencyKey: String,
    ): NetworkResult<ConnectionStateDto> =
        safeRequest(
            block = {
                client.httpClient.post("me/connection-requests/$memberId") {
                    idempotencyKey(idempotencyKey)
                    setBody(SendConnectionRequestBodyDto(note))
                }
            },
            decode = { response -> response.body<ConnectionStateDto>() },
        )
}
