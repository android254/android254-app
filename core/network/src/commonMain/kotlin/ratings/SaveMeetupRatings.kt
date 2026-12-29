package ke.kotlinke.android254.core.network.ratings

import io.ktor.client.call.body
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import ke.kotlinke.android254.core.network.client.BackendClient
import ke.kotlinke.android254.core.network.ratings.models.MeetupRatingsDto
import ke.kotlinke.android254.core.network.ratings.models.RatingFormDto
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

interface SaveMeetupRatings {
    suspend operator fun invoke(
        eventId: String,
        body: RatingFormDto,
    ): NetworkResult<MeetupRatingsDto>
}

internal class SaveMeetupRatingsImpl(
    private val client: BackendClient,
) : SaveMeetupRatings {
    override suspend fun invoke(
        eventId: String,
        body: RatingFormDto,
    ): NetworkResult<MeetupRatingsDto> =
        safeRequest(
            block = { client.httpClient.put("events/$eventId/rating") { setBody(body) } },
            decode = { response -> response.body<MeetupRatingsDto>() },
        )
}
