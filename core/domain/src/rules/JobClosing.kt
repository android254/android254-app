package ke.kotlinke.android254.core.domain.rules

import ke.kotlinke.android254.core.domain.community.Job
import ke.kotlinke.android254.core.domain.community.JobStatus
import kotlin.time.Instant

/**
 * Works out whether [job] still takes applications at [now]. A job is [JobStatus.Closed] when its own status is
 * closed, or when [now] is at or after its closing time. Otherwise it is [JobStatus.Open].
 *
 * @param job the job to check.
 * @param now the current instant.
 * @return [JobStatus.Closed] when the job is closed or past its closing time, otherwise [JobStatus.Open].
 */
fun jobStatus(
    job: Job,
    now: Instant,
): JobStatus {
    val closesAt = job.closesAt
    return when {
        job.status == JobStatus.Closed -> JobStatus.Closed
        closesAt != null && now >= closesAt -> JobStatus.Closed
        else -> JobStatus.Open
    }
}
