package ke.kotlinke.android254.core.data.people

import androidx.paging.testing.asSnapshot
import ke.kotlinke.android254.core.data.support.DirectTransactionRunner
import ke.kotlinke.android254.core.data.support.FakeMembersApi
import ke.kotlinke.android254.core.data.support.RobolectricTests
import ke.kotlinke.android254.core.data.support.awaitUntil
import ke.kotlinke.android254.core.data.support.inMemoryDatabase
import ke.kotlinke.android254.core.data.support.quietPeriod
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.TagId
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.ProfileLink
import ke.kotlinke.android254.core.domain.people.ProfileLinkType
import ke.kotlinke.android254.core.domain.people.ProfileUpdate
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainException
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.result.getOrNull
import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.network.common.ItemsDto
import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.people.MemberDto
import ke.kotlinke.android254.core.network.people.MemberTalkDto
import ke.kotlinke.android254.core.network.people.ProfileLinkDto
import ke.kotlinke.android254.core.network.people.TagDto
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
import kotlin.time.Instant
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
    fun aNewPhotoShowsOnTheProfileAndRemovingItBringsTheOldOneBack() =
        runTest {
            seedViewer(memberDto())
            api.photoReplies.enqueue(NetworkResult.Success(memberDto().copy(avatarUrl = "https://photos.test/new.jpg")))
            api.photoReplies.enqueue(NetworkResult.Success(memberDto().copy(avatarUrl = "https://photos.test/github.jpg")))

            assertEquals("https://photos.test/new.jpg", repository.setPhoto(byteArrayOf(1)).getOrNull()?.avatarUrl)
            assertEquals("https://photos.test/github.jpg", repository.removePhoto().getOrNull()?.avatarUrl)
        }

    @Test
    fun aPhotoThatCantBeSentFails() =
        runTest {
            seedViewer(memberDto())
            api.photoReplies.enqueue(NetworkResult.Failure(NetworkError.Validation(field = "photo", message = "too big")))

            assertEquals(DomainResult.Failure(DomainError.Validation("photo", "too big")), repository.setPhoto(byteArrayOf(1)))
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

    @Test
    fun directoryReturnsTwoPagesAndSendsTheFilters() =
        runTest {
            api.directoryReplies.enqueue(
                NetworkResult.Success(
                    PageDto(items = listOf(memberDto(id = "mem_01", displayName = "Ada Lovelace")), nextCursor = "page-2"),
                ),
            )
            api.directoryReplies.enqueue(
                NetworkResult.Success(
                    PageDto(items = listOf(memberDto(id = "mem_02", displayName = "Grace Hopper")), nextCursor = null),
                ),
            )

            val names = repository.observeDirectory("", TagId("mentor"), openToWork = true).asSnapshot().map { it.displayName }

            assertEquals(listOf("Ada Lovelace", "Grace Hopper"), names)
            assertEquals(Triple("", "mentor", true), api.directoryRequests.first())
        }

    @Test
    fun directoryStoresTheMembersWithTheirTagsInOrder() =
        runTest {
            val tags = listOf(TagDto("mentor", "Mentor"), TagDto("gde", "GDE"), TagDto("writer", "Writer"))
            api.directoryReplies.enqueue(
                NetworkResult.Success(PageDto(items = listOf(memberDto(id = "mem_02", tags = tags)), nextCursor = null)),
            )

            repository.observeDirectory("", null, openToWork = false).asSnapshot()

            val stored = memberDao.observeMember("mem_02").first()
            assertEquals(listOf("mentor", "gde", "writer"), stored?.tags?.map { it.tagId })
        }

    @Test
    fun directoryFailureIsALoadErrorHoldingUnauthorized() =
        runTest {
            api.directoryReplies.enqueue(NetworkResult.Failure(NetworkError.Unauthorized))

            val error = assertFailsWith<DomainException> { repository.observeDirectory("", null, false).asSnapshot() }

            assertEquals(DomainError.Unauthorized, error.error)
        }

    @Test
    fun suggestionsEmitTheNetworkResults() =
        runTest {
            api.suggestionsReplies.enqueue(NetworkResult.Success(ItemsDto(listOf(memberDto(id = "mem_03", displayName = "Linus")))))

            val names = repository.observeSuggestions().first().map { it.displayName }

            assertEquals(listOf("Linus"), names)
        }

    @Test
    fun suggestionsFallBackToAnEmptyListOnFailure() =
        runTest {
            api.suggestionsReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            assertEquals(emptyList(), repository.observeSuggestions().first())
        }

    @Test
    fun talksAreCachedAndReadBackNewestFirst() =
        runTest {
            api.talksReplies.enqueue(
                NetworkResult.Success(
                    ItemsDto(
                        listOf(
                            talkDto("ses_old", "2026-01-01T09:00:00Z"),
                            talkDto("ses_new", "2026-06-01T09:00:00Z"),
                        ),
                    ),
                ),
            )

            val fresh = repository.observeTalks(MemberId("mem_01")).first { it.isNotEmpty() }

            assertEquals(listOf("ses_new", "ses_old"), fresh.map { it.sessionId.value })
            // The cache serves them again with no network reply queued for a fresh read.
            api.talksReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))
            val cached = repository.observeTalks(MemberId("mem_01")).first { it.isNotEmpty() }
            assertEquals(fresh, cached)
        }

    @Test
    fun talksAreEmptyWhenTheMemberHasNone() =
        runTest {
            api.talksReplies.enqueue(NetworkResult.Success(ItemsDto(emptyList())))

            assertEquals(emptyList(), repository.observeTalks(MemberId("mem_01")).first())
        }

    @Test
    fun requestMentorshipSuccessReturnsUnit() =
        runTest {
            api.mentorshipReplies.enqueue(NetworkResult.Success(Unit))

            assertEquals(DomainResult.Success(Unit), repository.requestMentorship(MemberId("mem_01")))
        }

    @Test
    fun requestMentorshipConflictReturnsConflict() =
        runTest {
            api.mentorshipReplies.enqueue(NetworkResult.Failure(NetworkError.Conflict(null)))

            assertEquals(
                DomainResult.Failure(DomainError.Conflict(null)),
                repository.requestMentorship(MemberId("mem_01")),
            )
        }

    private fun talkDto(
        sessionId: String,
        startsAt: String,
    ) = MemberTalkDto(
        sessionId = sessionId,
        eventId = "evt_01",
        title = "Talk $sessionId",
        eventTitle = "DevFest",
        startsAt = Instant.parse(startsAt),
        minutes = 30,
    )

    private suspend fun seedViewer(dto: MemberDto) {
        val graph = dto.toEntities()
        memberDao.upsertMember(graph.member, graph.links, graph.tags, graph.chapterIds, graph.topicIds)
        memberDao.setViewer(dto.id)
    }

    private fun headlineOf(result: DomainResult<Member>): String? = (result as? DomainResult.Success)?.value?.headline

    private fun memberDto(
        headline: String? = null,
        id: String = "mem_01",
        displayName: String = "Ada Lovelace",
        tags: List<TagDto> = emptyList(),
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
            tags = tags,
            openToWork = false,
            acceptsMentees = false,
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
