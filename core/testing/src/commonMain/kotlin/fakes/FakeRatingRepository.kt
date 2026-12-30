package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.ratings.RatingRepository
import ke.kotlinke.android254.core.domain.ratings.models.CommentStatusDomain
import ke.kotlinke.android254.core.domain.ratings.models.FeedbackDomain
import ke.kotlinke.android254.core.domain.ratings.models.MeetupRatingDomain
import ke.kotlinke.android254.core.domain.ratings.models.MeetupRatingsDomain
import ke.kotlinke.android254.core.domain.ratings.models.RatingFormDomain
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.conditions.EventDayScenario
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.call
import ke.kotlinke.android254.core.testing.fixtures.RatingFixtures

class FakeRatingRepository(
    ratings: MeetupRatingsDomain = RatingFixtures.unrated,
    private val meetupFeedback: FeedbackDomain = RatingFixtures.meetupFeedback,
    talkFeedback: FeedbackDomain = RatingFixtures.talkFeedback,
    private val conditions: FakeConditions = FakeConditions(),
) : RatingRepository {
    private var skippedId: EventId? = null
    private var talk = talkFeedback

    var ratings: MeetupRatingsDomain = ratings
        private set

    override suspend fun meetupToRate(): DomainResult<MeetupRatingsDomain?> =
        conditions.call {
            DomainResult.Success(ratings.takeIf { conditions.state.value.eventDay == EventDayScenario.CheckInClosed && it.canRate && !it.isRated() })
        }

    override suspend fun myRatings(eventId: EventId): DomainResult<MeetupRatingsDomain> =
        conditions.call {
            when (eventId) {
                ratings.eventId -> DomainResult.Success(ratings)
                else -> DomainResult.Failure(DomainError.NotFound)
            }
        }

    override suspend fun save(
        eventId: EventId,
        form: RatingFormDomain,
    ): DomainResult<MeetupRatingsDomain> =
        conditions.call {
            ratings =
                ratings.copy(
                    rating = form.meetup.takeIf { it != MeetupRatingDomain() },
                    talks = ratings.talks.map { it.copy(rating = form.talks[it.sessionId]) },
                )
            DomainResult.Success(ratings)
        }

    override suspend fun skippedMeetup(): DomainResult<EventId?> = DomainResult.Success(skippedId)

    override suspend fun skip(eventId: EventId): DomainResult<Boolean> {
        skippedId = eventId
        return DomainResult.Success(true)
    }

    override suspend fun meetupFeedback(eventId: EventId): DomainResult<FeedbackDomain> = conditions.call { DomainResult.Success(meetupFeedback) }

    override suspend fun talkFeedback(sessionId: SessionId): DomainResult<FeedbackDomain> = conditions.call { DomainResult.Success(talk) }

    override suspend fun screenComment(
        sessionId: SessionId,
        commentId: String,
        status: CommentStatusDomain,
    ): DomainResult<FeedbackDomain> =
        conditions.call {
            val ready = talk as? FeedbackDomain.Ready
            when {
                ready == null || ready.comments.none { it.id == commentId } -> {
                    DomainResult.Failure(DomainError.NotFound)
                }

                else -> {
                    talk =
                        ready.copy(
                            comments =
                                ready.comments.map { comment ->
                                    when (comment.id) {
                                        commentId -> comment.copy(status = status)
                                        else -> comment
                                    }
                                },
                        )
                    DomainResult.Success(talk)
                }
            }
        }

    private fun MeetupRatingsDomain.isRated(): Boolean = rating != null || talks.any { it.rating != null }
}
