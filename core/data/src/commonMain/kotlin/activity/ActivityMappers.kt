package ke.kotlinke.android254.core.data.activity

import ke.kotlinke.android254.core.domain.activity.models.BadgeDomain
import ke.kotlinke.android254.core.domain.activity.models.BadgeIconDomain
import ke.kotlinke.android254.core.domain.activity.models.MemberActivityDomain
import ke.kotlinke.android254.core.domain.ids.BadgeId
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.network.activity.models.BadgeDto
import ke.kotlinke.android254.core.network.activity.models.MemberActivityDto

internal fun MemberActivityDto.toDomain(seenBadgeIds: Set<String>?): MemberActivityDomain =
    MemberActivityDomain(
        season = season,
        meetupsAttended = meetupsAttended,
        sessionsAttended = sessionsAttended,
        topicsExplored = topicsExplored,
        topicCounts = topicCounts.associate { TopicId(it.topicId) to it.count },
        mentorCount = mentorship.mentorCount,
        mentorshipRequestCount = mentorship.requestCount,
        badges = badges.map { it.toDomain(seenBadgeIds) },
    )

private fun BadgeDto.toDomain(seenBadgeIds: Set<String>?): BadgeDomain =
    BadgeDomain(
        id = BadgeId(id),
        name = name,
        description = description,
        icon = icon.toBadgeIconDomain(),
        earnedAt = earnedAt,
        isNew = earnedAt != null && seenBadgeIds != null && id !in seenBadgeIds,
    )

private fun String.toBadgeIconDomain(): BadgeIconDomain =
    when (this) {
        "EVENT" -> BadgeIconDomain.Event
        "BOLT" -> BadgeIconDomain.Bolt
        "TRENDING_UP" -> BadgeIconDomain.TrendingUp
        "MIC" -> BadgeIconDomain.Mic
        "SCHOOL" -> BadgeIconDomain.School
        "GROUPS" -> BadgeIconDomain.Groups
        "ROCKET" -> BadgeIconDomain.Rocket
        else -> BadgeIconDomain.Other
    }
