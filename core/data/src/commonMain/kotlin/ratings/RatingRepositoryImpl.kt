package ke.kotlinke.android254.core.data.ratings

import ke.kotlinke.android254.core.data.error.toDomainResult
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.ratings.RatingRepository
import ke.kotlinke.android254.core.domain.ratings.models.CommentStatusDomain
import ke.kotlinke.android254.core.domain.ratings.models.FeedbackDomain
import ke.kotlinke.android254.core.domain.ratings.models.MeetupRatingsDomain
import ke.kotlinke.android254.core.domain.ratings.models.RatingFormDomain
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.local.preferences.AppPreferences
import ke.kotlinke.android254.core.network.ratings.GetFeedback
import ke.kotlinke.android254.core.network.ratings.GetMeetupRatings
import ke.kotlinke.android254.core.network.ratings.SaveMeetupRatings
import ke.kotlinke.android254.core.network.ratings.ScreenComment
import ke.kotlinke.android254.core.network.ratings.models.CommentScreeningDto
import kotlinx.coroutines.flow.first
import okio.IOException

internal class RatingRepositoryImpl(
    private val getMeetupRatings: GetMeetupRatings,
    private val saveMeetupRatings: SaveMeetupRatings,
    private val getFeedback: GetFeedback,
    private val sendScreening: ScreenComment,
    private val appPreferences: AppPreferences,
) : RatingRepository {
    override suspend fun meetupToRate(): DomainResult<MeetupRatingsDomain?> = getMeetupRatings.waiting().toDomainResult { it.meetup?.toDomain() }

    override suspend fun myRatings(eventId: EventId): DomainResult<MeetupRatingsDomain> = getMeetupRatings.mine(eventId.value).toDomainResult { it.toDomain() }

    override suspend fun save(
        eventId: EventId,
        form: RatingFormDomain,
    ): DomainResult<MeetupRatingsDomain> = saveMeetupRatings(eventId.value, form.toDto()).toDomainResult { it.toDomain() }

    override suspend fun skippedMeetup(): DomainResult<EventId?> = storageResult { appPreferences.skippedRatingEventId.first()?.let(::EventId) }

    override suspend fun skip(eventId: EventId): DomainResult<Boolean> =
        storageResult {
            appPreferences.setSkippedRatingEventId(eventId.value)
            true
        }

    override suspend fun meetupFeedback(eventId: EventId): DomainResult<FeedbackDomain> = getFeedback.forEvent(eventId.value).toDomainResult { it.toDomain() }

    override suspend fun talkFeedback(sessionId: SessionId): DomainResult<FeedbackDomain> = getFeedback.forSession(sessionId.value).toDomainResult { it.toDomain() }

    override suspend fun screenComment(
        sessionId: SessionId,
        commentId: String,
        status: CommentStatusDomain,
    ): DomainResult<FeedbackDomain> = sendScreening(sessionId.value, commentId, CommentScreeningDto(status.toDto())).toDomainResult { it.toDomain() }

    private suspend fun <T> storageResult(block: suspend () -> T): DomainResult<T> =
        try {
            DomainResult.Success(block())
        } catch (e: IOException) {
            DomainResult.Failure(DomainError.Unknown(e.message))
        }
}
