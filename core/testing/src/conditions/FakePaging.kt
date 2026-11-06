package ke.kotlinke.android254.core.testing.conditions

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.PagingSource
import androidx.paging.PagingState
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow

/**
 * A paged source over an in-memory list that honours the conditions. Each load waits for the latency, then fails when a
 * read failure or the [gate] reports one, and otherwise serves `pageSize` items from the offset it was asked for.
 *
 * @param items the list to page through. Read on every load, so a list that changes is seen on its next page.
 * @param conditions the conditions every load checks.
 * @param gate a failure the list's own rules report for a load, such as a guest asking for organiser data, or null.
 */
internal class FakePagingSource<T : Any>(
    private val items: () -> List<T>,
    private val conditions: FakeConditions,
    private val gate: () -> DomainError? = { null },
) : PagingSource<Int, T>() {
    override fun getRefreshKey(state: PagingState<Int, T>): Int? = null

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, T> {
        val current = conditions.state.value
        delay(current.latency)
        val failure = current.readFailure ?: gate()
        if (failure != null) {
            return LoadResult.Error(DomainException(failure))
        }
        val all = items()
        val offset = params.key ?: 0
        val page = all.drop(offset).take(current.pageSize)
        val next = offset + page.size
        return LoadResult.Page(
            data = page,
            prevKey = null,
            nextKey = if (next >= all.size) null else next,
        )
    }
}

/**
 * Pages through [items] under the conditions, in list order. The pager is configured with the page size current when it
 * is created, and each load serves the page size current at that load.
 *
 * @param gate a failure the list's own rules report for a load, or null for none.
 * @param items the list to page through.
 */
internal fun <T : Any> FakeConditions.pager(
    gate: () -> DomainError? = { null },
    items: () -> List<T>,
): Flow<PagingData<T>> {
    val conditions = this
    val pageSize = state.value.pageSize
    return Pager(
        config = PagingConfig(pageSize = pageSize, initialLoadSize = pageSize),
        pagingSourceFactory = { FakePagingSource(items, conditions, gate) },
    ).flow
}
