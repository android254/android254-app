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
 * A list that shows only some of the items it loads passes [hasShownItems]. One load then fetches page after page until a
 * page has an item to show or the list ends. Paging can drop an APPEND asked for while another load is finishing, and a
 * list with no rows never asks again, so it would stay empty.
 *
 * After a REFRESH commits, or a load of several pages ends, [onRefreshStored] runs so the list's paging source can be
 * invalidated (see [RefreshInvalidatedSources]).
 *
 * @property listKey the key of the list in the `remote_keys` table, such as `connections`.
 * @property storePage writes one page: the items, and whether the page starts a fresh list (REFRESH).
 * @property onRefreshStored runs once after a REFRESH, or a load of several pages, has committed its last page.
 * @property hasShownItems whether the list shows any of a page's items. By default every page counts.
 */
@OptIn(ExperimentalPagingApi::class)
internal class CursorRemoteMediator<D : Any, E : Any>(
    private val listKey: String,
    private val remoteKeyDao: RemoteKeyDao,
    private val transactionRunner: DatabaseTransactionRunner,
    private val fetch: suspend (cursor: String?, limit: Int) -> NetworkResult<PageDto<D>>,
    private val storePage: suspend (items: List<D>, isRefresh: Boolean) -> Unit,
    private val onRefreshStored: () -> Unit = {},
    private val hasShownItems: (items: List<D>) -> Boolean = { true },
) : RemoteMediator<Int, E>() {
    override suspend fun initialize(): InitializeAction = InitializeAction.LAUNCH_INITIAL_REFRESH

    override suspend fun load(
        loadType: LoadType,
        state: PagingState<Int, E>,
    ): MediatorResult =
        when (loadType) {
            LoadType.REFRESH -> loadPages(cursor = null, pageSize = state.config.pageSize, isRefresh = true)
            LoadType.PREPEND -> MediatorResult.Success(endOfPaginationReached = true)
            LoadType.APPEND -> appendNextPage(state.config.pageSize)
        }

    private suspend fun appendNextPage(pageSize: Int): MediatorResult {
        val cursor =
            remoteKeyDao.remoteKey(listKey)?.nextCursor
                ?: return MediatorResult.Success(endOfPaginationReached = true)
        return loadPages(cursor = cursor, pageSize = pageSize, isRefresh = false)
    }

    private suspend fun loadPages(
        cursor: String?,
        pageSize: Int,
        isRefresh: Boolean,
    ): MediatorResult {
        var result = fetchAndStore(cursor, pageSize, isRefresh)
        var needsInvalidation = isRefresh && result is NetworkResult.Success
        var nextCursor = cursorToKeepLoading(result)
        while (nextCursor != null) {
            needsInvalidation = true
            result = fetchAndStore(nextCursor, pageSize, isRefresh = false)
            nextCursor = cursorToKeepLoading(result)
        }
        if (needsInvalidation) {
            onRefreshStored()
        }
        return when (result) {
            is NetworkResult.Success -> MediatorResult.Success(endOfPaginationReached = result.value.nextCursor == null)
            is NetworkResult.Failure -> failure(result.error)
        }
    }

    private suspend fun fetchAndStore(
        cursor: String?,
        pageSize: Int,
        isRefresh: Boolean,
    ): NetworkResult<PageDto<D>> {
        val result = fetch(cursor, pageSize)
        if (result is NetworkResult.Success) {
            transactionRunner.inTransaction {
                storePage(result.value.items, isRefresh)
                remoteKeyDao.upsert(RemoteKeyEntity(listKey = listKey, nextCursor = result.value.nextCursor))
            }
        }
        return result
    }

    private fun cursorToKeepLoading(result: NetworkResult<PageDto<D>>): String? =
        when (result) {
            is NetworkResult.Success -> result.value.nextCursor.takeUnless { hasShownItems(result.value.items) }
            is NetworkResult.Failure -> null
        }

    private fun failure(error: NetworkError): MediatorResult = MediatorResult.Error(DomainException(error.toDomainError()))
}
