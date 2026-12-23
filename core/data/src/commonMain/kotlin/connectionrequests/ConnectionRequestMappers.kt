package ke.kotlinke.android254.core.data.connectionrequests

import ke.kotlinke.android254.core.data.people.toDomain
import ke.kotlinke.android254.core.domain.common.CappedList
import ke.kotlinke.android254.core.domain.connectionrequests.models.ConnectionRequestDomain
import ke.kotlinke.android254.core.domain.connectionrequests.models.ConnectionRequestsDomain
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.ProfileLink
import ke.kotlinke.android254.core.network.connectionrequests.models.ConnectionRequestDto
import ke.kotlinke.android254.core.network.connectionrequests.models.ConnectionRequestsDto
import ke.kotlinke.android254.core.network.people.MemberDto

internal fun ConnectionRequestsDto.toDomain(): ConnectionRequestsDomain = ConnectionRequestsDomain(received = received.map { it.toDomain() }, sentCount = sentCount)

internal fun ConnectionRequestDto.toDomain(): ConnectionRequestDomain =
    ConnectionRequestDomain(
        member = member.toRequestMember(),
        note = note,
        sentAt = sentAt,
        sharedTopics = sharedTopics,
    )

private fun MemberDto.toRequestMember(): Member =
    Member(
        id = MemberId(id),
        displayName = displayName,
        githubHandle = githubHandle,
        avatarUrl = avatarUrl,
        headline = headline,
        bio = bio,
        homeChapter = null,
        followedChapters = CappedList(items = emptyList(), totalCount = followedChapterIds.size),
        topics = CappedList(items = emptyList(), totalCount = topicIds.size),
        links = links.map { ProfileLink(type = it.type.toDomain(), url = it.url) },
        tags = tags.map { it.toDomain() },
        acceptsMentees = acceptsMentees,
        openToWork = openToWork,
        joinedOn = joinedOn,
        isOrganiser = isOrganiser,
        location = location,
        showInNetwork = showInNetwork,
        openToCollaborate = openToCollaborate,
    )
