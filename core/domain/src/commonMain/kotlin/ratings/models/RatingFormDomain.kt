package ke.kotlinke.android254.core.domain.ratings.models

import ke.kotlinke.android254.core.domain.ids.SessionId

const val MAX_RATING_COMMENT_LENGTH = 600

data class RatingFormDomain(
    val meetup: MeetupRatingDomain = MeetupRatingDomain(),
    val talks: Map<SessionId, TalkRatingDomain> = emptyMap(),
)
