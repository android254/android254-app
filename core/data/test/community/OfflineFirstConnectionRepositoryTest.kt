package ke.kotlinke.android254.core.data.community

import androidx.paging.PagingSource
import androidx.paging.testing.asSnapshot
import ke.kotlinke.android254.core.data.people.toEntities
import ke.kotlinke.android254.core.data.support.DirectTransactionRunner
import ke.kotlinke.android254.core.data.support.FakeConnectionsApi
import ke.kotlinke.android254.core.data.support.RobolectricTests
import ke.kotlinke.android254.core.data.support.inMemoryDatabase
import ke.kotlinke.android254.core.domain.community.ConnectionState
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainException
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.local.community.ConnectionEntity
import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.community.ConnectionDto
import ke.kotlinke.android254.core.network.community.ConnectionStateDto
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
import kotlin.test.assertFailsWith
import kotlin.time.Instant

class OfflineFirstConnectionRepositoryTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private val connectionsApi = FakeConnectionsApi()
    private val repository =
        OfflineFirstConnectionRepository(
            connectionsApi = connectionsApi,
            connectionDao = database.connectionDao(),
            memberDao = database.memberDao(),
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

            val ids = repository.observeConnections().asSnapshot().map { it.member.id.value }

            assertEquals(listOf("mem_ada", "mem_grace", "mem_linus"), ids)
        }

    @Test
    fun aGuestsFirstLoadFailsWithUnauthorized() =
        runTest {
            connectionsApi.getConnectionsReplies.enqueue(NetworkResult.Failure(NetworkError.Unauthorized))

            val failure = assertFailsWith<DomainException> { repository.observeConnections().asSnapshot() }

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
            database.memberDao().upsertMember(graph.member, graph.links, graph.chapterIds, graph.topicIds)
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
        openToWork = false,
        joinedOn = LocalDate(2026, 3, 1),
    )
}
