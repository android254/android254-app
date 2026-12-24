package ke.kotlinke.android254.feature.profile.impl.profile.viewmodel

import ke.kotlinke.android254.core.domain.activity.models.BadgeDomain
import ke.kotlinke.android254.core.domain.activity.models.BadgeIconDomain
import ke.kotlinke.android254.core.domain.activity.models.MemberActivityDomain
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.ProfileLinkType
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.domain.time.toEatDate
import kotlinx.datetime.LocalDate

private const val GITHUB_URL = "https://github.com/"

internal fun Member.toHeader(newMember: Boolean): ProfileHeader =
    ProfileHeader(
        name = displayName,
        avatarUrl = avatarUrl,
        role = headline?.ifBlank { null },
        location = location?.ifBlank { null } ?: homeChapter?.city,
        organiser = isOrganiser,
        newMember = newMember && !isOrganiser,
        openToCollaborate = openToCollaborate,
        links = linkChips(),
    )

private fun Member.linkChips(): List<ProfileLinkChip> {
    val github = links.firstOrNull { it.type == ProfileLinkType.GitHub }?.url ?: (GITHUB_URL + githubHandle)
    val others =
        listOf(ProfileLinkType.LinkedIn, ProfileLinkType.X).mapNotNull { type ->
            links.firstOrNull { it.type == type }?.let { ProfileLinkChip(type, it.url) }
        }
    return listOf(ProfileLinkChip(ProfileLinkType.GitHub, github)) + others
}

internal fun List<Topic>.ranked(counts: Map<TopicId, Int>): List<ProfileTopic> =
    map { topic -> ProfileTopic(id = topic.id.value, name = topic.name, count = counts[topic.id]?.takeIf { it > 0 }) }
        .sortedByDescending { it.count ?: 0 }

internal fun MemberActivityDomain.toJourney(): ProfileJourney =
    ProfileJourney(
        season = season,
        meetups = meetupsAttended,
        sessions = sessionsAttended,
        topicsExplored = topicsExplored,
    )

internal fun BadgeDomain.toProfileBadge(
    status: ProfileBadgeStatus,
    today: LocalDate,
): ProfileBadge =
    ProfileBadge(
        id = id,
        name = name,
        description = description,
        icon = icon.toProfileIcon(),
        status = status,
        earnedToday = earnedAt?.toEatDate() == today,
    )

private fun BadgeIconDomain.toProfileIcon(): ProfileBadgeIcon =
    when (this) {
        BadgeIconDomain.Event -> ProfileBadgeIcon.Event
        BadgeIconDomain.Bolt -> ProfileBadgeIcon.Bolt
        BadgeIconDomain.TrendingUp -> ProfileBadgeIcon.TrendingUp
        BadgeIconDomain.Mic -> ProfileBadgeIcon.Mic
        BadgeIconDomain.School -> ProfileBadgeIcon.School
        BadgeIconDomain.Groups -> ProfileBadgeIcon.Groups
        BadgeIconDomain.Rocket, BadgeIconDomain.Other -> ProfileBadgeIcon.Rocket
    }
