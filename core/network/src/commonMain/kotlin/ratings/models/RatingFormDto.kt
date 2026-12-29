package ke.kotlinke.android254.core.network.ratings.models

import kotlinx.serialization.Serializable

@Serializable
data class RatingFormDto(
    val stars: Int?,
    val comment: String?,
    val firstMeetup: Boolean?,
    val sessions: List<RatedSessionDto>,
)

@Serializable
data class RatedSessionDto(
    val sessionId: String,
    val stars: Int,
    val comment: String?,
)
