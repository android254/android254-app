package ke.kotlinke.android254.core.data.paging

import androidx.paging.ExperimentalPagingApi
import androidx.paging.LoadType
import androidx.paging.PagingConfig
import androidx.paging.PagingState
import androidx.paging.RemoteMediator
import ke.kotlinke.android254.core.data.support.DirectTransactionRunner
import ke.kotlinke.android254.core.data.support.RobolectricTests
import ke.kotlinke.android254.core.data.support.inMemoryDatabase
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainException
import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.local.paging.RemoteKeyEntity
import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

@OptIn(ExperimentalPagingApi::class)
class CursorRemoteMediatorTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private val remoteKeyDao = database.remoteKeyDao()
    private val stored = mutableListOf<Pair<List<String>, Boolean>>()
    private val requestedCursors = mutableListOf<String?>()
    private val replies = ArrayDeque<NetworkResult<PageDto<String>>>()

    private val mediator =
        CursorRemoteMediator<String, String>(
            listKey = "connections",
            remoteKeyDao = remoteKeyDao,
            transactionRunner = DirectTransactionRunner,
            fetch = { cursor, _ ->
                requestedCursors += cursor
                replies.removeFirst()
            },
            storePage = { items, isRefresh ->
                stored += items to isRefresh
            },
        )

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun refreshStoresThePageAndItsCursor() =
        runTest {
            replies.addLast(NetworkResult.Success(PageDto(listOf("a", "b"), nextCursor = "c2")))

            val result = mediator.load(LoadType.REFRESH, emptyState())

            assertEquals(false, assertIs<RemoteMediator.MediatorResult.Success>(result).endOfPaginationReached)
            assertEquals(listOf(listOf("a", "b") to true), stored)
            assertEquals("c2", remoteKeyDao.remoteKey("connections")?.nextCursor)
        }

    @Test
    fun appendPassesTheStoredCursor() =
        runTest {
            remoteKeyDao.upsert(RemoteKeyEntity(listKey = "connections", nextCursor = "c2"))
            replies.addLast(NetworkResult.Success(PageDto(listOf("c"), nextCursor = null)))

            val result = mediator.load(LoadType.APPEND, emptyState())

            assertEquals(true, assertIs<RemoteMediator.MediatorResult.Success>(result).endOfPaginationReached)
            assertEquals(listOf<String?>("c2"), requestedCursors)
            assertEquals(listOf(listOf("c") to false), stored)
        }

    @Test
    fun appendAfterAnEndedListFinishesWithoutFetching() =
        runTest {
            remoteKeyDao.upsert(RemoteKeyEntity(listKey = "connections", nextCursor = null))

            val result = mediator.load(LoadType.APPEND, emptyState())

            assertEquals(true, assertIs<RemoteMediator.MediatorResult.Success>(result).endOfPaginationReached)
            assertEquals(emptyList(), requestedCursors)
            assertEquals(emptyList(), stored)
        }

    @Test
    fun appendWithNoKeyRowFinishesWithoutFetching() =
        runTest {
            val result = mediator.load(LoadType.APPEND, emptyState())

            assertEquals(true, assertIs<RemoteMediator.MediatorResult.Success>(result).endOfPaginationReached)
            assertEquals(emptyList(), requestedCursors)
            assertEquals(emptyList(), stored)
            assertNull(remoteKeyDao.remoteKey("connections"))
        }

    @Test
    fun unauthorizedRefreshGivesAnErrorHoldingTheDomainError() =
        runTest {
            replies.addLast(NetworkResult.Failure(NetworkError.Unauthorized))

            val result = mediator.load(LoadType.REFRESH, emptyState())

            val error = assertIs<RemoteMediator.MediatorResult.Error>(result).throwable
            assertEquals(DomainError.Unauthorized, assertIs<DomainException>(error).error)
            assertEquals(emptyList(), stored)
            assertNull(remoteKeyDao.remoteKey("connections"))
        }

    private fun emptyState() =
        PagingState<Int, String>(
            pages = emptyList(),
            anchorPosition = null,
            config = PagingConfig(pageSize = 20),
            leadingPlaceholderCount = 0,
        )
}
