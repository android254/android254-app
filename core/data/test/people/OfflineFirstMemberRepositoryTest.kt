package ke.kotlinke.android254.core.data.people

import androidx.paging.testing.asSnapshot
import ke.kotlinke.android254.core.data.support.DirectTransactionRunner
import ke.kotlinke.android254.core.data.support.FakeMembersApi
import ke.kotlinke.android254.core.data.support.RobolectricTests
import ke.kotlinke.android254.core.data.support.awaitUntil
import ke.kotlinke.android254.core.data.support.inMemoryDatabase
import ke.kotlinke.android254.core.data.support.quietPeriod
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.ProfileLink
import ke.kotlinke.android254.core.domain.people.ProfileLinkType
import ke.kotlinke.android254.core.domain.people.ProfileUpdate
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainException
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.people.MemberDto
import ke.kotlinke.android254.core.network.people.ProfileLinkDto
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import ke.kotlinke.android254.core.network.people.ProfileLinkType as ProfileLinkTypeDto

class OfflineFirstMemberRepositoryTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private val memberDao = database.memberDao()
    private val api = FakeMembersApi()
    private val repository =
        OfflineFirstMemberRepository(
            membersApi = api,
            memberDao = memberDao,
            chapterTopicDao = database.chapterTopicDao(),
            transactionRunner = DirectTransactionRunner,
        )

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun observeMeEmitsTheCachedViewerThenTheFreshProfile() =
        runTest {
            seedViewer(memberDto(headline = "Old headline"))
            api.getMeReplies.enqueue(NetworkResult.Success(memberDto(headline = "New headline")))

            val headlines = emissions(repository.observeMe(), expectedCount = 2).map { headlineOf(it) }

            assertEquals(listOf("Old headline", "New headline"), headlines)
        }

    @Test
    fun observeMeWithNoCacheAndUnauthorizedEmitsUnauthorized() =
        runTest {
            api.getMeReplies.enqueue(NetworkResult.Failure(NetworkError.Unauthorized))

            val first = repository.observeMe().first()

            assertEquals(DomainResult.Failure(DomainError.Unauthorized), first)
        }

    @Test
    fun observeMemberWithNoCacheAndNotFoundEmitsNotFound() =
        runTest {
            api.getMemberReplies.enqueue(NetworkResult.Failure(NetworkError.NotFound))

            val first = repository.observeMember(MemberId("mem_missing")).first()

            assertEquals(DomainResult.Failure(DomainError.NotFound), first)
        }

    @Test
    fun updateProfileSuccessMakesObserveMeEmitTheNewHeadline() =
        runTest {
            seedViewer(memberDto(headline = "Old headline"))
            api.getMeReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))
            api.updateMeReplies.enqueue(NetworkResult.Success(memberDto(headline = "New headline")))

            val saved = repository.updateProfile(profileUpdate(headline = "New headline"))
            val observed = headlineOf(repository.observeMe().first())

            assertIs<DomainResult.Success<Member>>(saved)
            assertEquals("New headline", saved.value.headline)
            assertEquals("New headline", observed)
        }

    @Test
    fun updateProfileValidationFailureLeavesTheCacheUnchanged() =
        runTest {
            seedViewer(memberDto(headline = "Old headline"))
            api.getMeReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))
            api.updateMeReplies.enqueue(NetworkResult.Failure(NetworkError.Validation(field = "links", message = "bad url")))

            val saved = repository.updateProfile(profileUpdate(headline = "New headline"))
            val observed = headlineOf(repository.observeMe().first())

            assertEquals(DomainResult.Failure(DomainError.Validation("links", "bad url")), saved)
            assertEquals("Old headline", observed)
        }

    @Test
    fun refreshWithUnreachableReturnsNetworkFailure() =
        runTest {
            api.getMeReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            val result = repository.refresh()

            assertEquals(DomainResult.Failure(DomainError.Network), result)
        }

    @Test
    fun searchMembersReturnsTwoPagesInOrder() =
        runTest {
            api.searchReplies.enqueue(
                NetworkResult.Success(
                    PageDto(items = listOf(memberDto(id = "mem_01", displayName = "Ada Lovelace")), nextCursor = "page-2"),
                ),
            )
            api.searchReplies.enqueue(
                NetworkResult.Success(
                    PageDto(items = listOf(memberDto(id = "mem_02", displayName = "Grace Hopper")), nextCursor = null),
                ),
            )

            val names = repository.searchMembers("a").asSnapshot().map { it.displayName }

            assertEquals(listOf("Ada Lovelace", "Grace Hopper"), names)
        }

    @Test
    fun searchedMemberIsReadableThroughObserveMemberFromTheCache() =
        runTest {
            api.searchReplies.enqueue(
                NetworkResult.Success(
                    PageDto(items = listOf(memberDto(id = "mem_02", displayName = "Grace Hopper")), nextCursor = null),
                ),
            )
            api.getMemberReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            repository.searchMembers("grace").asSnapshot()
            val result = repository.observeMember(MemberId("mem_02")).first()

            assertEquals("Grace Hopper", (result as DomainResult.Success).value.displayName)
        }

    @Test
    fun searchStoresEachLoadedMembersSummary() =
        runTest {
            api.searchReplies.enqueue(
                NetworkResult.Success(
                    PageDto(items = listOf(memberDto(id = "mem_02", displayName = "Grace Hopper")), nextCursor = null),
                ),
            )

            repository.searchMembers("grace").asSnapshot()

            assertEquals("Grace Hopper", memberDao.summary("mem_02")?.displayName)
        }

    @Test
    fun searchValidationFailureIsALoadErrorHoldingValidation() =
        runTest {
            api.searchReplies.enqueue(NetworkResult.Failure(NetworkError.Validation(field = "q", message = "too short")))

            val failure = assertFailsWith<DomainException> { repository.searchMembers("a").asSnapshot() }

            assertEquals(DomainError.Validation("q", "too short"), failure.error)
        }

    private suspend fun seedViewer(dto: MemberDto) {
        val graph = dto.toEntities()
        memberDao.upsertMember(graph.member, graph.links, graph.chapterIds, graph.topicIds)
        memberDao.setViewer(dto.id)
    }

    private fun headlineOf(result: DomainResult<Member>): String? = (result as? DomainResult.Success)?.value?.headline

    private fun memberDto(
        headline: String? = null,
        id: String = "mem_01",
        displayName: String = "Ada Lovelace",
    ): MemberDto =
        MemberDto(
            id = id,
            displayName = displayName,
            githubHandle = "ada",
            avatarUrl = null,
            headline = headline,
            bio = null,
            homeChapterId = null,
            followedChapterIds = emptyList(),
            topicIds = emptyList(),
            links = listOf(ProfileLinkDto(ProfileLinkTypeDto.GITHUB, "https://github.com/ada")),
            openToWork = false,
            joinedOn = LocalDate(2026, 3, 1),
        )

    private fun profileUpdate(headline: String): ProfileUpdate =
        ProfileUpdate(
            displayName = "Ada Lovelace",
            headline = headline,
            bio = null,
            links = listOf(ProfileLink(ProfileLinkType.GitHub, "https://github.com/ada")),
            openToWork = false,
        )

    private suspend fun <T> TestScope.emissions(
        flow: Flow<T>,
        expectedCount: Int,
    ): List<T> {
        val items = MutableStateFlow<List<T>>(emptyList())
        backgroundScope.launch(Dispatchers.Default) {
            flow.collect { value -> items.update { it + value } }
        }
        awaitUntil { items.value.size >= expectedCount }
        quietPeriod()
        return items.value
    }
}
