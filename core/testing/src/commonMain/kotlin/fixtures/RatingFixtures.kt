package ke.kotlinke.android254.core.testing.fixtures

import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.events.SessionFormat
import ke.kotlinke.android254.core.domain.ratings.models.CommentStatusDomain
import ke.kotlinke.android254.core.domain.ratings.models.FeedbackCommentDomain
import ke.kotlinke.android254.core.domain.ratings.models.FeedbackDomain
import ke.kotlinke.android254.core.domain.ratings.models.MeetupRatingsDomain
import ke.kotlinke.android254.core.domain.ratings.models.TalkToRateDomain
import kotlin.time.Instant

object RatingFixtures {
    val unrated =
        MeetupRatingsDomain(
            eventId = EventFixtures.meetup.id,
            eventTitle = EventFixtures.meetup.title,
            eventStartsAt = EventFixtures.meetup.startsAt,
            canRate = true,
            closesAt = Instant.parse("2027-01-29T21:00:00Z"),
            rating = null,
            talks = EventFixtures.meetupSessions.filter { it.format != SessionFormat.Break }.map { it.toRate() },
        )

    val meetupFeedback =
        FeedbackDomain.Ready(
            average = 4.6,
            ratingCount = 58,
            attendedCount = 131,
            firstMeetupCount = 12,
            countByStars = mapOf(5 to 40, 4 to 13, 3 to 4, 2 to 1, 1 to 0),
            comments =
                listOf(
                    FeedbackCommentDomain(id = "comment-meetup-1", text = "More time for questions, please.", status = null),
                    FeedbackCommentDomain(id = "comment-meetup-2", text = "A mic for the back row would help.", status = null),
                ),
        )

    val talkFeedback =
        meetupFeedback.copy(
            firstMeetupCount = null,
            comments =
                listOf(
                    FeedbackCommentDomain(id = "comment-talk-1", text = "The foldable demo made it click.", status = CommentStatusDomain.Approved),
                    FeedbackCommentDomain(id = "comment-talk-2", text = "I left with a list of previews to delete.", status = CommentStatusDomain.Pending),
                    FeedbackCommentDomain(id = "comment-talk-3", text = "Something unkind.", status = CommentStatusDomain.Hidden),
                ),
        )

    private fun Session.toRate(): TalkToRateDomain = TalkToRateDomain(sessionId = id, title = title, startsAt = startsAt, speakerNames = speakers.map { it.name }, rating = null)
}
