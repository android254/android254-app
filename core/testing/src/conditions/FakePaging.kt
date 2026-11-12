package ke.kotlinke.android254.core.testing.conditions

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import ke.kotlinke.android254.core.domain.result.DomainError
import kotlinx.coroutines.flow.Flow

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
