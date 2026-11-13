package ke.kotlinke.android254.core.data.support

import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.paging.PagingDataEvent
import androidx.paging.PagingDataPresenter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Collects this paged flow until the presented list holds [count] items, then returns them.
 *
 * Use it over a RemoteMediator-backed list. The mediator's REFRESH stores rows in the cache after the first, empty load,
 * so a plain `asSnapshot()` can settle on that empty list. Reading the last item lets the presenter load the next page,
 * as a scrolling list would.
 */
suspend fun <T : Any> Flow<PagingData<T>>.awaitItems(count: Int): List<T> =
    coroutineScope {
        val presenter = CollectingPresenter<T>()
        val collecting = launch(Dispatchers.Default) { collectLatest { presenter.collectFrom(it) } }
        try {
            awaitUntil {
                if (presenter.size > 0) {
                    presenter[presenter.size - 1]
                }
                presenter.snapshot().items.size == count
            }
        } finally {
            collecting.cancel()
        }
        presenter.snapshot().items
    }

/**
 * Collects this paged flow until its first load fails, and returns that error. Use it over a RemoteMediator-backed list
 * whose first load is expected to fail.
 */
suspend fun <T : Any> Flow<PagingData<T>>.awaitRefreshFailure(): Throwable =
    coroutineScope {
        val presenter = CollectingPresenter<T>()
        val collecting = launch(Dispatchers.Default) { collectLatest { presenter.collectFrom(it) } }
        try {
            awaitUntil { presenter.loadStateFlow.value?.refresh is LoadState.Error }
        } finally {
            collecting.cancel()
        }
        (presenter.loadStateFlow.value?.refresh as LoadState.Error).error
    }

private class CollectingPresenter<T : Any> : PagingDataPresenter<T>(Dispatchers.Unconfined) {
    override suspend fun presentPagingDataEvent(event: PagingDataEvent<T>) = Unit
}
