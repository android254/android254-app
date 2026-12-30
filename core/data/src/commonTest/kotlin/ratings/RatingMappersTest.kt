package ke.kotlinke.android254.core.data.ratings

import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.ratings.models.CommentStatusDomain
import ke.kotlinke.android254.core.domain.ratings.models.FeedbackCommentDomain
import ke.kotlinke.android254.core.domain.ratings.models.FeedbackDomain
import ke.kotlinke.android254.core.domain.ratings.models.MeetupRatingDomain
import ke.kotlinke.android254.core.domain.ratings.models.MeetupRatingsDomain
import ke.kotlinke.android254.core.domain.ratings.models.RatingFormDomain
import ke.kotlinke.android254.core.domain.ratings.models.TalkRatingDomain
import ke.kotlinke.android254.core.domain.ratings.models.TalkToRateDomain
import ke.kotlinke.android254.core.network.ratings.models.CommentStatusDto
import ke.kotlinke.android254.core.network.ratings.models.FeedbackCommentDto
import ke.kotlinke.android254.core.network.ratings.models.FeedbackDto
import ke.kotlinke.android254.core.network.ratings.models.MeetupRatingDto
import ke.kotlinke.android254.core.network.ratings.models.MeetupRatingsDto
import ke.kotlinke.android254.core.network.ratings.models.RatedSessionDto
import ke.kotlinke.android254.core.network.ratings.models.RatingFormDto
import ke.kotlinke.android254.core.network.ratings.models.SessionRatingDto
import ke.kotlinke.android254.core.network.ratings.models.SessionToRateDto
import ke.kotlinke.android254.core.network.ratings.models.StarCountDto
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class RatingMappersTest {
    private val startsAt = Instant.parse("2027-01-23T06:00:00Z")
    private val closesAt = Instant.parse("2027-01-29T21:00:00Z")

    @Test
    fun `my ratings keep the meetup and each talk with its rating`() {
        val dto =
            MeetupRatingsDto(
                eventId = "evt_1",
                eventTitle = "January meetup",
                eventStartsAt = startsAt,
                canRate = true,
                closesAt = closesAt,
                rating = MeetupRatingDto(stars = 4, comment = "Good", firstMeetup = false),
                sessions = listOf(SessionToRateDto("ses_1", "Previews", startsAt, listOf("Njeri"), SessionRatingDto(stars = 5, comment = null))),
            )

        assertEquals(
            MeetupRatingsDomain(
                eventId = EventId("evt_1"),
                eventTitle = "January meetup",
                eventStartsAt = startsAt,
                canRate = true,
                closesAt = closesAt,
                rating = MeetupRatingDomain(stars = 4, comment = "Good", firstMeetup = false),
                talks = listOf(TalkToRateDomain(SessionId("ses_1"), "Previews", startsAt, listOf("Njeri"), TalkRatingDomain(stars = 5))),
            ),
            dto.toDomain(),
        )
    }

    @Test
    fun `the form sends each rated talk`() {
        val form = RatingFormDomain(MeetupRatingDomain(stars = 3), mapOf(SessionId("ses_1") to TalkRatingDomain(stars = 2, comment = "Too fast")))

        assertEquals(RatingFormDto(stars = 3, comment = null, firstMeetup = null, sessions = listOf(RatedSessionDto("ses_1", 2, "Too fast"))), form.toDto())
    }

    @Test
    fun `feedback that isn't ready says only that`() {
        assertEquals(FeedbackDomain.NotEnoughRatings, feedback(ready = false, average = null, ratingCount = null).toDomain())
    }

    @Test
    fun `ready feedback keeps its counts and comment statuses`() {
        assertEquals(
            FeedbackDomain.Ready(
                average = 4.5,
                ratingCount = 6,
                attendedCount = 20,
                firstMeetupCount = null,
                countByStars = mapOf(5 to 3, 4 to 3),
                comments = listOf(FeedbackCommentDomain("c1", "Clear", CommentStatusDomain.Pending), FeedbackCommentDomain("c2", "Nice", null)),
            ),
            feedback(ready = true, average = 4.5, ratingCount = 6).toDomain(),
        )
    }

    private fun feedback(
        ready: Boolean,
        average: Double?,
        ratingCount: Int?,
    ) = FeedbackDto(
        ready = ready,
        average = average,
        ratingCount = ratingCount,
        attendedCount = 20,
        firstMeetupCount = null,
        distribution = listOf(StarCountDto(5, 3), StarCountDto(4, 3)),
        comments = listOf(FeedbackCommentDto("c1", "Clear", CommentStatusDto.PENDING), FeedbackCommentDto("c2", "Nice", null)),
    )
}
