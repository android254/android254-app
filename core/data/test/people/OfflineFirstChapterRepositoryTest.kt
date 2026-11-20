package ke.kotlinke.android254.core.data.people

import ke.kotlinke.android254.core.data.support.DirectTransactionRunner
import ke.kotlinke.android254.core.data.support.FakeChaptersApi
import ke.kotlinke.android254.core.data.support.FakeMembersApi
import ke.kotlinke.android254.core.data.support.RobolectricTests
import ke.kotlinke.android254.core.data.support.inMemoryDatabase
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.people.Chapter
import ke.kotlinke.android254.core.domain.people.ChapterKind
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.local.people.ChapterEntity
import ke.kotlinke.android254.core.network.common.ItemsDto
import ke.kotlinke.android254.core.network.people.ChapterDto
import ke.kotlinke.android254.core.network.people.MemberDto
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import ke.kotlinke.android254.core.network.people.ChapterKind as ChapterKindDto

class OfflineFirstChapterRepositoryTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private val chapterTopicDao = database.chapterTopicDao()
    private val memberDao = database.memberDao()
    private val chaptersApi = FakeChaptersApi()
    private val membersApi = FakeMembersApi()
    private val repository =
        OfflineFirstChapterRepository(
            chaptersApi = chaptersApi,
            membersApi = membersApi,
            chapterTopicDao = chapterTopicDao,
            memberDao = memberDao,
            transactionRunner = DirectTransactionRunner,
        )

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun observeChaptersEmitsTheCachedListThenTheFreshOneInNameOrder() =
        runTest {
            chapterTopicDao.replaceChapters(listOf(chapterEntity(id = "chp_nairobi", name = "Nairobi")))
            chaptersApi.getChaptersReplies.enqueue(
                NetworkResult.Success(
                    ItemsDto(
                        listOf(
                            chapterDto(id = "chp_eldoret", name = "Eldoret"),
                            chapterDto(id = "chp_nairobi", name = "Nairobi"),
                        ),
                    ),
                ),
            )

            val emitted = repository.observeChapters().take(2).toList()

            assertEquals(listOf(listOf("Nairobi"), listOf("Eldoret", "Nairobi")), emitted.map { chapters -> chapters.map { it.name } })
        }

    @Test
    fun failedRefreshKeepsTheCachedListAndTheFlowDoesNotFail() =
        runTest {
            chapterTopicDao.replaceChapters(listOf(chapterEntity(id = "chp_nairobi", name = "Nairobi")))
            chaptersApi.getChaptersReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))
            chaptersApi.getChaptersReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            val refresh = repository.refresh()
            val cached = repository.observeChapters().first()

            assertEquals(DomainResult.Failure(DomainError.Network), refresh)
            assertEquals(listOf("Nairobi"), cached.map { it.name })
        }

    @Test
    fun observeHomeChapterWithNoHomeChapterEmitsNotFound() =
        runTest {
            seedViewer(memberDto(homeChapterId = null))
            membersApi.getMeReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            val first = repository.observeHomeChapter().first()

            assertEquals(DomainResult.Failure(DomainError.NotFound), first)
        }

    @Test
    fun observeHomeChapterWithAnUncachedHomeChapterFetchesChaptersAndEmitsTheChapter() =
        runTest {
            seedViewer(memberDto(homeChapterId = "chp_nairobi"))
            chaptersApi.getChaptersReplies.enqueue(NetworkResult.Success(ItemsDto(listOf(chapterDto(id = "chp_nairobi", name = "Nairobi")))))
            membersApi.getMeReplies.enqueue(NetworkResult.Success(memberDto(homeChapterId = "chp_nairobi")))

            val first = repository.observeHomeChapter().first()

            assertEquals(DomainResult.Success(domainChapter(id = "chp_nairobi", name = "Nairobi")), first)
        }

    @Test
    fun guestObserveHomeChapterEmitsUnauthorized() =
        runTest {
            membersApi.getMeReplies.enqueue(NetworkResult.Failure(NetworkError.Unauthorized))

            val first = repository.observeHomeChapter().first()

            assertEquals(DomainResult.Failure(DomainError.Unauthorized), first)
        }

    @Test
    fun setHomeChapterSuccessMakesObserveHomeChapterEmitTheNewChapter() =
        runTest {
            chapterTopicDao.replaceChapters(listOf(chapterEntity(id = "chp_nairobi", name = "Nairobi")))
            seedViewer(memberDto(homeChapterId = null))
            membersApi.getMeReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))
            chaptersApi.setHomeChapterReplies.enqueue(NetworkResult.Success(memberDto(homeChapterId = "chp_nairobi")))

            val saved = repository.setHomeChapter(ChapterId("chp_nairobi"))
            val home = repository.observeHomeChapter().first()

            assertEquals(DomainResult.Success(Unit), saved)
            assertEquals(DomainResult.Success(domainChapter(id = "chp_nairobi", name = "Nairobi")), home)
        }

    @Test
    fun followChapterNotFoundReturnsNotFound() =
        runTest {
            chaptersApi.followChapterReplies.enqueue(NetworkResult.Failure(NetworkError.NotFound))

            val result = repository.followChapter(ChapterId("chp_missing"))

            assertEquals(DomainResult.Failure(DomainError.NotFound), result)
        }

    private suspend fun seedViewer(dto: MemberDto) {
        val graph = dto.toEntities()
        memberDao.upsertMember(graph.member, graph.links, graph.tags, graph.chapterIds, graph.topicIds)
        memberDao.setViewer(dto.id)
    }

    private fun chapterEntity(
        id: String,
        name: String,
    ): ChapterEntity = ChapterEntity(id = id, name = name, city = name, kind = "City", memberCount = 10)

    private fun chapterDto(
        id: String,
        name: String,
    ): ChapterDto = ChapterDto(id = id, name = name, city = name, kind = ChapterKindDto.CITY, memberCount = 10)

    private fun domainChapter(
        id: String,
        name: String,
    ): Chapter = Chapter(id = ChapterId(id), name = name, city = name, kind = ChapterKind.City, memberCount = 10)

    private fun memberDto(homeChapterId: String?): MemberDto =
        MemberDto(
            id = "mem_01",
            displayName = "Ada Lovelace",
            githubHandle = "ada",
            avatarUrl = null,
            headline = null,
            bio = null,
            homeChapterId = homeChapterId,
            followedChapterIds = emptyList(),
            topicIds = emptyList(),
            links = emptyList(),
            openToWork = false,
            joinedOn = LocalDate(2026, 3, 1),
        )
}
