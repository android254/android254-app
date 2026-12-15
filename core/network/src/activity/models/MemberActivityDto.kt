package ke.kotlinke.android254.core.network.activity.models

import kotlinx.serialization.Serializable
import kotlin.time.Instant

@Serializable
data class MemberActivityDto(
    val season: Int,
    val meetupsAttended: Int,
    val sessionsAttended: Int,
    val topicsExplored: Int,
    val topicCounts: List<TopicCountDto> = emptyList(),
    val mentorship: MentorshipSummaryDto = MentorshipSummaryDto(),
    val badges: List<BadgeDto> = emptyList(),
)

@Serializable
data class TopicCountDto(
    val topicId: String,
    val count: Int,
)

@Serializable
data class MentorshipSummaryDto(
    val mentorCount: Int = 0,
    val requestCount: Int = 0,
)

@Serializable
data class BadgeDto(
    val id: String,
    val name: String,
    val description: String,
    val icon: String,
    val earnedAt: Instant? = null,
)
