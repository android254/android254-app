package ke.kotlinke.android254.core.network.organiser

import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import ke.kotlinke.android254.core.network.client.BackendClient
import ke.kotlinke.android254.core.network.common.ItemsDto
import ke.kotlinke.android254.core.network.events.SessionDto
import ke.kotlinke.android254.core.network.organiser.models.AgendaTimesDto
import ke.kotlinke.android254.core.network.organiser.models.OnNowDto
import ke.kotlinke.android254.core.network.organiser.models.TimeAlertAnswerDto
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

interface PickOnNow {
    suspend fun start(
        eventId: String,
        sessionId: String,
        moveTimes: Boolean,
    ): NetworkResult<List<SessionDto>>

    suspend fun preview(
        eventId: String,
        sessionId: String,
        moveTimes: Boolean,
    ): NetworkResult<AgendaTimesDto>

    suspend fun followPlannedTimes(eventId: String): NetworkResult<List<SessionDto>>

    suspend fun answerAlert(
        eventId: String,
        alertId: String,
        addMinutes: Int?,
    ): NetworkResult<List<SessionDto>>
}

internal class PickOnNowImpl(
    private val client: BackendClient,
) : PickOnNow {
    override suspend fun start(
        eventId: String,
        sessionId: String,
        moveTimes: Boolean,
    ): NetworkResult<List<SessionDto>> = agendaOf { client.httpClient.put(path(eventId)) { setBody(OnNowDto(sessionId, moveTimes)) } }

    override suspend fun preview(
        eventId: String,
        sessionId: String,
        moveTimes: Boolean,
    ): NetworkResult<AgendaTimesDto> =
        safeRequest(
            block = { client.httpClient.put(path(eventId)) { setBody(OnNowDto(sessionId, moveTimes, preview = true)) } },
            decode = { response -> response.body<AgendaTimesDto>() },
        )

    override suspend fun followPlannedTimes(eventId: String): NetworkResult<List<SessionDto>> = agendaOf { client.httpClient.delete(path(eventId)) }

    override suspend fun answerAlert(
        eventId: String,
        alertId: String,
        addMinutes: Int?,
    ): NetworkResult<List<SessionDto>> = agendaOf { client.httpClient.post("${path(eventId)}/alert") { setBody(TimeAlertAnswerDto(alertId, addMinutes)) } }

    private fun path(eventId: String): String = "organiser/events/$eventId/on-now"

    private suspend fun agendaOf(request: suspend () -> HttpResponse): NetworkResult<List<SessionDto>> = safeRequest(block = { request() }, decode = { response -> response.body<ItemsDto<SessionDto>>().items })
}
