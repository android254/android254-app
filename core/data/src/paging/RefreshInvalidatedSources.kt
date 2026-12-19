package ke.kotlinke.android254.core.data.paging

import androidx.paging.PagingSource
import kotlin.concurrent.Volatile

/**
 * Hands a Pager its paging sources and invalidates the newest one when a mediator has stored rows.
 *
 * Room's paging source watches its tables from a coroutine it launches when it is created, and ignores changes seen before its
 * first load finishes. A page that commits while the source is still starting can therefore go unnoticed. A missed REFRESH
 * leaves the list empty, and a missed APPEND leaves its page out. Invalidating after every commit makes Pager read the
 * source again, so it always shows the stored rows. The extra reload is harmless when Room has also invalidated the source.
 *
 * Make one per Pager. Pass [newSource] as the `pagingSourceFactory` and [invalidate] as the mediator's `onStored`.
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
