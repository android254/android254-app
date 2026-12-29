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
import ke.kotlinke.android254.core.network.ratings.models.FeedbackDto
import ke.kotlinke.android254.core.network.ratings.models.MeetupRatingsDto
import ke.kotlinke.android254.core.network.ratings.models.RatedSessionDto
import ke.kotlinke.android254.core.network.ratings.models.RatingFormDto
import ke.kotlinke.android254.core.network.ratings.models.SessionToRateDto

internal fun MeetupRatingsDto.toDomain(): MeetupRatingsDomain =
    MeetupRatingsDomain(
        eventId = EventId(eventId),
        eventTitle = eventTitle,
        eventStartsAt = eventStartsAt,
        canRate = canRate,
        closesAt = closesAt,
        rating = rating?.let { MeetupRatingDomain(stars = it.stars, comment = it.comment, firstMeetup = it.firstMeetup) },
        talks = sessions.map { it.toDomain() },
    )

private fun SessionToRateDto.toDomain(): TalkToRateDomain =
    TalkToRateDomain(
        sessionId = SessionId(sessionId),
        title = title,
        startsAt = startsAt,
        speakerNames = speakerNames,
        rating = rating?.let { TalkRatingDomain(stars = it.stars, comment = it.comment) },
    )

internal fun RatingFormDomain.toDto(): RatingFormDto =
    RatingFormDto(
        stars = meetup.stars,
        comment = meetup.comment,
        firstMeetup = meetup.firstMeetup,
        sessions = talks.map { (id, rating) -> RatedSessionDto(sessionId = id.value, stars = rating.stars, comment = rating.comment) },
    )

internal fun FeedbackDto.toDomain(): FeedbackDomain {
    val average = average
    val ratingCount = ratingCount
    return when {
        !ready || average == null || ratingCount == null -> {
            FeedbackDomain.NotEnoughRatings
        }

        else -> {
            FeedbackDomain.Ready(
                average = average,
                ratingCount = ratingCount,
                attendedCount = attendedCount ?: ratingCount,
                firstMeetupCount = firstMeetupCount,
                countByStars = distribution.associate { it.stars to it.count },
                comments = comments.map { FeedbackCommentDomain(id = it.id, text = it.text, status = it.status?.toDomain()) },
            )
        }
    }
}

private fun CommentStatusDto.toDomain(): CommentStatusDomain =
    when (this) {
        CommentStatusDto.PENDING -> CommentStatusDomain.Pending
        CommentStatusDto.APPROVED -> CommentStatusDomain.Approved
        CommentStatusDto.HIDDEN -> CommentStatusDomain.Hidden
    }

internal fun CommentStatusDomain.toDto(): CommentStatusDto =
    when (this) {
        CommentStatusDomain.Pending -> CommentStatusDto.PENDING
        CommentStatusDomain.Approved -> CommentStatusDto.APPROVED
        CommentStatusDomain.Hidden -> CommentStatusDto.HIDDEN
    }
