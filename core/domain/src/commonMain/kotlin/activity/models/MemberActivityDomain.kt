package ke.kotlinke.android254.core.domain.activity.models

import ke.kotlinke.android254.core.domain.ids.BadgeId
import ke.kotlinke.android254.core.domain.ids.TopicId
import kotlin.time.Instant

data class MemberActivityDomain(
    val season: Int,
    val meetupsAttended: Int,
    val sessionsAttended: Int,
    val topicsExplored: Int,
    val topicCounts: Map<TopicId, Int>,
    val mentorCount: Int,
    val mentorshipRequestCount: Int,
    val badges: List<BadgeDomain>,
)

data class BadgeDomain(
    val id: BadgeId,
    val name: String,
    val description: String,
    val icon: BadgeIconDomain,
    val earnedAt: Instant?,
    val isNew: Boolean = false,
)

enum class BadgeIconDomain {
    Event,
    Bolt,
    TrendingUp,
    Mic,
    School,
    Groups,
    Rocket,
    Other,
}
