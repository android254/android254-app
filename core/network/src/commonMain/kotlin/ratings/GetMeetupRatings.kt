package ke.kotlinke.android254.core.network.ratings

import io.ktor.client.call.body
import io.ktor.client.request.get
import ke.kotlinke.android254.core.network.client.BackendClient
import ke.kotlinke.android254.core.network.ratings.models.MeetupRatingsDto
import ke.kotlinke.android254.core.network.ratings.models.MeetupToRateDto
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

interface GetMeetupRatings {
    suspend fun waiting(): NetworkResult<MeetupToRateDto>

    suspend fun mine(eventId: String): NetworkResult<MeetupRatingsDto>
}

internal class GetMeetupRatingsImpl(
    private val client: BackendClient,
) : GetMeetupRatings {
    override suspend fun waiting(): NetworkResult<MeetupToRateDto> =
        safeRequest(
            block = { client.httpClient.get("me/meetup-to-rate") },
            decode = { response -> response.body<MeetupToRateDto>() },
        )

    override suspend fun mine(eventId: String): NetworkResult<MeetupRatingsDto> =
        safeRequest(
            block = { client.httpClient.get("events/$eventId/rating") },
            decode = { response -> response.body<MeetupRatingsDto>() },
        )
}
