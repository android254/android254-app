package ke.kotlinke.android254.core.network.organiser

import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import ke.kotlinke.android254.core.network.client.BackendClient
import ke.kotlinke.android254.core.network.common.ItemsDto
import ke.kotlinke.android254.core.network.common.idempotencyKey
import ke.kotlinke.android254.core.network.events.SessionDto
import ke.kotlinke.android254.core.network.organiser.models.SessionFormDto
import ke.kotlinke.android254.core.network.organiser.models.SessionPlaceDto
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

interface ChangeAgenda {
    suspend fun all(eventId: String): NetworkResult<List<SessionDto>>

    suspend fun add(
        eventId: String,
        body: SessionFormDto,
        idempotencyKey: String,
    ): NetworkResult<List<SessionDto>>

    suspend fun update(
        eventId: String,
        sessionId: String,
        body: SessionFormDto,
    ): NetworkResult<List<SessionDto>>

    suspend fun remove(
        eventId: String,
        sessionId: String,
    ): NetworkResult<List<SessionDto>>

    suspend fun place(
        eventId: String,
        sessionId: String,
        body: SessionPlaceDto,
    ): NetworkResult<List<SessionDto>>
}

internal class ChangeAgendaImpl(
    private val client: BackendClient,
) : ChangeAgenda {
    override suspend fun all(eventId: String): NetworkResult<List<SessionDto>> = agendaOf { client.httpClient.get(path(eventId)) }

    override suspend fun add(
        eventId: String,
        body: SessionFormDto,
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
        sessionId: String,
        body: SessionFormDto,
    ): NetworkResult<List<SessionDto>> = agendaOf { client.httpClient.put("${path(eventId)}/$sessionId") { setBody(body) } }

    override suspend fun remove(
        eventId: String,
        sessionId: String,
    ): NetworkResult<List<SessionDto>> = agendaOf { client.httpClient.delete("${path(eventId)}/$sessionId") }

    override suspend fun place(
        eventId: String,
        sessionId: String,
        body: SessionPlaceDto,
    ): NetworkResult<List<SessionDto>> = agendaOf { client.httpClient.post("${path(eventId)}/$sessionId/place") { setBody(body) } }

    private fun path(eventId: String): String = "organiser/events/$eventId/sessions"

    private suspend fun agendaOf(request: suspend () -> HttpResponse): NetworkResult<List<SessionDto>> = safeRequest(block = { request() }, decode = { response -> response.body<ItemsDto<SessionDto>>().items })
}
