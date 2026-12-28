package ke.kotlinke.android254.core.data.support

import ke.kotlinke.android254.core.network.common.ItemsDto
import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.community.EmploymentType
import ke.kotlinke.android254.core.network.community.JobDto
import ke.kotlinke.android254.core.network.community.JobsApi
import ke.kotlinke.android254.core.network.community.WorkMode
import ke.kotlinke.android254.core.network.result.NetworkResult

/**
 * A hand-written [JobsApi] for tests. Each function answers from its own queue of replies, in the order they were
 * queued, and a call with an empty queue fails the test.
 */
class FakeJobsApi : JobsApi {
    val searchJobsReplies = Replies<PageDto<JobDto>>("searchJobs")

    /** Every search request received, in call order, so a test can check what was asked for. */
    val searchJobsRequests = mutableListOf<SearchJobsRequest>()
    val getJobReplies = Replies<JobDto>("getJob")
    val getSavedJobsReplies = Replies<ItemsDto<String>>("getSavedJobs")
    val saveJobReplies = Replies<Unit>("saveJob")
    val unsaveJobReplies = Replies<Unit>("unsaveJob")

    override suspend fun searchJobs(
        query: String?,
        workMode: List<WorkMode>,
        employmentType: List<EmploymentType>,
        topic: List<String>,
        featuredOnly: Boolean?,
        cursor: String?,
        limit: Int?,
    ): NetworkResult<PageDto<JobDto>> {
        searchJobsRequests += SearchJobsRequest(query, workMode, employmentType, topic, featuredOnly, cursor, limit)
        return searchJobsReplies.next()
    }

    override suspend fun getJob(id: String): NetworkResult<JobDto> = getJobReplies.next()

    override suspend fun getSavedJobs(): NetworkResult<ItemsDto<String>> = getSavedJobsReplies.next()

    override suspend fun saveJob(id: String): NetworkResult<Unit> = saveJobReplies.next()

    override suspend fun unsaveJob(id: String): NetworkResult<Unit> = unsaveJobReplies.next()
}

/** The arguments of one [FakeJobsApi.searchJobs] call. */
data class SearchJobsRequest(
    val query: String?,
    val workMode: List<WorkMode>,
    val employmentType: List<EmploymentType>,
    val topic: List<String>,
    val featuredOnly: Boolean?,
    val cursor: String?,
    val limit: Int?,
)
