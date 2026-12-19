package ke.kotlinke.android254.core.data.people

import ke.kotlinke.android254.core.data.support.RobolectricTests
import ke.kotlinke.android254.core.data.support.inMemoryDatabase
import ke.kotlinke.android254.core.domain.common.CappedList
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.TagId
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.people.Chapter
import ke.kotlinke.android254.core.domain.people.ChapterKind
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.MemberTag
import ke.kotlinke.android254.core.domain.people.ProfileLink
import ke.kotlinke.android254.core.domain.people.ProfileLinkType
import ke.kotlinke.android254.core.domain.people.ProfileUpdate
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.domain.people.TopicCategoryDomain
import ke.kotlinke.android254.core.domain.people.TrendingTopic
import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.local.people.ChapterEntity
import ke.kotlinke.android254.core.network.people.ChapterDto
import ke.kotlinke.android254.core.network.people.MemberDto
import ke.kotlinke.android254.core.network.people.MemberSummaryDto
import ke.kotlinke.android254.core.network.people.ProfileLinkDto
import ke.kotlinke.android254.core.network.people.TagDto
import ke.kotlinke.android254.core.network.people.TopicDto
import ke.kotlinke.android254.core.network.people.TrendingTopicDto
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertNull
import ke.kotlinke.android254.core.network.people.ChapterKind as ChapterKindDto
import ke.kotlinke.android254.core.network.people.ProfileLinkType as ProfileLinkTypeDto

class PeopleMappersTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private val chapterTopicDao = database.chapterTopicDao()
    private val memberDao = database.memberDao()

    private val nairobiDto = ChapterDto(id = "chp_nairobi", name = "Nairobi", city = "Nairobi", kind = ChapterKindDto.CITY, memberCount = 120)
    private val onlineDto = ChapterDto(id = "chp_online", name = "Online", city = null, kind = ChapterKindDto.ONLINE, memberCount = 40)
    private val composeDto = TopicDto(id = "top_compose", name = "Jetpack Compose")
    private val kotlinDto = TopicDto(id = "top_kotlin", name = "Kotlin")

    private val nairobi = Chapter(ChapterId("chp_nairobi"), "Nairobi", "Nairobi", ChapterKind.City, 120)
    private val online = Chapter(ChapterId("chp_online"), "Online", null, ChapterKind.Online, 40)
    private val compose = Topic(TopicId("top_compose"), "Jetpack Compose")
    private val kotlin = Topic(TopicId("top_kotlin"), "Kotlin")

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun memberPayloadReadsBackWithEveryFieldAsTheDomainMember() =
        runTest {
            chapterTopicDao.replaceChapters(listOf(nairobiDto.toEntity(), onlineDto.toEntity()))
            chapterTopicDao.replaceTopics(listOf(composeDto.toEntity(), kotlinDto.toEntity()))
            val graph = memberDto(homeChapterId = "chp_nairobi", followed = listOf("chp_nairobi", "chp_online")).toEntities()
            memberDao.upsertMember(graph.member, graph.links, graph.tags, graph.chapterIds, graph.topicIds)

            val expected =
                Member(
                    id = MemberId("mem_01"),
                    displayName = "Ada Lovelace",
                    githubHandle = "ada",
                    avatarUrl = "https://img.example.com/ada.png",
                    headline = "Android lead",
                    bio = "Builds Android apps.",
                    homeChapter = nairobi,
                    followedChapters = CappedList(items = listOf(nairobi, online), totalCount = 2),
                    topics = CappedList(items = listOf(compose, kotlin), totalCount = 2),
                    links =
                        listOf(
                            ProfileLink(ProfileLinkType.GitHub, "https://github.com/ada"),
                            ProfileLink(ProfileLinkType.Website, "https://ada.example.com"),
                        ),
                    tags = listOf(MemberTag(TagId("tag_gde"), "GDE"), MemberTag(TagId("tag_mentor"), "Mentor")),
                    acceptsMentees = true,
                    openToWork = true,
                    joinedOn = LocalDate(2026, 3, 1),
                    isOrganiser = false,
                )
            assertEquals(expected, observeMember("mem_01"))
        }

    @Test
    fun unknownHomeChapterAndUncachedFollowedChapterAreLeftOutOfTheDomainMember() =
        runTest {
            chapterTopicDao.replaceChapters(listOf(nairobiDto.toEntity()))
            val graph = memberDto(homeChapterId = "chp_gone", followed = listOf("chp_nairobi", "chp_online")).toEntities()
            memberDao.upsertMember(graph.member, graph.links, graph.tags, graph.chapterIds, graph.topicIds)

            val member = observeMember("mem_01")!!

            assertNull(member.homeChapter)
            assertEquals(CappedList(items = listOf(nairobi), totalCount = 2), member.followedChapters)
        }

    @Test
    fun topicMissingFromRoomIsLeftOutOfItemsButCountedInTotal() =
        runTest {
            chapterTopicDao.replaceTopics(listOf(composeDto.toEntity()))
            val graph = memberDto(homeChapterId = null, followed = emptyList(), topicIds = listOf("top_compose", "top_kotlin")).toEntities()
            memberDao.upsertMember(graph.member, graph.links, graph.tags, graph.chapterIds, graph.topicIds)

            val member = observeMember("mem_01")!!

            assertEquals(CappedList(items = listOf(compose), totalCount = 2), member.topics)
        }

    @Test
    fun trendingTopicWithoutCachedTopicMapsToNull() =
        runTest {
            chapterTopicDao.replaceTopics(listOf(composeDto.toEntity()))
            chapterTopicDao.replaceTrending(
                "chp_nairobi",
                listOf(
                    TrendingTopicDto(topic = composeDto, count = 9).toEntity("chp_nairobi", 0),
                    TrendingTopicDto(topic = kotlinDto, count = 4).toEntity("chp_nairobi", 1),
                ),
            )

            val trending = chapterTopicDao.observeTrending("chp_nairobi").first().mapNotNull { it.toDomain() }

            assertEquals(listOf(TrendingTopic(topic = compose, count = 9)), trending)
        }

    @Test
    fun badEnumNameInChapterEntityThrows() {
        val entity = ChapterEntity(id = "chp_bad", name = "Bad", city = null, kind = "Sideways", memberCount = 0)

        assertFails { entity.toDomain() }
    }

    @Test
    fun eachContractCategoryMapsToItsDomainCategory() {
        val categories =
            listOf("STACK", "ARCHITECTURE", "EMERGING").map { value ->
                TopicDto(id = "top_$value", name = value, category = value).toEntity().toDomain().category
            }

        assertEquals(listOf(TopicCategoryDomain.Stack, TopicCategoryDomain.Architecture, TopicCategoryDomain.Emerging), categories)
    }

    @Test
    fun missingOrUnknownCategoryMapsToOther() {
        val missing = TopicDto(id = "top_none", name = "None").toEntity().toDomain()
        val unknown = TopicDto(id = "top_unknown", name = "Unknown", category = "WHATEVER").toEntity().toDomain()

        assertEquals(TopicCategoryDomain.Other, missing.category)
        assertEquals(TopicCategoryDomain.Other, unknown.category)
    }

    @Test
    fun cachedTopicKeepsItsCategory() =
        runTest {
            chapterTopicDao.replaceTopics(listOf(TopicDto(id = "top_compose", name = "Jetpack Compose", category = "STACK").toEntity()))

            val topics = chapterTopicDao.observeTopics().first().map { it.toDomain() }

            assertEquals(listOf(Topic(TopicId("top_compose"), "Jetpack Compose", TopicCategoryDomain.Stack)), topics)
        }

    @Test
    fun cachedTopicKeepsItsDescription() =
        runTest {
            val dto = TopicDto(id = "top_compose", name = "Jetpack Compose", description = "Declarative UI for Android")
            chapterTopicDao.replaceTopics(listOf(dto.toEntity()))

            val topics = chapterTopicDao.observeTopics().first().map { it.toDomain() }

            assertEquals("Declarative UI for Android", topics.single().description)
        }

    @Test
    fun profileUpdateMapsToTheRequestBody() {
        val update =
            ProfileUpdate(
                displayName = "Ada Lovelace",
                headline = null,
                bio = "Builds Android apps.",
                links = listOf(ProfileLink(ProfileLinkType.LinkedIn, "https://linkedin.example.com/ada")),
                openToWork = false,
            )

        assertEquals(
            ke.kotlinke.android254.core.network.people.ProfileUpdateDto(
                displayName = "Ada Lovelace",
                headline = null,
                bio = "Builds Android apps.",
                links = listOf(ProfileLinkDto(ProfileLinkTypeDto.LINKEDIN, "https://linkedin.example.com/ada")),
                openToWork = false,
            ),
            update.toDto(),
        )
    }

    private suspend fun observeMember(id: String): Member? = observeMemberDomain(memberDao.observeMember(id), chapterTopicDao).first()

    private fun memberDto(
        homeChapterId: String?,
        followed: List<String>,
        topicIds: List<String> = listOf("top_compose", "top_kotlin"),
        isOrganiser: Boolean = false,
    ): MemberDto =
        MemberDto(
            id = "mem_01",
            displayName = "Ada Lovelace",
            githubHandle = "ada",
            avatarUrl = "https://img.example.com/ada.png",
            headline = "Android lead",
            bio = "Builds Android apps.",
            homeChapterId = homeChapterId,
            followedChapterIds = followed,
            topicIds = topicIds,
            links =
                listOf(
                    ProfileLinkDto(ProfileLinkTypeDto.GITHUB, "https://github.com/ada"),
                    ProfileLinkDto(ProfileLinkTypeDto.WEBSITE, "https://ada.example.com"),
                ),
            tags = listOf(TagDto("tag_gde", "GDE"), TagDto("tag_mentor", "Mentor")),
            acceptsMentees = true,
            openToWork = true,
            joinedOn = LocalDate(2026, 3, 1),
            isOrganiser = isOrganiser,
        )

    @Test
    fun `organiser flag survives the cache`() =
        runTest {
            val graph = memberDto(homeChapterId = null, followed = emptyList(), isOrganiser = true).toEntities()
            memberDao.upsertMember(graph.member, graph.links, graph.tags, graph.chapterIds, graph.topicIds)

            assertEquals(true, observeMember("mem_01")?.isOrganiser)
        }

    @Test
    fun summaryPayloadTagsReadBackInOrderAsTheDomainSummary() =
        runTest {
            val dto =
                MemberSummaryDto(
                    id = "mem_1",
                    displayName = "Zawadi",
                    githubHandle = "zawadi",
                    avatarUrl = null,
                    tags = listOf(TagDto("mentor", "Mentor"), TagDto("gde", "GDE")),
                )

            memberDao.upsertSummaries(listOf(dto.toSummaryEntity()))

            assertEquals(dto.toDomain(), memberDao.summary("mem_1")?.toDomain())
            assertEquals(listOf(MemberTag(TagId("mentor"), "Mentor"), MemberTag(TagId("gde"), "GDE")), memberDao.summary("mem_1")?.toDomain()?.tags)
        }
}
