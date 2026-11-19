package ke.kotlinke.android254.feature.jobs.impl

import ke.kotlinke.android254.core.domain.repository.JobFilters
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Filters another screen asks the Job board to apply, such as a topic chosen elsewhere.
 * The board applies [pending] and then clears it.
 */
class JobBoardFilterRequests {
    val pending = MutableStateFlow<JobFilters?>(null)
}
