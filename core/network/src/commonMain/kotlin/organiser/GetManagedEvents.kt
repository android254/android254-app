package ke.kotlinke.android254.core.network.organiser

import io.ktor.client.call.body
import io.ktor.client.request.get
import ke.kotlinke.android254.core.network.client.BackendClient
import ke.kotlinke.android254.core.network.common.ItemsDto
import ke.kotlinke.android254.core.network.organiser.models.ManagedEventDto
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

interface GetManagedEvents {
    suspend fun all(): NetworkResult<ItemsDto<ManagedEventDto>>

    suspend fun one(id: String): NetworkResult<ManagedEventDto>
}

internal class GetManagedEventsImpl(
    private val client: BackendClient,
) : GetManagedEvents {
    override suspend fun all(): NetworkResult<ItemsDto<ManagedEventDto>> =
        safeRequest(
            block = { client.httpClient.get("organiser/events") },
            decode = { response -> response.body<ItemsDto<ManagedEventDto>>() },
        )

    override suspend fun one(id: String): NetworkResult<ManagedEventDto> =
        safeRequest(
            block = { client.httpClient.get("organiser/events/$id") },
            decode = { response -> response.body<ManagedEventDto>() },
        )
}
