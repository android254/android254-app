package ke.kotlinke.android254.core.data.support

import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.paging.PagingDataEvent
import androidx.paging.PagingDataPresenter
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.coroutines.CoroutineContext

/**
 * Collects this paged flow until [until] holds for what the list presents, then returns that presentation.
 *
 * Use it over a RemoteMediator-backed list. The mediator's REFRESH stores rows in the cache after the first, empty load,
 * so a plain `asSnapshot()` can settle on that empty list. Reading the last item lets the presenter load the next page,
 * as a scrolling list would.
 *
 * The presenter runs on the test's own dispatcher, the same one [until] is read on, so the list is never changed on one
 * thread while another reads it. Room and the repositories still work off the test scheduler, so the wait is in real
 * time (see [awaitUntil]). On timeout the failure names [wanted] and shows the presented items and the load states.
 */
suspend fun <T : Any> Flow<PagingData<T>>.awaitPresented(
    wanted: String = "the presentation the test waits for",
    until: (PagedPresentation<T>) -> Boolean,
): PagedPresentation<T> =
    coroutineScope {
        val presenter = CollectingPresenter<T>(currentCoroutineContext().minusKey(Job))
        val collecting = launch { collectLatest { presenter.collectFrom(it) } }
        try {
            awaitUntil(describe = { presenter.describe(wanted) }) {
                if (presenter.size > 0) {
                    presenter[presenter.size - 1]
                }
                until(presenter.presentation())
            }
        } finally {
            collecting.cancel()
        }
        presenter.presentation()
    }

/** Collects this paged flow until the presented list holds [count] items, then returns them. */
suspend fun <T : Any> Flow<PagingData<T>>.awaitItems(count: Int): List<T> = awaitPresented(wanted = "$count presented items") { it.items.size == count }.items

/**
 * Collects this paged flow until its first load fails, and returns that error. Use it over a RemoteMediator-backed list
 * whose first load is expected to fail.
 */
suspend fun <T : Any> Flow<PagingData<T>>.awaitRefreshFailure(): Throwable = (awaitPresented(wanted = "a failed refresh") { it.refresh is LoadState.Error }.refresh as LoadState.Error).error

private class CollectingPresenter<T : Any>(
    mainContext: CoroutineContext,
) : PagingDataPresenter<T>(mainContext) {
    override suspend fun presentPagingDataEvent(event: PagingDataEvent<T>) = Unit

    fun presentation() = PagedPresentation(snapshot().items, loadStateFlow.value?.refresh)

    /** The last observed state, for a timeout message: the wanted state, the presented items and the load states. */
    fun describe(wanted: String): String {
        val presented = presentation().items
        val states = loadStateFlow.value
        val firstIds = presented.take(MAX_LISTED_ITEMS).joinToString(prefix = "[", postfix = "]") { it.toString().take(MAX_ITEM_CHARS) }
        return "wanted: $wanted\n" +
            "presented: ${presented.size} items, first ${minOf(presented.size, MAX_LISTED_ITEMS)}: $firstIds\n" +
            "loadState: refresh=${states?.refresh}, append=${states?.append}, prepend=${states?.prepend}"
    }

    private companion object {
        const val MAX_LISTED_ITEMS = 5
        const val MAX_ITEM_CHARS = 80
    }
}
