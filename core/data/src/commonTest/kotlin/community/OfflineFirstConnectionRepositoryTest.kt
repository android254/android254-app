package ke.kotlinke.android254.core.data.community

import androidx.paging.PagingSource
import ke.kotlinke.android254.core.data.people.toEntities
import ke.kotlinke.android254.core.data.people.toSummaryEntity
import ke.kotlinke.android254.core.data.support.DirectTransactionRunner
import ke.kotlinke.android254.core.data.support.FakeConnectionsApi
import ke.kotlinke.android254.core.data.support.RobolectricTests
import ke.kotlinke.android254.core.data.support.awaitItems
import ke.kotlinke.android254.core.data.support.awaitRefreshFailure
import ke.kotlinke.android254.core.data.support.inMemoryDatabase
import ke.kotlinke.android254.core.domain.community.ConnectionState
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainException
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.local.community.ConnectionEntity
import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.local.people.TopicEntity
import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.community.ConnectionCodeDto
import ke.kotlinke.android254.core.network.community.ConnectionDto
import ke.kotlinke.android254.core.network.community.ConnectionStateDto
import ke.kotlinke.android254.core.network.community.MemberFoundDto
import ke.kotlinke.android254.core.network.community.NetworkDto
import ke.kotlinke.android254.core.network.community.NetworkLinkDto
import ke.kotlinke.android254.core.network.community.NetworkMemberDto
import ke.kotlinke.android254.core.network.people.MemberDto
import ke.kotlinke.android254.core.network.people.MemberSummaryDto
import ke.kotlinke.android254.core.network.people.TagDto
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
import kotlin.test.assertIs
import kotlin.time.Instant

class OfflineFirstConnectionRepositoryTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private val connectionsApi = FakeConnectionsApi()
    private val repository =
        OfflineFirstConnectionRepository(
            connectionsApi = connectionsApi,
            connectionDao = database.connectionDao(),
            pendingConnectionRequestDao = database.pendingConnectionRequestDao(),
            memberDao = database.memberDao(),
            chapterTopicDao = database.chapterTopicDao(),
            remoteKeyDao = database.remoteKeyDao(),
            transactionRunner = DirectTransactionRunner,
        )

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun twoMediatorPagesGiveConnectionsNewestFirst() =
        runTest {
            connectionsApi.getConnectionsReplies.enqueue(
                NetworkResult.Success(
                    PageDto(
                        items = listOf(connectionDto("mem_ada", "2026-03-03T00:00:00Z"), connectionDto("mem_grace", "2026-03-02T00:00:00Z")),
                        nextCursor = "c2",
                    ),
                ),
            )
            connectionsApi.getConnectionsReplies.enqueue(
                NetworkResult.Success(PageDto(items = listOf(connectionDto("mem_linus", "2026-03-01T00:00:00Z")), nextCursor = null)),
            )

            val ids = repository.observeConnections().awaitItems(3).map { it.member.id.value }

            assertEquals(listOf("mem_ada", "mem_grace", "mem_linus"), ids)
        }

    @Test
    fun aGuestsFirstLoadFailsWithUnauthorized() =
        runTest {
            connectionsApi.getConnectionsReplies.enqueue(NetworkResult.Failure(NetworkError.Unauthorized))

            val failure = assertIs<DomainException>(repository.observeConnections().awaitRefreshFailure())

            assertEquals(DomainError.Unauthorized, failure.error)
        }

    @Test
    fun aCachedConnectionStateIsEmittedThenTheFetchedOne() =
        runTest {
            database.connectionDao().replaceFirstPage(listOf(ConnectionEntity("mem_ada", Instant.parse("2026-01-01T00:00:00Z"), 0)))
            connectionsApi.getConnectionReplies.enqueue(
                NetworkResult.Success(ConnectionStateDto.Connected(Instant.parse("2026-02-01T00:00:00Z"))),
            )

            val emitted = repository.observeConnectionState(MemberId("mem_ada")).take(2).toList()

            assertEquals(
                listOf(
                    DomainResult.Success(ConnectionState.Connected(Instant.parse("2026-01-01T00:00:00Z"))),
                    DomainResult.Success(ConnectionState.Connected(Instant.parse("2026-02-01T00:00:00Z"))),
                ),
                emitted,
            )
        }

    @Test
    fun aFetchedNotConnectedRemovesTheConnectionFromTheList() =
        runTest {
            database.connectionDao().replaceFirstPage(listOf(ConnectionEntity("mem_ada", Instant.parse("2026-01-01T00:00:00Z"), 0)))
            connectionsApi.getConnectionReplies.enqueue(NetworkResult.Success(ConnectionStateDto.NotConnected))

            val state = repository.observeConnectionState(MemberId("mem_ada")).first { it is DomainResult.Success && it.value == ConnectionState.NotConnected }

            assertEquals(DomainResult.Success(ConnectionState.NotConnected), state)
            assertEquals(emptyList(), listedMemberIds())
        }

    @Test
    fun aNewConnectionWithACachedMemberShowsInTheListAfterTheFetch() =
        runTest {
            val graph = memberDto("mem_ada", "Ada Lovelace").toEntities()
            database.memberDao().upsertMember(graph.member, graph.links, graph.tags, graph.chapterIds, graph.topicIds)
            connectionsApi.getConnectionReplies.enqueue(
                NetworkResult.Success(ConnectionStateDto.Connected(Instant.parse("2026-02-01T00:00:00Z"))),
            )

            val state = repository.observeConnectionState(MemberId("mem_ada")).first()

            assertEquals(DomainResult.Success(ConnectionState.Connected(Instant.parse("2026-02-01T00:00:00Z"))), state)
            assertEquals(listOf("mem_ada"), listedMemberIds())
        }

    @Test
    fun notFoundWithNoCacheGivesNotFound() =
        runTest {
            connectionsApi.getConnectionReplies.enqueue(NetworkResult.Failure(NetworkError.NotFound))

            val result = repository.observeConnectionState(MemberId("mem_missing")).first()

            assertEquals(DomainResult.Failure(DomainError.NotFound), result)
        }

    @Test
    fun lookUpCodeReturnsTheMemberAndTheState() =
        runTest {
            val since = Instant.parse("2026-03-03T00:00:00Z")
            connectionsApi.lookUpCodeReplies.enqueue(
                NetworkResult.Success(MemberFoundDto(memberDto("mem_ada", "Ada"), ConnectionStateDto.Connected(since))),
            )

            val result = repository.lookUpCode("A254:mem_ada:code_1")

            val found = (result as DomainResult.Success).value
            assertEquals("mem_ada", found.member.id.value)
            assertEquals("Ada", found.member.displayName)
            assertEquals(ConnectionState.Connected(since), found.connection)
        }

    @Test
    fun lookUpCodeNotFoundReturnsNotFound() =
        runTest {
            connectionsApi.lookUpCodeReplies.enqueue(NetworkResult.Failure(NetworkError.NotFound))

            assertEquals(DomainResult.Failure(DomainError.NotFound), repository.lookUpCode("A254:mem_x:code_0"))
        }

    @Test
    fun lookUpCodeValidationReturnsValidation() =
        runTest {
            connectionsApi.lookUpCodeReplies.enqueue(NetworkResult.Failure(NetworkError.Validation("qrPayload", "Bad code")))

            assertEquals(
                DomainResult.Failure(DomainError.Validation("qrPayload", "Bad code")),
                repository.lookUpCode("nonsense"),
            )
        }

    @Test
    fun lookUpCodeNetworkFailureReturnsNetwork() =
        runTest {
            connectionsApi.lookUpCodeReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            assertEquals(DomainResult.Failure(DomainError.Network), repository.lookUpCode("A254:mem_ada:code_1"))
        }

    @Test
    fun lookUpCodeResolvesTheCachedTopics() =
        runTest {
            database.chapterTopicDao().replaceTopics(listOf(TopicEntity(id = "top_kotlin", name = "Kotlin")))
            connectionsApi.lookUpCodeReplies.enqueue(
                NetworkResult.Success(
                    MemberFoundDto(
                        memberDto("mem_ada", "Ada").copy(topicIds = listOf("top_kotlin")),
                        ConnectionStateDto.NotConnected,
                    ),
                ),
            )

            val found = (repository.lookUpCode("A254:mem_ada:code_1") as DomainResult.Success).value

            assertEquals(
                listOf("Kotlin"),
                found.member.topics.items
                    .map { it.name },
            )
        }

    @Test
    fun lookUpCodeStoresNothing() =
        runTest {
            connectionsApi.lookUpCodeReplies.enqueue(
                NetworkResult.Success(MemberFoundDto(memberDto("mem_ada", "Ada"), ConnectionStateDto.NotConnected)),
            )

            repository.lookUpCode("A254:mem_ada:code_1")

            assertEquals(emptyList(), listedMemberIds())
            assertEquals(null, database.memberDao().observeMember("mem_ada").first())
        }

    @Test
    fun connectSuccessPutsTheMemberFirstAndMakesTheStateConnected() =
        runTest {
            seedConnection("mem_grace", "2026-01-01T00:00:00Z")
            connectionsApi.connectReplies.enqueue(NetworkResult.Success(connectionDto("mem_ada", "2026-03-03T00:00:00Z")))
            connectionsApi.getConnectionReplies.enqueue(NetworkResult.Success(ConnectionStateDto.Connected(Instant.parse("2026-03-03T00:00:00Z"))))

            val result = repository.connectByCode("A254:mem_ada:code_1")

            assertEquals(
                "mem_ada",
                (result as DomainResult.Success)
                    .value.member.id.value,
            )
            assertEquals(listOf("mem_ada", "mem_grace"), listedMemberIds())
            assertEquals(
                DomainResult.Success(ConnectionState.Connected(Instant.parse("2026-03-03T00:00:00Z"))),
                repository.observeConnectionState(MemberId("mem_ada")).first(),
            )
        }

    @Test
    fun connectConflictReturnsConflictAndStoresNothing() =
        runTest {
            connectionsApi.connectReplies.enqueue(NetworkResult.Failure(NetworkError.Conflict(null)))

            val result = repository.connectByCode("A254:mem_ada:code_1")

            assertEquals(DomainResult.Failure(DomainError.Conflict(null)), result)
            assertEquals(emptyList(), listedMemberIds())
            assertEquals(null, database.memberDao().observeMember("mem_ada").first())
        }

    @Test
    fun networkIsMappedInTheServersOrderWithTags() =
        runTest {
            connectionsApi.getNetworkReplies.enqueue(
                NetworkResult.Success(
                    NetworkDto(
                        connectionCount = 2,
                        sharedTopicCount = 3,
                        members =
                            listOf(
                                NetworkMemberDto(MemberSummaryDto("mem_ada", "Ada", "ada", null, listOf(TagDto("mentor", "Mentor"))), 3),
                                NetworkMemberDto(MemberSummaryDto("mem_grace", "Grace", "grace", null), 1),
                            ),
                        links = listOf(NetworkLinkDto("mem_ada", "mem_grace")),
                    ),
                ),
            )

            val network = (repository.observeNetwork().first() as DomainResult.Success).value

            assertEquals(2, network.connectionCount)
            assertEquals(3, network.sharedTopicCount)
            assertEquals(listOf("mem_ada", "mem_grace"), network.members.map { it.member.id.value })
            assertEquals(
                listOf("mentor"),
                network.members
                    .first()
                    .member.tags
                    .map { it.id.value },
            )
            assertEquals(listOf(3, 1), network.members.map { it.sharedTopics })
            assertEquals(listOf("mem_ada" to "mem_grace"), network.links.map { it.a.value to it.b.value })
        }

    @Test
    fun networkErrorsMapToDomainErrors() =
        runTest {
            connectionsApi.getNetworkReplies.enqueue(NetworkResult.Failure(NetworkError.Unauthorized))
            connectionsApi.getNetworkReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            assertEquals(DomainResult.Failure(DomainError.Unauthorized), repository.observeNetwork().first())
            assertIs<DomainResult.Failure>(repository.observeNetwork().first())
        }

    @Test
    fun aRetriedConnectAfterUnreachableSendsTheSameKeyBothTimes() =
        runTest {
            connectionsApi.connectReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))
            connectionsApi.connectReplies.enqueue(NetworkResult.Success(connectionDto("mem_ada", "2026-03-03T00:00:00Z")))

            val result = repository.connectByCode("A254:mem_ada:code_1")

            assertEquals(2, connectionsApi.connectKeys.size)
            assertEquals(connectionsApi.connectKeys[0], connectionsApi.connectKeys[1])
            assertEquals(
                "mem_ada",
                (result as DomainResult.Success)
                    .value.member.id.value,
            )
        }

    @Test
    fun removeSuccessDropsTheConnection() =
        runTest {
            seedConnection("mem_ada", "2026-01-01T00:00:00Z")
            connectionsApi.removeConnectionReplies.enqueue(NetworkResult.Success(Unit))

            val result = repository.removeConnection(MemberId("mem_ada"))

            assertEquals(DomainResult.Success(Unit), result)
            assertEquals(emptyList(), listedMemberIds())
        }

    @Test
    fun theCodeIsEmittedCachedThenFresh() =
        runTest {
            database.connectionDao().setCode("A254:mem_01:old")
            connectionsApi.getMyCodeReplies.enqueue(NetworkResult.Success(ConnectionCodeDto("A254:mem_01:new")))

            val emitted = repository.observeMyCode().take(2).toList()

            assertEquals(
                listOf(DomainResult.Success("A254:mem_01:old"), DomainResult.Success("A254:mem_01:new")),
                emitted,
            )
        }

    @Test
    fun resetReplacesTheCachedCode() =
        runTest {
            database.connectionDao().setCode("A254:mem_01:old")
            connectionsApi.resetMyCodeReplies.enqueue(NetworkResult.Success(ConnectionCodeDto("A254:mem_01:new")))
            connectionsApi.getMyCodeReplies.enqueue(NetworkResult.Success(ConnectionCodeDto("A254:mem_01:new")))

            val result = repository.resetMyCode()

            assertEquals(DomainResult.Success("A254:mem_01:new"), result)
            assertEquals(DomainResult.Success("A254:mem_01:new"), repository.observeMyCode().first())
        }

    @Test
    fun aGuestsMyCodeFailsWithUnauthorized() =
        runTest {
            connectionsApi.getMyCodeReplies.enqueue(NetworkResult.Failure(NetworkError.Unauthorized))

            val result = repository.observeMyCode().first()

            assertEquals(DomainResult.Failure(DomainError.Unauthorized), result)
        }

    /** Stores [id] as a cached member with a summary, then puts them at the top of the connections. */
    private suspend fun seedConnection(
        id: String,
        connectedAt: String,
    ) {
        val dto = memberDto(id, id.removePrefix("mem_").replaceFirstChar { it.uppercase() })
        val graph = dto.toEntities()
        database.memberDao().upsertMember(graph.member, graph.links, graph.tags, graph.chapterIds, graph.topicIds)
        database.memberDao().upsertSummaries(listOf(dto.toSummaryEntity()))
        database.connectionDao().insertAtTop(ConnectionEntity(id, Instant.parse(connectedAt), 0))
    }

    /** The member IDs the connection list shows, read straight from the list's paging source. */
    private suspend fun listedMemberIds(): List<String> {
        val result = database.connectionDao().pagingSource().load(PagingSource.LoadParams.Refresh(null, 20, false))
        return (result as PagingSource.LoadResult.Page).data.map { it.connection.memberId }
    }

    private fun connectionDto(
        memberId: String,
        connectedAt: String,
    ) = ConnectionDto(
        member = memberDto(memberId, memberId.removePrefix("mem_").replaceFirstChar { it.uppercase() }),
        connectedAt = Instant.parse(connectedAt),
    )

    private fun memberDto(
        id: String,
        displayName: String,
    ) = MemberDto(
        id = id,
        displayName = displayName,
        githubHandle = id.removePrefix("mem_"),
        avatarUrl = null,
        headline = null,
        bio = null,
        homeChapterId = null,
        followedChapterIds = emptyList(),
        topicIds = emptyList(),
        links = emptyList(),
        tags = emptyList(),
        openToWork = false,
        acceptsMentees = false,
        joinedOn = LocalDate(2026, 3, 1),
    )
}
