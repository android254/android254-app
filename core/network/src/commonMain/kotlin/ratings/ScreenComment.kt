package ke.kotlinke.android254.core.network.ratings

import io.ktor.client.call.body
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import ke.kotlinke.android254.core.network.client.BackendClient
import ke.kotlinke.android254.core.network.ratings.models.CommentScreeningDto
import ke.kotlinke.android254.core.network.ratings.models.FeedbackDto
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

interface ScreenComment {
    suspend operator fun invoke(
        sessionId: String,
        commentId: String,
        body: CommentScreeningDto,
    ): NetworkResult<FeedbackDto>
}

internal class ScreenCommentImpl(
    private val client: BackendClient,
) : ScreenComment {
    override suspend fun invoke(
        sessionId: String,
        commentId: String,
        body: CommentScreeningDto,
    ): NetworkResult<FeedbackDto> =
        safeRequest(
            block = { client.httpClient.put("sessions/$sessionId/feedback/comments/$commentId") { setBody(body) } },
            decode = { response -> response.body<FeedbackDto>() },
        )
}
