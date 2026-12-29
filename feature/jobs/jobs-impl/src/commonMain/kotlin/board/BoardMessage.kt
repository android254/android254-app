package ke.kotlinke.android254.feature.jobs.impl.board

import androidx.paging.LoadState
import ke.kotlinke.android254.core.domain.community.EmploymentType
import ke.kotlinke.android254.core.domain.repository.JobFilters
import ke.kotlinke.android254.core.domain.result.isNetworkFailure

/** What replaces the job list when it has nothing to show. */
sealed interface BoardMessage {
    /** The first page is loading. */
    data object Loading : BoardMessage

    /** No job matches the search and filters. [title] says which copy to show. */
    data class NoResults(
        val title: NoResultsTitle,
    ) : BoardMessage

    /** The list failed to load while the device is online. [unreachable] says whether the server couldn't be reached. */
    data class Error(
        val unreachable: Boolean,
    ) : BoardMessage

    /** The list can't load because the device is offline. */
    data object Offline : BoardMessage
}

/** Which No results title applies. The Route turns it into text. */
sealed interface NoResultsTitle {
    /** "No <type> roles match “<query>”", when exactly one employment type is selected. */
    data class TypeAndQuery(
        val type: EmploymentType,
        val query: String,
    ) : NoResultsTitle

    /** "No roles match “<query>”". */
    data class Query(
        val query: String,
    ) : NoResultsTitle

    /** "No roles match these filters". */
    data object Filters : NoResultsTitle
}

/**
 * What the board shows in place of its list, or null when the list itself should show.
 *
 * @param refresh the load state of the list's first page.
 * @param itemCount how many jobs the list holds. Any job means the list shows.
 * @param query the search text.
 * @param filters the applied filters.
 * @param offline whether the device is offline.
 */
fun boardMessage(
    refresh: LoadState,
    itemCount: Int,
    query: String,
    filters: JobFilters,
    offline: Boolean,
): BoardMessage? {
    if (itemCount > 0) {
        return null
    }
    return when (refresh) {
        is LoadState.Loading -> {
            BoardMessage.Loading
        }

        is LoadState.Error -> {
            if (offline) {
                BoardMessage.Offline
            } else {
                BoardMessage.Error(unreachable = refresh.error.isNetworkFailure())
            }
        }

        is LoadState.NotLoading -> {
            BoardMessage.NoResults(noResultsTitle(query.trim(), filters))
        }
    }
}

private fun noResultsTitle(
    query: String,
    filters: JobFilters,
): NoResultsTitle =
    when {
        query.isEmpty() -> NoResultsTitle.Filters
        filters.employmentTypes.size == 1 -> NoResultsTitle.TypeAndQuery(filters.employmentTypes.single(), query)
        else -> NoResultsTitle.Query(query)
    }
