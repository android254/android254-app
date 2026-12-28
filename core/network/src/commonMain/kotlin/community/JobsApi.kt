package ke.kotlinke.android254.core.network.community

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.put
import ke.kotlinke.android254.core.network.common.ItemsDto
import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.common.page
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.result.safeRequest

/**
 * The job endpoints of `docs/api/contract.md` → Community → Jobs. [searchJobs], [getJob] are public. The saved-job
 * endpoints need a bearer token.
 */
interface JobsApi {
    /**
     * `GET /v1/jobs?q=&workMode=&employmentType=&topic=&featuredOnly=&cursor=&limit=`: jobs matching the filters, Featured first, then
     * newest first.
     *
     * Filters that are null or empty are left out of the query. Each value of [workMode], [employmentType] and [topic] is sent as its
     * own repeated parameter.
     *
     * @param query the search text, or null for no text filter.
     * @param workMode the work modes to include, or empty for all.
     * @param employmentType the employment types to include, or empty for all.
     * @param topic the topic IDs to include, or empty for all.
     * @param featuredOnly true to return only featured jobs, or null to leave the filter out.
     * @param cursor the `nextCursor` from the previous page, or null for the first page.
     * @param limit the page size, or null for the backend default.
     */
    suspend fun searchJobs(
        query: String?,
        workMode: List<WorkMode> = emptyList(),
        employmentType: List<EmploymentType> = emptyList(),
        topic: List<String> = emptyList(),
        featuredOnly: Boolean?,
        cursor: String?,
        limit: Int?,
    ): NetworkResult<PageDto<JobDto>>

    /**
     * `GET /v1/jobs/{id}`: one job.
     *
     * @param id the job's ID.
     */
    suspend fun getJob(id: String): NetworkResult<JobDto>

    /** `GET /v1/me/saved-jobs`: the IDs of the jobs the signed-in member saved, unordered. */
    suspend fun getSavedJobs(): NetworkResult<ItemsDto<String>>

    /**
     * `PUT /v1/me/saved-jobs/{id}`: saves a job.
     *
     * @param id the job to save.
     */
    suspend fun saveJob(id: String): NetworkResult<Unit>

    /**
     * `DELETE /v1/me/saved-jobs/{id}`: removes a job from the saved list.
     *
     * @param id the job to unsave.
     */
    suspend fun unsaveJob(id: String): NetworkResult<Unit>
}

/** The Ktor-backed [JobsApi]. Paths resolve under `/v1/` through the client's default request. */
internal class KtorJobsApi(
    private val client: HttpClient,
) : JobsApi {
    override suspend fun searchJobs(
        query: String?,
        workMode: List<WorkMode>,
        employmentType: List<EmploymentType>,
        topic: List<String>,
        featuredOnly: Boolean?,
        cursor: String?,
        limit: Int?,
    ): NetworkResult<PageDto<JobDto>> =
        safeRequest(
            block = {
                client.get("jobs") {
                    query?.let { parameter("q", it) }
                    workMode.forEach { parameter("workMode", it.name) }
                    employmentType.forEach { parameter("employmentType", it.name) }
                    topic.forEach { parameter("topic", it) }
                    featuredOnly?.let { parameter("featuredOnly", it.toString()) }
                    page(cursor, limit)
                }
            },
            decode = { response -> response.body<PageDto<JobDto>>() },
        )

    override suspend fun getJob(id: String): NetworkResult<JobDto> =
        safeRequest(
            block = { client.get("jobs/$id") },
            decode = { response -> response.body<JobDto>() },
        )

    override suspend fun getSavedJobs(): NetworkResult<ItemsDto<String>> =
        safeRequest(
            block = { client.get("me/saved-jobs") },
            decode = { response -> response.body<ItemsDto<String>>() },
        )

    override suspend fun saveJob(id: String): NetworkResult<Unit> =
        safeRequest(
            block = { client.put("me/saved-jobs/$id") },
        )

    override suspend fun unsaveJob(id: String): NetworkResult<Unit> =
        safeRequest(
            block = { client.delete("me/saved-jobs/$id") },
        )
}
