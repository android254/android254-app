package ke.kotlinke.android254.core.testing.conditions

import androidx.paging.PagingSource
import androidx.paging.PagingState
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainException
import kotlinx.coroutines.delay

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
            nextKey = next.takeIf { it < all.size },
        )
    }
}
