package ke.kotlinke.android254.core.data.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import ke.kotlinke.android254.core.data.error.toDomainError
import ke.kotlinke.android254.core.domain.result.DomainException
import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.result.NetworkResult

/**
 * Pages a cursor API for a search or any list that isn't cached. Each load calls [fetch] with the cursor from the last
 * page, or `null` for the first page, and the page size Paging asks for.
 *
 * A `null` next cursor ends the list. A failure becomes `LoadResult.Error` holding a [DomainException] with the mapped
 * error. [onPage] maps each page's items and stores them in one step, such as an upsert into Room, and returns what the
 * list shows. Refresh always restarts from the first page, so [getRefreshKey] returns `null`.
 */
internal class NetworkPagingSource<D : Any, T : Any>(
    private val fetch: suspend (cursor: String?, limit: Int) -> NetworkResult<PageDto<D>>,
    private val onPage: suspend (List<D>) -> List<T>,
) : PagingSource<String, T>() {
    override fun getRefreshKey(state: PagingState<String, T>): String? = null

    override suspend fun load(params: LoadParams<String>): LoadResult<String, T> =
        when (val result = fetch(params.key, params.loadSize)) {
            is NetworkResult.Success -> {
                LoadResult.Page(
                    data = onPage(result.value.items),
                    prevKey = null,
                    nextKey = result.value.nextCursor,
                )
            }

            is NetworkResult.Failure -> {
                LoadResult.Error(DomainException(result.error.toDomainError()))
            }
        }
}
