package ke.kotlinke.android254.core.network.organiser

import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import ke.kotlinke.android254.core.network.client.BackendClient
import ke.kotlinke.android254.core.network.common.ItemsDto
import ke.kotlinke.android254.core.network.common.idempotencyKey
import ke.kotlinke.android254.core.network.events.SessionDto
import ke.kotlinke.android254.core.network.organiser.models.BreakFormDto
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

interface ChangeBreaks {
    suspend fun add(
        eventId: String,
        body: BreakFormDto,
        idempotencyKey: String,
    ): NetworkResult<List<SessionDto>>

    suspend fun update(
        eventId: String,
        breakId: String,
        body: BreakFormDto,
    ): NetworkResult<List<SessionDto>>

    suspend fun remove(
        eventId: String,
        breakId: String,
    ): NetworkResult<List<SessionDto>>
}

internal class ChangeBreaksImpl(
    private val client: BackendClient,
) : ChangeBreaks {
    override suspend fun add(
        eventId: String,
        body: BreakFormDto,
        idempotencyKey: String,
    ): NetworkResult<List<SessionDto>> =
        agendaOf {
            client.httpClient.post(path(eventId)) {
                idempotencyKey(idempotencyKey)
                setBody(body)
            }
        }

    override suspend fun update(
        eventId: String,
        breakId: String,
        body: BreakFormDto,
    ): NetworkResult<List<SessionDto>> = agendaOf { client.httpClient.put("${path(eventId)}/$breakId") { setBody(body) } }

    override suspend fun remove(
        eventId: String,
        breakId: String,
    ): NetworkResult<List<SessionDto>> = agendaOf { client.httpClient.delete("${path(eventId)}/$breakId") }

    private fun path(eventId: String): String = "organiser/events/$eventId/breaks"

    private suspend fun agendaOf(request: suspend () -> HttpResponse): NetworkResult<List<SessionDto>> = safeRequest(block = { request() }, decode = { response -> response.body<ItemsDto<SessionDto>>().items })
}
