package ke.kotlinke.android254.core.network.events

import io.ktor.client.call.body
import io.ktor.client.request.get
import ke.kotlinke.android254.core.network.client.BackendClient
import ke.kotlinke.android254.core.network.events.models.SessionSavesDto
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

fun interface GetSessionSaveCount {
    suspend operator fun invoke(id: String): NetworkResult<SessionSavesDto>
}

internal class GetSessionSaveCountImpl(
    private val client: BackendClient,
) : GetSessionSaveCount {
    override suspend fun invoke(id: String): NetworkResult<SessionSavesDto> =
        safeRequest(
            block = { client.httpClient.get("sessions/$id/saves") },
            decode = { response -> response.body<SessionSavesDto>() },
        )
}
