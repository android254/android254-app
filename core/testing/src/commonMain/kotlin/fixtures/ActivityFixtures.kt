package ke.kotlinke.android254.core.testing.fixtures

import ke.kotlinke.android254.core.domain.activity.models.BadgeDomain
import ke.kotlinke.android254.core.domain.activity.models.BadgeIconDomain
import ke.kotlinke.android254.core.domain.activity.models.MemberActivityDomain
import ke.kotlinke.android254.core.domain.ids.BadgeId
import kotlin.time.Instant

object ActivityFixtures {
    val firstMeetupBadge =
        BadgeDomain(
            id = BadgeId("first_meetup"),
            name = "First meetup",
            description = "Attended your first meetup",
            icon = BadgeIconDomain.Event,
            earnedAt = Instant.parse("2026-02-14T09:00:00Z"),
        )

    val composeChampionBadge =
        BadgeDomain(
            id = BadgeId("compose_champion"),
            name = "Compose Champion",
            description = "10+ Compose sessions",
            icon = BadgeIconDomain.Bolt,
            earnedAt = Instant.parse("2026-06-20T09:00:00Z"),
        )

    val streakBadge =
        BadgeDomain(
            id = BadgeId("meetup_streak"),
            name = "5-meetup streak",
            description = "Five meetups in a row",
            icon = BadgeIconDomain.TrendingUp,
            earnedAt = Instant.parse("2026-09-12T09:00:00Z"),
        )

    val firstTalkBadge =
        BadgeDomain(
            id = BadgeId("first_talk"),
            name = "First talk",
            description = "Give your first talk",
            icon = BadgeIconDomain.Mic,
            earnedAt = null,
        )

    val mentorBadge =
        BadgeDomain(
            id = BadgeId("mentor"),
            name = "Mentor",
            description = "Mentor a first-time speaker",
            icon = BadgeIconDomain.School,
            earnedAt = null,
        )

    val connectorBadge =
        BadgeDomain(
            id = BadgeId("connector"),
            name = "Connector",
            description = "Make 10 connections",
            icon = BadgeIconDomain.Groups,
            earnedAt = null,
        )

    val badges = listOf(firstMeetupBadge, composeChampionBadge, streakBadge, firstTalkBadge, mentorBadge, connectorBadge)

    val activity =
        MemberActivityDomain(
            season = 2027,
            meetupsAttended = 8,
            sessionsAttended = 21,
            topicsExplored = 12,
            topicCounts =
                mapOf(
                    PeopleFixtures.compose.id to 12,
                    PeopleFixtures.kotlinMultiplatform.id to 8,
                    PeopleFixtures.testing.id to 3,
                ),
            mentorCount = 1,
            mentorshipRequestCount = 1,
            badges = badges,
        )

    val newMemberActivity =
        MemberActivityDomain(
            season = 2027,
            meetupsAttended = 0,
            sessionsAttended = 0,
            topicsExplored = 0,
            topicCounts = emptyMap(),
            mentorCount = 0,
            mentorshipRequestCount = 0,
            badges = badges.map { it.copy(earnedAt = null) },
        )
}
