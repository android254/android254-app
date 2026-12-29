package ke.kotlinke.android254.core.domain.ratings

import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.ratings.models.CommentStatusDomain
import ke.kotlinke.android254.core.domain.ratings.models.FeedbackDomain
import ke.kotlinke.android254.core.domain.ratings.models.MeetupRatingsDomain
import ke.kotlinke.android254.core.domain.ratings.models.RatingFormDomain
import ke.kotlinke.android254.core.domain.result.DomainResult

interface RatingRepository {
    suspend fun meetupToRate(): DomainResult<MeetupRatingsDomain?>

    suspend fun myRatings(eventId: EventId): DomainResult<MeetupRatingsDomain>

    suspend fun save(
        eventId: EventId,
        form: RatingFormDomain,
    ): DomainResult<MeetupRatingsDomain>

    suspend fun skippedMeetup(): DomainResult<EventId?>

    suspend fun skip(eventId: EventId): DomainResult<Boolean>

    suspend fun meetupFeedback(eventId: EventId): DomainResult<FeedbackDomain>

    suspend fun talkFeedback(sessionId: SessionId): DomainResult<FeedbackDomain>

    suspend fun screenComment(
        sessionId: SessionId,
        commentId: String,
        status: CommentStatusDomain,
    ): DomainResult<FeedbackDomain>
}
