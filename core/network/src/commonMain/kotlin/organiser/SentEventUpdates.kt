package ke.kotlinke.android254.core.network.organiser

import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import ke.kotlinke.android254.core.network.client.BackendClient
import ke.kotlinke.android254.core.network.common.idempotencyKey
import ke.kotlinke.android254.core.network.events.models.NewEventUpdateDto
import ke.kotlinke.android254.core.network.events.models.SentUpdateDto
import ke.kotlinke.android254.core.network.events.models.SentUpdatesDto
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

interface SentEventUpdates {
    suspend fun all(eventId: String): NetworkResult<SentUpdatesDto>

    suspend fun send(
        eventId: String,
        body: NewEventUpdateDto,
        idempotencyKey: String,
    ): NetworkResult<SentUpdateDto>
}

internal class SentEventUpdatesImpl(
    private val client: BackendClient,
) : SentEventUpdates {
    override suspend fun all(eventId: String): NetworkResult<SentUpdatesDto> =
        safeRequest(
            block = { client.httpClient.get("organiser/events/$eventId/updates") },
            decode = { response -> response.body<SentUpdatesDto>() },
        )

    override suspend fun send(
        eventId: String,
        body: NewEventUpdateDto,
        idempotencyKey: String,
    ): NetworkResult<SentUpdateDto> =
        safeRequest(
            block = {
                client.httpClient.post("organiser/events/$eventId/updates") {
                    idempotencyKey(idempotencyKey)
                    setBody(body)
                }
            },
            decode = { response -> response.body<SentUpdateDto>() },
        )
}
