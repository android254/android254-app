package ke.kotlinke.android254.core.network.organiser

import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.post
import ke.kotlinke.android254.core.network.client.BackendClient
import ke.kotlinke.android254.core.network.organiser.models.AnnouncementDto
import ke.kotlinke.android254.core.network.organiser.models.ManagedEventDto
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

interface ChangeManagedEventStatus {
    suspend fun publish(id: String): NetworkResult<ManagedEventDto>

    suspend fun announce(id: String): NetworkResult<AnnouncementDto>

    suspend fun cancel(id: String): NetworkResult<ManagedEventDto>

    suspend fun remove(id: String): NetworkResult<Unit>
}

internal class ChangeManagedEventStatusImpl(
    private val client: BackendClient,
) : ChangeManagedEventStatus {
    override suspend fun publish(id: String): NetworkResult<ManagedEventDto> =
        safeRequest(
            block = { client.httpClient.post("organiser/events/$id/publish") },
            decode = { response -> response.body<ManagedEventDto>() },
        )

    override suspend fun announce(id: String): NetworkResult<AnnouncementDto> =
        safeRequest(
            block = { client.httpClient.post("organiser/events/$id/announce") },
            decode = { response -> response.body<AnnouncementDto>() },
        )

    override suspend fun cancel(id: String): NetworkResult<ManagedEventDto> =
        safeRequest(
            block = { client.httpClient.post("organiser/events/$id/cancel") },
            decode = { response -> response.body<ManagedEventDto>() },
        )

    override suspend fun remove(id: String): NetworkResult<Unit> = safeRequest(block = { client.httpClient.delete("organiser/events/$id") })
}
