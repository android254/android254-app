package ke.kotlinke.android254.core.network.ratings.models

import kotlinx.serialization.Serializable
import kotlin.time.Instant

@Serializable
data class MeetupToRateDto(
    val meetup: MeetupRatingsDto?,
)

@Serializable
data class MeetupRatingsDto(
    val eventId: String,
    val eventTitle: String,
    val eventStartsAt: Instant,
    val canRate: Boolean,
    val closesAt: Instant,
    val rating: MeetupRatingDto?,
    val sessions: List<SessionToRateDto>,
)

@Serializable
data class MeetupRatingDto(
    val stars: Int?,
    val comment: String?,
    val firstMeetup: Boolean?,
)

@Serializable
data class SessionToRateDto(
    val sessionId: String,
    val title: String,
    val startsAt: Instant,
    val speakerNames: List<String>,
    val rating: SessionRatingDto?,
)

@Serializable
data class SessionRatingDto(
    val stars: Int,
    val comment: String?,
)
