package ke.kotlinke.android254.core.local.people

import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.local.events.MemberSummaryEntity
import ke.kotlinke.android254.core.local.support.RobolectricTests
import ke.kotlinke.android254.core.local.support.inMemoryDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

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
            joinedOn = "2024-03-01",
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
            dao.upsertMember(zawadi, links, chapterIds = listOf("chapter-nbo"), topicIds = listOf("topic-kotlin"))

            dao.upsertMember(
                zawadi,
                listOf(MemberLinkEntity(zawadi.id, position = 0, type = "GITHUB", url = "https://github.com/zawadi")),
                chapterIds = emptyList(),
                topicIds = emptyList(),
            )

            val member = dao.observeMember(zawadi.id).first()

            assertEquals(listOf("https://github.com/zawadi"), member?.links?.map { it.url })
            assertEquals(emptyList(), member?.chapterIds)
            assertEquals(emptyList(), member?.topicIds)
        }

    @Test
    fun observeMemberEmitsNullForUnknownMember() =
        runTest {
            assertNull(dao.observeMember("mem-unknown").first())
        }

    @Test
    fun setViewerThenObserveViewerEmitsThatMember() =
        runTest {
            dao.upsertMember(zawadi, links, chapterIds = emptyList(), topicIds = emptyList())

            dao.setViewer(zawadi.id)

            assertEquals(zawadi, dao.observeViewer().first()?.member)
        }

    @Test
    fun clearViewerMakesObserveViewerEmitNull() =
        runTest {
            dao.upsertMember(zawadi, links, chapterIds = emptyList(), topicIds = emptyList())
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
}
