package ke.kotlinke.android254.core.network.connectionrequests

import io.ktor.client.call.body
import io.ktor.client.request.get
import ke.kotlinke.android254.core.network.client.BackendClient
import ke.kotlinke.android254.core.network.connectionrequests.models.ConnectionRequestsDto
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

fun interface GetConnectionRequests {
    suspend operator fun invoke(): NetworkResult<ConnectionRequestsDto>
}

internal class GetConnectionRequestsImpl(
    private val client: BackendClient,
) : GetConnectionRequests {
    override suspend fun invoke(): NetworkResult<ConnectionRequestsDto> =
        safeRequest(
            block = { client.httpClient.get("me/connection-requests") },
            decode = { response -> response.body<ConnectionRequestsDto>() },
        )
}
