package ke.kotlinke.android254.core.network.organiser

import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import ke.kotlinke.android254.core.network.client.BackendClient
import ke.kotlinke.android254.core.network.common.idempotencyKey
import ke.kotlinke.android254.core.network.organiser.models.EventFormDto
import ke.kotlinke.android254.core.network.organiser.models.ManagedEventDto
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

interface SaveManagedEvent {
    suspend fun create(
        body: EventFormDto,
        idempotencyKey: String,
    ): NetworkResult<ManagedEventDto>

    suspend fun update(
        id: String,
        body: EventFormDto,
    ): NetworkResult<ManagedEventDto>
}

internal class SaveManagedEventImpl(
    private val client: BackendClient,
) : SaveManagedEvent {
    override suspend fun create(
        body: EventFormDto,
        idempotencyKey: String,
    ): NetworkResult<ManagedEventDto> =
        safeRequest(
            block = {
                client.httpClient.post("organiser/events") {
                    idempotencyKey(idempotencyKey)
                    setBody(body)
                }
            },
            decode = { response -> response.body<ManagedEventDto>() },
        )

    override suspend fun update(
        id: String,
        body: EventFormDto,
    ): NetworkResult<ManagedEventDto> =
        safeRequest(
            block = { client.httpClient.put("organiser/events/$id") { setBody(body) } },
            decode = { response -> response.body<ManagedEventDto>() },
        )
}
