package ke.kotlinke.android254.core.network.organiser

import io.ktor.client.call.body
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import ke.kotlinke.android254.core.network.client.BackendClient
import ke.kotlinke.android254.core.network.common.ItemsDto
import ke.kotlinke.android254.core.network.events.SessionDto
import ke.kotlinke.android254.core.network.organiser.models.AgendaTimesDto
import ke.kotlinke.android254.core.network.organiser.models.TimesFormDto
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

interface ChangeSessionTimes {
    suspend fun save(
        eventId: String,
        sessionId: String,
        body: TimesFormDto,
    ): NetworkResult<List<SessionDto>>

    suspend fun preview(
        eventId: String,
        sessionId: String,
        body: TimesFormDto,
    ): NetworkResult<AgendaTimesDto>
}

internal class ChangeSessionTimesImpl(
    private val client: BackendClient,
) : ChangeSessionTimes {
    override suspend fun save(
        eventId: String,
        sessionId: String,
        body: TimesFormDto,
    ): NetworkResult<List<SessionDto>> =
        safeRequest(
            block = { client.httpClient.put(path(eventId, sessionId)) { setBody(body.copy(preview = false)) } },
            decode = { response -> response.body<ItemsDto<SessionDto>>().items },
        )

    override suspend fun preview(
        eventId: String,
        sessionId: String,
        body: TimesFormDto,
    ): NetworkResult<AgendaTimesDto> =
        safeRequest(
            block = { client.httpClient.put(path(eventId, sessionId)) { setBody(body.copy(preview = true)) } },
            decode = { response -> response.body<AgendaTimesDto>() },
        )

    private fun path(
        eventId: String,
        sessionId: String,
    ): String = "organiser/events/$eventId/sessions/$sessionId/times"
}
