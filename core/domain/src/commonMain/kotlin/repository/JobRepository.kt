package ke.kotlinke.android254.core.domain.repository

import androidx.paging.PagingData
import ke.kotlinke.android254.core.domain.community.EmploymentType
import ke.kotlinke.android254.core.domain.community.Job
import ke.kotlinke.android254.core.domain.community.WorkMode
import ke.kotlinke.android254.core.domain.ids.JobId
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.result.DomainResult
import kotlinx.coroutines.flow.Flow

/**
 * The narrowing applied to a job search. An empty set or `false` leaves that dimension unfiltered.
 *
 * @property workModes the work modes to include; a job matches when its work mode is in the set.
 * @property employmentTypes the employment types to include; a job matches when its type is in the set.
 * @property topics the topics to include; a job matches when it has at least one of them.
 * @property featuredOnly when true, only featured jobs match.
 */
data class JobFilters(
    val workModes: Set<WorkMode> = emptySet(),
    val employmentTypes: Set<EmploymentType> = emptySet(),
    val topics: Set<TopicId> = emptySet(),
    val featuredOnly: Boolean = false,
)

/**
 * Reads job postings and the viewer's saved jobs. Reads come from the local cache first, then refresh from the backend.
 */
interface JobRepository {
    /**
     * Open and closed job postings that match the search and filters, one page at a time.
     *
     * Emits: pages come from the network, and each loaded job is stored in the local cache (see architecture.md,
     * "Search reads from the network"). More pages load as the list is read. Failures arrive as `LoadState.Error`
     * holding a `DomainException`. [refresh] updates the cache. Featured first, then newest `postedAt` first.
     *
     * Guest: allowed (public).
     *
     * @param query free text matched against titles and companies; blank means no text search.
     * @param filters the work modes, employment types, topics and featured flag to narrow the list by.
     */
    fun observeJobs(
        query: String,
        filters: JobFilters,
    ): Flow<PagingData<Job>>

    /**
     * The total number of jobs that match the search and filters.
     *
     * Emits: the total number of jobs matching the search, or null while it is unknown or when it can't be read. Never
     * fails.
     *
     * Guest: allowed (public).
     *
     * @param query free text matched against titles and companies; blank means no text search.
     * @param filters the work modes, employment types, topics and featured flag to narrow the count by.
     */
    fun observeJobCount(
        query: String,
        filters: JobFilters,
    ): Flow<Int?>

    /**
     * One job posting.
     *
     * Emits: the cached job first when there is one, then the fresh job. Emits `Failure(NotFound)` when no job has the
     * given [id], and `Failure(Network)` when the backend cannot be reached and nothing is cached.
     *
     * Guest: allowed (public).
     *
     * @param id the job to read.
     */
    fun observeJob(id: JobId): Flow<DomainResult<Job>>

    /**
     * The IDs of the jobs the viewer has saved.
     *
     * Emits: the cached IDs first when there is one, then the fresh IDs. Emits an empty list when nothing is saved.
     * Never fails; a failed read keeps the cached IDs. Unordered.
     *
     * Guest: emits an empty list; the flow cannot carry `Unauthorized`.
     */
    fun observeSavedJobIds(): Flow<List<JobId>>

    /**
     * Saves or unsaves a job for the viewer.
     *
     * Returns: `Success(Unit)` once the backend has recorded the change. `Failure` with `NotFound` (the job),
     * `Unauthorized` (nobody signed in) or `Network`.
     *
     * Guest: `Failure(Unauthorized)`.
     *
     * @param id the job to save or unsave.
     * @param saved true to save the job, false to unsave it.
     */
    suspend fun setSaved(
        id: JobId,
        saved: Boolean,
    ): DomainResult<Unit>

    /**
     * Fetches job postings and the viewer's saved IDs from the backend and updates the caches that the observe
     * functions read.
     *
     * Returns: `Success(Unit)` when the caches are up to date. `Failure` with `Network`, `Unauthorized` or `Unknown`.
     *
     * Guest: allowed; it refreshes the public postings.
     */
    suspend fun refresh(): DomainResult<Unit>
}
