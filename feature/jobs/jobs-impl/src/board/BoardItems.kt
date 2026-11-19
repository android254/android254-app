package ke.kotlinke.android254.feature.jobs.impl.board

import ke.kotlinke.android254.core.domain.community.Job
import ke.kotlinke.android254.core.domain.community.JobPlacement
import ke.kotlinke.android254.core.domain.ids.JobId

/** The index of the job after which the board shows the promo card. */
const val PROMO_AFTER_INDEX = 2

/**
 * The ids of the jobs that carry the featured label: the first [max] featured jobs in [jobs]. Later featured jobs
 * show as ordinary cards.
 */
fun featuredJobIds(
    jobs: List<Job>,
    max: Int = 2,
): Set<JobId> =
    jobs
        .filter { it.placement is JobPlacement.Featured }
        .take(max)
        .map { it.id }
        .toSet()

/** Whether the promo card follows the job at [index]. */
fun shouldShowPromoAfter(index: Int): Boolean = index == PROMO_AFTER_INDEX
