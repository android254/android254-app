package ke.kotlinke.android254.core.data.support

import ke.kotlinke.android254.core.network.common.ItemsDto
import ke.kotlinke.android254.core.network.common.PageDto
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
    val getJobReplies = Replies<JobDto>("getJob")
    val getSavedJobsReplies = Replies<ItemsDto<String>>("getSavedJobs")
    val saveJobReplies = Replies<Unit>("saveJob")
    val unsaveJobReplies = Replies<Unit>("unsaveJob")

    override suspend fun searchJobs(
        query: String?,
        workMode: List<WorkMode>,
        topic: List<String>,
        featuredOnly: Boolean?,
        cursor: String?,
        limit: Int?,
    ): NetworkResult<PageDto<JobDto>> = searchJobsReplies.next()

    override suspend fun getJob(id: String): NetworkResult<JobDto> = getJobReplies.next()

    override suspend fun getSavedJobs(): NetworkResult<ItemsDto<String>> = getSavedJobsReplies.next()

    override suspend fun saveJob(id: String): NetworkResult<Unit> = saveJobReplies.next()

    override suspend fun unsaveJob(id: String): NetworkResult<Unit> = unsaveJobReplies.next()
}
