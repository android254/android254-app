package ke.kotlinke.android254.core.data.paging

import androidx.paging.ExperimentalPagingApi
import androidx.paging.LoadType
import androidx.paging.PagingState
import androidx.paging.RemoteMediator
import ke.kotlinke.android254.core.data.error.toDomainError
import ke.kotlinke.android254.core.domain.result.DomainException
import ke.kotlinke.android254.core.local.database.DatabaseTransactionRunner
import ke.kotlinke.android254.core.local.paging.RemoteKeyDao
import ke.kotlinke.android254.core.local.paging.RemoteKeyEntity
import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult

/**
 * Pages a cursor-paged list from the server into the local cache that its paging source reads.
 *
 * A REFRESH fetches the first page with a `null` cursor. An APPEND reads the cursor stored under [listKey] and fetches
 * the page after it. A missing row or a stored `null` cursor means there is nothing after the first page, so APPEND
 * ends at once without fetching. A PREPEND has nothing to load and ends at once. Each successful page is stored with
 * [storePage] and its new cursor is saved, in one transaction, so the cache and the cursor never disagree. A failed load writes nothing and returns
 * [RemoteMediator.MediatorResult.Error] holding a [DomainException] with the mapped error.
 *
 * After a REFRESH commits, [onRefreshStored] runs so the list's paging source can be invalidated (see
 * [RefreshInvalidatedSources]).
 *
 * @property listKey the key of the list in the `remote_keys` table, such as `connections`.
 * @property storePage writes one page: the items, and whether the page starts a fresh list (REFRESH).
 * @property onRefreshStored runs after a REFRESH page and its cursor are committed.
 */
@OptIn(ExperimentalPagingApi::class)
internal class CursorRemoteMediator<D : Any, E : Any>(
    private val listKey: String,
    private val remoteKeyDao: RemoteKeyDao,
    private val transactionRunner: DatabaseTransactionRunner,
    private val fetch: suspend (cursor: String?, limit: Int) -> NetworkResult<PageDto<D>>,
    private val storePage: suspend (items: List<D>, isRefresh: Boolean) -> Unit,
    private val onRefreshStored: () -> Unit = {},
) : RemoteMediator<Int, E>() {
    override suspend fun initialize(): InitializeAction = InitializeAction.LAUNCH_INITIAL_REFRESH

    override suspend fun load(
        loadType: LoadType,
        state: PagingState<Int, E>,
    ): MediatorResult =
        when (loadType) {
            LoadType.REFRESH -> loadPage(cursor = null, pageSize = state.config.pageSize, isRefresh = true)
            LoadType.PREPEND -> MediatorResult.Success(endOfPaginationReached = true)
            LoadType.APPEND -> appendNextPage(state.config.pageSize)
        }

    private suspend fun appendNextPage(pageSize: Int): MediatorResult {
        val cursor =
            remoteKeyDao.remoteKey(listKey)?.nextCursor
                ?: return MediatorResult.Success(endOfPaginationReached = true)
        return loadPage(cursor = cursor, pageSize = pageSize, isRefresh = false)
    }

    private suspend fun loadPage(
        cursor: String?,
        pageSize: Int,
        isRefresh: Boolean,
    ): MediatorResult =
        when (val result = fetch(cursor, pageSize)) {
            is NetworkResult.Success -> {
                val page = result.value
                transactionRunner.inTransaction {
                    storePage(page.items, isRefresh)
                    remoteKeyDao.upsert(RemoteKeyEntity(listKey = listKey, nextCursor = page.nextCursor))
                }
                if (isRefresh) {
                    onRefreshStored()
                }
                MediatorResult.Success(endOfPaginationReached = page.nextCursor == null)
            }

            is NetworkResult.Failure -> {
                failure(result.error)
            }
        }

    private fun failure(error: NetworkError): MediatorResult = MediatorResult.Error(DomainException(error.toDomainError()))
}
