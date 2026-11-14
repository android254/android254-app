package ke.kotlinke.android254.core.data.support

import androidx.paging.LoadState

/** What a paged list shows at one moment: its [items] and the state of its first load, [refresh]. */
data class PagedPresentation<T : Any>(
    val items: List<T>,
    val refresh: LoadState?,
)
