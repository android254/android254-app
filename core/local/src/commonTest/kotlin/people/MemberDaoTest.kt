package ke.kotlinke.android254.core.local.people

import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.local.events.MemberSummaryEntity
import ke.kotlinke.android254.core.local.events.MemberSummaryTag
import ke.kotlinke.android254.core.local.support.RobolectricTests
import ke.kotlinke.android254.core.local.support.inMemoryDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class MemberDaoTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private val dao = database.memberDao()

    private val zawadi =
        MemberEntity(
            id = "mem-zawadi",
            displayName = "Zawadi Otieno",
            githubHandle = "zawadi",
            avatarUrl = null,
            headline = "Android engineer",
            bio = null,
            homeChapterId = "chapter-nbo",
            openToWork = true,
            acceptsMentees = false,
            joinedOn = "2024-03-01",
            isOrganiser = false,
        )

    private val links =
        listOf(
            MemberLinkEntity(zawadi.id, position = 1, type = "WEBSITE", url = "https://zawadi.example.com"),
            MemberLinkEntity(zawadi.id, position = 0, type = "GITHUB", url = "https://github.com/zawadi"),
        )

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun upsertMemberThenObserveMemberReturnsLinksAndIdsInOrder() =
        runTest {
            dao.upsertMember(
                zawadi,
                links,
                emptyList(),
                chapterIds = listOf("chapter-mba", "chapter-nbo"),
                topicIds = listOf("topic-kotlin", "topic-compose"),
            )

            val member = dao.observeMember(zawadi.id).first()

            assertEquals(zawadi, member?.member)
            assertEquals(listOf("GITHUB", "WEBSITE"), member?.links?.map { it.type })
            assertEquals(listOf("https://github.com/zawadi", "https://zawadi.example.com"), member?.links?.map { it.url })
            assertEquals(listOf("chapter-mba", "chapter-nbo"), member?.chapterIds)
            assertEquals(listOf("topic-kotlin", "topic-compose"), member?.topicIds)
        }

    @Test
    fun secondUpsertWithFewerLinksRemovesTheExtraOnes() =
        runTest {
            dao.upsertMember(zawadi, links, emptyList(), chapterIds = listOf("chapter-nbo"), topicIds = listOf("topic-kotlin"))

            dao.upsertMember(
                zawadi,
                listOf(MemberLinkEntity(zawadi.id, position = 0, type = "GITHUB", url = "https://github.com/zawadi")),
                emptyList(),
                chapterIds = emptyList(),
                topicIds = emptyList(),
            )

            val member = dao.observeMember(zawadi.id).first()

            assertEquals(listOf("https://github.com/zawadi"), member?.links?.map { it.url })
            assertEquals(emptyList(), member?.chapterIds)
            assertEquals(emptyList(), member?.topicIds)
        }

    @Test
    fun tagsRoundTripInOrderAndAreReplacedOnUpsert() =
        runTest {
            val tags =
                listOf(
                    MemberTagEntity(zawadi.id, position = 2, tagId = "writer", label = "Writer"),
                    MemberTagEntity(zawadi.id, position = 0, tagId = "mentor", label = "Mentor"),
                    MemberTagEntity(zawadi.id, position = 1, tagId = "gde", label = "GDE"),
                )
            dao.upsertMember(zawadi.copy(acceptsMentees = true), links, tags, chapterIds = emptyList(), topicIds = emptyList())

            val member = dao.observeMember(zawadi.id).first()

            assertEquals(listOf("mentor", "gde", "writer"), member?.tags?.map { it.tagId })
            assertEquals(listOf("Mentor", "GDE", "Writer"), member?.tags?.map { it.label })
            assertEquals(true, member?.member?.acceptsMentees)

            dao.upsertMember(zawadi, links, tags.take(1), chapterIds = emptyList(), topicIds = emptyList())

            assertEquals(
                1,
                dao
                    .observeMember(zawadi.id)
                    .first()
                    ?.tags
                    ?.size,
            )
        }

    @Test
    fun talksAreReplacedPerMemberAndReadNewestFirst() =
        runTest {
            fun talk(
                memberId: String,
                sessionId: String,
                startsAt: String,
            ) = MemberTalkEntity(memberId, sessionId, "evt_01", "Talk $sessionId", "DevFest", Instant.parse(startsAt), 30)
            dao.replaceTalks(zawadi.id, listOf(talk(zawadi.id, "ses_old", "2026-01-01T09:00:00Z"), talk(zawadi.id, "ses_new", "2026-06-01T09:00:00Z")))
            dao.replaceTalks("mem-other", listOf(talk("mem-other", "ses_x", "2026-02-01T09:00:00Z")))

            assertEquals(listOf("ses_new", "ses_old"), dao.observeTalks(zawadi.id).first().map { it.sessionId })

            dao.replaceTalks(zawadi.id, listOf(talk(zawadi.id, "ses_only", "2026-03-01T09:00:00Z")))

            assertEquals(listOf("ses_only"), dao.observeTalks(zawadi.id).first().map { it.sessionId })
            assertEquals(listOf("ses_x"), dao.observeTalks("mem-other").first().map { it.sessionId })
        }

    @Test
    fun observeMemberEmitsNullForUnknownMember() =
        runTest {
            assertNull(dao.observeMember("mem-unknown").first())
        }

    @Test
    fun setViewerThenObserveViewerEmitsThatMember() =
        runTest {
            dao.upsertMember(zawadi, links, emptyList(), chapterIds = emptyList(), topicIds = emptyList())

            dao.setViewer(zawadi.id)

            assertEquals(zawadi, dao.observeViewer().first()?.member)
        }

    @Test
    fun deletingAMemberRemovesThemAndKeepsTheOthers() =
        runTest {
            val other = zawadi.copy(id = "member-other")
            dao.upsertMember(zawadi, links, emptyList(), chapterIds = listOf("chapter-nbo"), topicIds = listOf("topic-kotlin"))
            dao.upsertMember(other, emptyList(), emptyList(), chapterIds = listOf("chapter-nbo"), topicIds = emptyList())

            dao.deleteMember(zawadi.id)

            assertNull(dao.observeMember(zawadi.id).first())
            assertEquals(listOf("chapter-nbo"), dao.observeMember(other.id).first()?.chapterIds)
        }

    @Test
    fun clearViewerMakesObserveViewerEmitNull() =
        runTest {
            dao.upsertMember(zawadi, links, emptyList(), chapterIds = emptyList(), topicIds = emptyList())
            dao.setViewer(zawadi.id)

            dao.clearViewer()

            assertNull(dao.observeViewer().first())
        }

    @Test
    fun upsertSummariesThenSummaryReturnsIt() =
        runTest {
            val summary = MemberSummaryEntity(zawadi.id, zawadi.displayName, zawadi.githubHandle, null)

            dao.upsertSummaries(listOf(summary))

            assertEquals(summary, dao.summary(zawadi.id))
            assertNull(dao.summary("mem-unknown"))
        }

    @Test
    fun summaryTagsRoundTripInOrder() =
        runTest {
            val tags = listOf(MemberSummaryTag("mentor", "Mentor"), MemberSummaryTag("gde", "G, D\u0027E"), MemberSummaryTag("writer", "Writer"))
            val summary = MemberSummaryEntity(zawadi.id, zawadi.displayName, zawadi.githubHandle, null, tags)

            dao.upsertSummaries(listOf(summary))

            assertEquals(tags, dao.summary(zawadi.id)?.tags)
        }

    @Test
    fun summaryWriteLeavesFullMemberTagsAndProfileWriteLeavesSummaryTags() =
        runTest {
            val summaryTags = listOf(MemberSummaryTag("mentor", "Mentor"))
            val profileTags = listOf(MemberTagEntity(zawadi.id, position = 0, tagId = "gde", label = "GDE"))
            dao.upsertMember(zawadi, links, profileTags, chapterIds = emptyList(), topicIds = emptyList())

            dao.upsertSummaries(listOf(MemberSummaryEntity(zawadi.id, zawadi.displayName, zawadi.githubHandle, null, summaryTags)))
            assertEquals(profileTags, dao.observeMember(zawadi.id).first()?.tags)

            dao.upsertMember(zawadi, links, emptyList(), chapterIds = emptyList(), topicIds = emptyList())
            assertEquals(summaryTags, dao.summary(zawadi.id)?.tags)
        }
}
