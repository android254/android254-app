package ke.kotlinke.android254.core.data.paging

import androidx.paging.PagingSource
import kotlin.concurrent.Volatile

/**
 * Hands a Pager its paging sources and invalidates the newest one when a mediator REFRESH has stored its rows.
 *
 * Room's paging source watches its tables from a coroutine it launches when it is created, and ignores changes seen before its
 * first load finishes. A REFRESH that commits while the source is still starting, such as a fast response while
 * the first read of an empty cache is running, can therefore go unnoticed, and the list stays empty. Invalidating after the
 * commit makes Pager read the source again, so it always shows the stored rows. The extra reload is harmless when Room
 * has also invalidated the source.
 *
 * Make one per Pager. Pass [newSource] as the `pagingSourceFactory` and [invalidate] as the mediator's `onRefreshStored`.
 *
 * @param create creates a fresh paging source over the cache, as `pagingSourceFactory` does.
 */
internal class RefreshInvalidatedSources<V : Any>(
    private val create: () -> PagingSource<Int, V>,
) {
    @Volatile
    private var latest: PagingSource<Int, V>? = null

    /** Creates a paging source and remembers it as the one to invalidate. */
    fun newSource(): PagingSource<Int, V> = create().also { latest = it }

    /** Invalidates the newest source, if one exists. A source created later reads the stored rows anyway. */
    fun invalidate() {
        latest?.invalidate()
    }
}
