package ke.kotlinke.android254.core.network.events

import io.ktor.client.call.body
import io.ktor.client.request.get
import ke.kotlinke.android254.core.network.client.BackendClient
import ke.kotlinke.android254.core.network.common.ItemsDto
import ke.kotlinke.android254.core.network.events.models.EventUpdateDto
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

fun interface GetEventUpdates {
    suspend operator fun invoke(eventId: String): NetworkResult<List<EventUpdateDto>>
}

internal class GetEventUpdatesImpl(
    private val client: BackendClient,
) : GetEventUpdates {
    override suspend fun invoke(eventId: String): NetworkResult<List<EventUpdateDto>> =
        safeRequest(
            block = { client.httpClient.get("events/$eventId/updates") },
            decode = { response -> response.body<ItemsDto<EventUpdateDto>>().items },
        )
}
