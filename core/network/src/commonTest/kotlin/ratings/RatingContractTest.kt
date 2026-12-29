package ke.kotlinke.android254.core.network.ratings

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.request.HttpRequestData
import io.ktor.http.content.OutgoingContent
import ke.kotlinke.android254.core.network.NetworkConfig
import ke.kotlinke.android254.core.network.auth.InMemoryTokenStore
import ke.kotlinke.android254.core.network.auth.RefreshSessionImpl
import ke.kotlinke.android254.core.network.client.AuthClientImpl
import ke.kotlinke.android254.core.network.client.BackendClient
import ke.kotlinke.android254.core.network.client.BackendClientImpl
import ke.kotlinke.android254.core.network.client.HttpClientBuilderImpl
import ke.kotlinke.android254.core.network.ratings.models.CommentScreeningDto
import ke.kotlinke.android254.core.network.ratings.models.CommentStatusDto
import ke.kotlinke.android254.core.network.ratings.models.FeedbackCommentDto
import ke.kotlinke.android254.core.network.ratings.models.FeedbackDto
import ke.kotlinke.android254.core.network.ratings.models.MeetupRatingsDto
import ke.kotlinke.android254.core.network.ratings.models.MeetupToRateDto
import ke.kotlinke.android254.core.network.ratings.models.RatedSessionDto
import ke.kotlinke.android254.core.network.ratings.models.RatingFormDto
import ke.kotlinke.android254.core.network.ratings.models.SessionToRateDto
import ke.kotlinke.android254.core.network.ratings.models.StarCountDto
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.support.respondJson
import ke.kotlinke.android254.core.network.support.testSupabaseConfig
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Instant

class RatingContractTest {
    private val sent = mutableListOf<HttpRequestData>()

    private val mineJson =
        """
        {
          "eventId": "evt_1", "eventTitle": "January meetup", "eventStartsAt": "2027-01-23T06:00:00Z",
          "canRate": true, "closesAt": "2027-01-29T21:00:00Z", "rating": null,
          "sessions": [
            { "sessionId": "ses_1", "title": "Previews", "startsAt": "2027-01-23T06:15:00Z", "speakerNames": ["Njeri Mwangi"], "rating": null }
          ]
        }
        """

    private val mine =
        MeetupRatingsDto(
            eventId = "evt_1",
            eventTitle = "January meetup",
            eventStartsAt = Instant.parse("2027-01-23T06:00:00Z"),
            canRate = true,
            closesAt = Instant.parse("2027-01-29T21:00:00Z"),
            rating = null,
            sessions = listOf(SessionToRateDto("ses_1", "Previews", Instant.parse("2027-01-23T06:15:00Z"), listOf("Njeri Mwangi"), rating = null)),
        )

    private val feedbackJson =
        """
        {
          "ready": true, "average": 4.6, "ratingCount": 5, "attendedCount": 9, "firstMeetupCount": null,
          "distribution": [{ "stars": 5, "count": 3 }, { "stars": 4, "count": 2 }],
          "comments": [{ "id": "com_1", "text": "Clear", "status": "PENDING" }]
        }
        """

    private val feedback =
        FeedbackDto(
            ready = true,
            average = 4.6,
            ratingCount = 5,
            attendedCount = 9,
            firstMeetupCount = null,
            distribution = listOf(StarCountDto(5, 3), StarCountDto(4, 2)),
            comments = listOf(FeedbackCommentDto("com_1", "Clear", CommentStatusDto.PENDING)),
        )

    @Test
    fun `GET meetup to rate gives the meetup waiting or none`() =
        runTest {
            assertEquals(NetworkResult.Success(MeetupToRateDto(mine)), GetMeetupRatingsImpl(replying("""{"meetup":$mineJson}""")).waiting())
            assertEquals(NetworkResult.Success(MeetupToRateDto(null)), GetMeetupRatingsImpl(replying("""{"meetup":null}""")).waiting())
            assertEquals(List(2) { "GET /v1/me/meetup-to-rate" }, sent.map { it.line() })
        }

    @Test
    fun `GET rating gives the viewer's ratings`() =
        runTest {
            assertEquals(NetworkResult.Success(mine), GetMeetupRatingsImpl(replying(mineJson)).mine("evt_1"))
            assertEquals("GET /v1/events/evt_1/rating", sent.single().line())
        }

    @Test
    fun `PUT rating sends the whole form`() =
        runTest {
            val form = RatingFormDto(stars = 5, comment = "Great", firstMeetup = true, sessions = listOf(RatedSessionDto("ses_1", 4, "Clear")))

            assertEquals(NetworkResult.Success(mine), SaveMeetupRatingsImpl(replying(mineJson))("evt_1", form))
            assertEquals("PUT /v1/events/evt_1/rating", sent.single().line())
            assertEquals(
                Json.parseToJsonElement("""{"stars":5,"comment":"Great","firstMeetup":true,"sessions":[{"sessionId":"ses_1","stars":4,"comment":"Clear"}]}"""),
                Json.parseToJsonElement(sent.single().text()),
            )
        }

    @Test
    fun `GET feedback reads a meetup and a talk`() =
        runTest {
            val getFeedback = GetFeedbackImpl(replying(feedbackJson))

            assertEquals(NetworkResult.Success(feedback), getFeedback.forEvent("evt_1"))
            assertEquals(NetworkResult.Success(feedback), getFeedback.forSession("ses_1"))
            assertEquals(listOf("GET /v1/events/evt_1/feedback", "GET /v1/sessions/ses_1/feedback"), sent.map { it.line() })
        }

    @Test
    fun `PUT comment sends its new status`() =
        runTest {
            val reply = ScreenCommentImpl(replying(feedbackJson))("ses_1", "com_1", CommentScreeningDto(CommentStatusDto.APPROVED))

            assertEquals(NetworkResult.Success(feedback), reply)
            assertEquals("PUT /v1/sessions/ses_1/feedback/comments/com_1", sent.single().line())
            assertEquals("""{"status":"APPROVED"}""", sent.single().text())
        }

    private fun HttpRequestData.line(): String = "${method.value} ${url.encodedPath}"

    private fun HttpRequestData.text(): String = assertIs<OutgoingContent.ByteArrayContent>(body).bytes().decodeToString()

    private fun replying(body: String): BackendClient {
        val builder =
            HttpClientBuilderImpl(
                MockEngine { request ->
                    sent += request
                    respondJson(body)
                },
            )
        return BackendClientImpl(
            config = NetworkConfig("https://api.test"),
            tokenStore = InMemoryTokenStore(),
            refreshSession = RefreshSessionImpl(AuthClientImpl(testSupabaseConfig, builder)),
            builder = builder,
        )
    }
}
