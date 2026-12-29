package ke.kotlinke.android254.core.domain.ratings.models

import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.SessionId
import kotlin.time.Instant

data class MeetupRatingsDomain(
    val eventId: EventId,
    val eventTitle: String,
    val eventStartsAt: Instant,
    val canRate: Boolean,
    val closesAt: Instant,
    val rating: MeetupRatingDomain?,
    val talks: List<TalkToRateDomain>,
)

data class MeetupRatingDomain(
    val stars: Int? = null,
    val comment: String? = null,
    val firstMeetup: Boolean? = null,
)

data class TalkToRateDomain(
    val sessionId: SessionId,
    val title: String,
    val startsAt: Instant,
    val speakerNames: List<String>,
    val rating: TalkRatingDomain?,
)

data class TalkRatingDomain(
    val stars: Int,
    val comment: String? = null,
)
