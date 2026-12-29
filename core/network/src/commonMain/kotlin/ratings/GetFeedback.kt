package ke.kotlinke.android254.core.network.ratings

import io.ktor.client.call.body
import io.ktor.client.request.get
import ke.kotlinke.android254.core.network.client.BackendClient
import ke.kotlinke.android254.core.network.ratings.models.FeedbackDto
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

interface GetFeedback {
    suspend fun forEvent(eventId: String): NetworkResult<FeedbackDto>

    suspend fun forSession(sessionId: String): NetworkResult<FeedbackDto>
}

internal class GetFeedbackImpl(
    private val client: BackendClient,
) : GetFeedback {
    override suspend fun forEvent(eventId: String): NetworkResult<FeedbackDto> = read("events/$eventId/feedback")

    override suspend fun forSession(sessionId: String): NetworkResult<FeedbackDto> = read("sessions/$sessionId/feedback")

    private suspend fun read(path: String): NetworkResult<FeedbackDto> =
        safeRequest(
            block = { client.httpClient.get(path) },
            decode = { response -> response.body<FeedbackDto>() },
        )
}
