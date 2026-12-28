package ke.kotlinke.android254.core.data.people

import ke.kotlinke.android254.core.domain.common.CappedList
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.ids.TagId
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.people.Chapter
import ke.kotlinke.android254.core.domain.people.ChapterKind
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.MemberSummary
import ke.kotlinke.android254.core.domain.people.MemberTag
import ke.kotlinke.android254.core.domain.people.MemberTalk
import ke.kotlinke.android254.core.domain.people.ProfileLink
import ke.kotlinke.android254.core.domain.people.ProfileLinkType
import ke.kotlinke.android254.core.domain.people.ProfileUpdate
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.domain.people.TopicCategoryDomain
import ke.kotlinke.android254.core.domain.people.TrendingTopic
import ke.kotlinke.android254.core.local.events.MemberSummaryEntity
import ke.kotlinke.android254.core.local.events.MemberSummaryTag
import ke.kotlinke.android254.core.local.people.ChapterEntity
import ke.kotlinke.android254.core.local.people.ChapterTopicDao
import ke.kotlinke.android254.core.local.people.MemberEntity
import ke.kotlinke.android254.core.local.people.MemberLinkEntity
import ke.kotlinke.android254.core.local.people.MemberTagEntity
import ke.kotlinke.android254.core.local.people.MemberTalkEntity
import ke.kotlinke.android254.core.local.people.MemberWithRelations
import ke.kotlinke.android254.core.local.people.TopicEntity
import ke.kotlinke.android254.core.local.people.TrendingTopicEntity
import ke.kotlinke.android254.core.local.people.TrendingTopicWithTopic
import ke.kotlinke.android254.core.network.people.ChapterDto
import ke.kotlinke.android254.core.network.people.MemberDto
import ke.kotlinke.android254.core.network.people.MemberSummaryDto
import ke.kotlinke.android254.core.network.people.MemberTalkDto
import ke.kotlinke.android254.core.network.people.ProfileLinkDto
import ke.kotlinke.android254.core.network.people.ProfileUpdateDto
import ke.kotlinke.android254.core.network.people.TagDto
import ke.kotlinke.android254.core.network.people.TopicDto
import ke.kotlinke.android254.core.network.people.TrendingTopicDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import ke.kotlinke.android254.core.network.people.ChapterKind as ChapterKindDto
import ke.kotlinke.android254.core.network.people.ProfileLinkType as ProfileLinkTypeDto

// DTO → entity. Entities store the domain enum names (`City`, `GitHub`), which the read mappers parse back.

/** Maps a chapter payload to its cached row. */
internal fun ChapterDto.toEntity(): ChapterEntity =
    ChapterEntity(
        id = id,
        name = name,
        city = city,
        kind = kind.toDomain().name,
        memberCount = memberCount,
    )

/** Maps a topic payload to its cached row. */
internal fun TopicDto.toEntity(): TopicEntity = TopicEntity(id = id, name = name, category = category, description = description, isCustom = isCustom)

/** Maps a trending entry to its row in [chapterId]'s trending list at [position]. */
internal fun TrendingTopicDto.toEntity(
    chapterId: String,
    position: Int,
): TrendingTopicEntity =
    TrendingTopicEntity(
        chapterId = chapterId,
        topicId = topic.id,
        count = count,
        position = position,
    )

/**
 * Maps a member payload to the rows `MemberDao.upsertMember` takes. Links and tags take their list index as their position.
 * The chapter and topic IDs keep their list order. The chapters and topics themselves are cached separately.
 */
internal fun MemberDto.toEntities(): MemberGraph =
    MemberGraph(
        member =
            MemberEntity(
                id = id,
                displayName = displayName,
                githubHandle = githubHandle,
                avatarUrl = avatarUrl,
                headline = headline,
                bio = bio,
                homeChapterId = homeChapterId,
                openToWork = openToWork,
                acceptsMentees = acceptsMentees,
                joinedOn = joinedOn.toString(),
                isOrganiser = isOrganiser,
                location = location,
                showInNetwork = showInNetwork,
                openToCollaborate = openToCollaborate,
            ),
        links =
            links.mapIndexed { index, link ->
                MemberLinkEntity(
                    memberId = id,
                    position = index,
                    type = link.type.toDomain().name,
                    url = link.url,
                )
            },
        tags =
            tags.mapIndexed { index, tag ->
                MemberTagEntity(memberId = id, position = index, tagId = tag.id, label = tag.label)
            },
        chapterIds = followedChapterIds,
        topicIds = topicIds,
    )

/** Maps a member payload to the short preview cached for lists and invites. */
internal fun MemberDto.toSummaryEntity(): MemberSummaryEntity =
    MemberSummaryEntity(
        id = id,
        displayName = displayName,
        githubHandle = githubHandle,
        avatarUrl = avatarUrl,
        tags = tags.map { MemberSummaryTag(tagId = it.id, label = it.label) },
    )

/** Maps a member reference payload to the preview cached with events, keeping its tags in order. */
internal fun MemberSummaryDto.toSummaryEntity(): MemberSummaryEntity =
    MemberSummaryEntity(
        id = id,
        displayName = displayName,
        githubHandle = githubHandle,
        avatarUrl = avatarUrl,
        tags = tags.map { MemberSummaryTag(tagId = it.id, label = it.label) },
    )

/** Maps a talk payload to [memberId]'s cached talk row. */
internal fun MemberTalkDto.toEntity(memberId: String): MemberTalkEntity =
    MemberTalkEntity(
        memberId = memberId,
        sessionId = sessionId,
        eventId = eventId,
        title = title,
        eventTitle = eventTitle,
        startsAt = startsAt,
        minutes = minutes,
    )

// Entity → domain.

/** Maps a cached chapter to the domain [Chapter]. Throws when [ChapterEntity.kind] is not a [ChapterKind] name. */
internal fun ChapterEntity.toDomain(): Chapter =
    Chapter(
        id = ChapterId(id),
        name = name,
        city = city,
        kind = ChapterKind.valueOf(kind),
        memberCount = memberCount,
    )

/** Maps a cached topic to the domain [Topic]. */
internal fun TopicEntity.toDomain(): Topic =
    Topic(
        id = TopicId(id),
        name = name,
        category = category.toTopicCategoryDomain(),
        description = description,
        isCustom = isCustom,
    )

/** Maps the contract's category value to [TopicCategoryDomain]. A null or unknown value is [TopicCategoryDomain.Other]. */
internal fun String?.toTopicCategoryDomain(): TopicCategoryDomain =
    when (this) {
        "STACK" -> TopicCategoryDomain.Stack
        "ARCHITECTURE" -> TopicCategoryDomain.Architecture
        "EMERGING" -> TopicCategoryDomain.Emerging
        else -> TopicCategoryDomain.Other
    }

/**
 * Maps a trending row to the domain [TrendingTopic]. Returns null when the topic isn't cached yet, because the domain
 * type needs its topic.
 */
internal fun TrendingTopicWithTopic.toDomain(): TrendingTopic? = topic?.let { TrendingTopic(topic = it.toDomain(), count = trending.count) }

/**
 * Maps a member and their relations to the domain [Member]. [chapters] and [topics] are the cached rows for the IDs the
 * member references.
 *
 * `homeChapter` is null when the member has no home chapter or its chapter isn't in [chapters]. The followed chapters
 * and topics leave out IDs that aren't in their map, but their `totalCount` is the stored ID count.
 */
internal fun MemberWithRelations.toDomain(
    chapters: Map<String, ChapterEntity>,
    topics: Map<String, TopicEntity>,
): Member =
    Member(
        id = MemberId(member.id),
        displayName = member.displayName,
        githubHandle = member.githubHandle,
        avatarUrl = member.avatarUrl,
        headline = member.headline,
        bio = member.bio,
        homeChapter = member.homeChapterId?.let { chapters[it]?.toDomain() },
        followedChapters =
            CappedList(
                items = chapterIds.mapNotNull { chapters[it]?.toDomain() },
                totalCount = chapterIds.size,
            ),
        topics =
            CappedList(
                items = topicIds.mapNotNull { topics[it]?.toDomain() },
                totalCount = topicIds.size,
            ),
        links = links.map { ProfileLink(type = ProfileLinkType.valueOf(it.type), url = it.url) },
        tags = tags.map { MemberTag(id = TagId(it.tagId), label = it.label) },
        openToWork = member.openToWork,
        acceptsMentees = member.acceptsMentees,
        joinedOn = LocalDate.parse(member.joinedOn),
        isOrganiser = member.isOrganiser,
        location = member.location,
        showInNetwork = member.showInNetwork,
        openToCollaborate = member.openToCollaborate,
    )

/** Maps a cached member preview to the domain [MemberSummary], keeping its tags in order. */
internal fun MemberSummaryEntity.toDomain(): MemberSummary =
    MemberSummary(
        id = MemberId(id),
        displayName = displayName,
        githubHandle = githubHandle,
        avatarUrl = avatarUrl,
        tags = tags.map { MemberTag(id = TagId(it.tagId), label = it.label) },
    )

/** Maps a cached talk to the domain [MemberTalk]. */
internal fun MemberTalkEntity.toDomain(): MemberTalk =
    MemberTalk(
        sessionId = SessionId(sessionId),
        eventId = EventId(eventId),
        title = title,
        eventTitle = eventTitle,
        startsAt = startsAt,
        minutes = minutes,
    )

// DTO → domain.

/** Maps a tag payload to the domain [MemberTag]. */
internal fun TagDto.toDomain(): MemberTag = MemberTag(id = TagId(id), label = label)

/** Maps a member reference payload to the domain [MemberSummary], keeping its tags. */
internal fun MemberSummaryDto.toDomain(): MemberSummary =
    MemberSummary(
        id = MemberId(id),
        displayName = displayName,
        githubHandle = githubHandle,
        avatarUrl = avatarUrl,
        tags = tags.map { it.toDomain() },
    )

// Domain → DTO.

/** Maps the editable profile fields to the `PUT /v1/me` body. */
internal fun ProfileUpdate.toDto(): ProfileUpdateDto =
    ProfileUpdateDto(
        displayName = displayName,
        headline = headline,
        bio = bio,
        links = links.map { ProfileLinkDto(type = it.type.toDto(), url = it.url) },
        openToWork = openToWork,
        location = location,
        showInNetwork = showInNetwork,
        openToCollaborate = openToCollaborate,
        acceptsMentees = acceptsMentees,
    )

/**
 * Reads a member and joins their home chapter, followed chapters and topics from Room. The member flow drives the
 * emissions: the chapters and topics are loaded by ID each time the member emits.
 */
internal fun observeMemberDomain(
    memberFlow: Flow<MemberWithRelations?>,
    chapterTopicDao: ChapterTopicDao,
): Flow<Member?> =
    memberFlow.map { row ->
        row?.let { relations ->
            val chapterIds = relations.chapterIds + listOfNotNull(relations.member.homeChapterId)
            val chapters = chapterTopicDao.chaptersByIds(chapterIds).associateBy { it.id }
            val topics = chapterTopicDao.topicsByIds(relations.topicIds).associateBy { it.id }
            relations.toDomain(chapters = chapters, topics = topics)
        }
    }

private fun ChapterKindDto.toDomain(): ChapterKind =
    when (this) {
        ChapterKindDto.CITY -> ChapterKind.City
        ChapterKindDto.ONLINE -> ChapterKind.Online
    }

internal fun ProfileLinkTypeDto.toDomain(): ProfileLinkType =
    when (this) {
        ProfileLinkTypeDto.GITHUB -> ProfileLinkType.GitHub
        ProfileLinkTypeDto.LINKEDIN -> ProfileLinkType.LinkedIn
        ProfileLinkTypeDto.X -> ProfileLinkType.X
        ProfileLinkTypeDto.WEBSITE -> ProfileLinkType.Website
        ProfileLinkTypeDto.OTHER -> ProfileLinkType.Other
    }

private fun ProfileLinkType.toDto(): ProfileLinkTypeDto =
    when (this) {
        ProfileLinkType.GitHub -> ProfileLinkTypeDto.GITHUB
        ProfileLinkType.LinkedIn -> ProfileLinkTypeDto.LINKEDIN
        ProfileLinkType.X -> ProfileLinkTypeDto.X
        ProfileLinkType.Website -> ProfileLinkTypeDto.WEBSITE
        ProfileLinkType.Other -> ProfileLinkTypeDto.OTHER
    }
