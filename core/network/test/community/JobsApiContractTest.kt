package ke.kotlinke.android254.core.network.community

import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpStatusCode
import ke.kotlinke.android254.core.network.common.ItemsDto
import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.events.SponsorDto
import ke.kotlinke.android254.core.network.fixtures.JOBS_PAGE_JSON
import ke.kotlinke.android254.core.network.fixtures.JOB_JSON
import ke.kotlinke.android254.core.network.fixtures.JOB_STANDARD_JSON
import ke.kotlinke.android254.core.network.fixtures.SAVED_JOBS_JSON
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.support.mockClient
import ke.kotlinke.android254.core.network.support.respondJson
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class JobsApiContractTest {
    private val expectedJob =
        JobDto(
            id = "job_12",
            title = "Android engineer",
            company = "Kasha Health",
            companyLogoUrl = null,
            location = "Nairobi",
            workMode = WorkMode.HYBRID,
            placement =
                JobPlacementDto.Featured(
                    sponsor =
                        SponsorDto(
                            id = "spn_kasha",
                            name = "Kasha Health",
                            logoUrl = "https://cdn.example.com/kasha.png",
                            websiteUrl = null,
                            description = null,
                        ),
                ),
            salaryRange =
                SalaryRangeDto(
                    min = MoneyDto(amountCents = 15_000_000L, currency = "KES"),
                    max = MoneyDto(amountCents = 25_000_000L, currency = "KES"),
                ),
            status = JobStatus.OPEN,
            postedAt = Instant.parse("2027-01-05T08:00:00Z"),
            closesAt = null,
            applyUrl = "https://kasha.example.com/careers/android",
            description = "Build the Kasha patient app in Compose.",
            topicIds = listOf("top_compose"),
            employmentType = EmploymentType.FULL_TIME,
            seniority = Seniority.SENIOR,
            responsibilities =
                listOf(
                    JobResponsibilityDto("Own the Android app", "Ship the patient app in Compose."),
                    JobResponsibilityDto("Review pull requests", null),
                ),
            companyAbout = "Kasha Health builds software for clinics.",
        )

    @Test
    fun `search sends the set filters and paging and decodes nextCursor`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorJobsApi(
                    mockClient { request ->
                        sent += request
                        respondJson(JOBS_PAGE_JSON)
                    },
                )

            val result =
                api.searchJobs(
                    query = "android",
                    featuredOnly = true,
                    cursor = "cur_1",
                    limit = 20,
                )

            assertEquals(NetworkResult.Success(PageDto(listOf(expectedJob), nextCursor = "cur_2", totalCount = 42)), result)
            val request = sent.single()
            assertEquals("GET", request.method.value)
            assertEquals("/v1/jobs", request.url.encodedPath)
            assertEquals("android", request.url.parameters["q"])
            assertEquals("true", request.url.parameters["featuredOnly"])
            assertEquals("cur_1", request.url.parameters["cursor"])
            assertEquals("20", request.url.parameters["limit"])
        }

    @Test
    fun `search leaves out null and empty filters`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorJobsApi(
                    mockClient { request ->
                        sent += request
                        respondJson("""{"items":[],"nextCursor":null}""")
                    },
                )

            api.searchJobs(query = null, featuredOnly = null, cursor = null, limit = null)

            val parameters = sent.single().url.parameters
            assertNull(parameters["q"])
            assertNull(parameters["featuredOnly"])
            assertNull(parameters["cursor"])
            assertNull(parameters["limit"])
            assertEquals(emptyList(), parameters.getAll("workMode").orEmpty())
            assertEquals(emptyList(), parameters.getAll("employmentType").orEmpty())
            assertEquals(emptyList(), parameters.getAll("topic").orEmpty())
        }

    @Test
    fun `search repeats workMode and topic once per value`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorJobsApi(
                    mockClient { request ->
                        sent += request
                        respondJson(JOBS_PAGE_JSON)
                    },
                )

            api.searchJobs(
                query = null,
                workMode = listOf(WorkMode.REMOTE, WorkMode.HYBRID),
                topic = listOf("top_compose", "top_kmp"),
                featuredOnly = null,
                cursor = null,
                limit = null,
            )

            val parameters = sent.single().url.parameters
            assertEquals(listOf("REMOTE", "HYBRID"), parameters.getAll("workMode"))
            assertEquals(listOf("top_compose", "top_kmp"), parameters.getAll("topic"))
            assertNull(parameters["q"])
        }

    @Test
    fun `search repeats employmentType once per value`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorJobsApi(
                    mockClient { request ->
                        sent += request
                        respondJson(JOBS_PAGE_JSON)
                    },
                )

            api.searchJobs(
                query = null,
                employmentType = listOf(EmploymentType.CONTRACT, EmploymentType.INTERNSHIP),
                featuredOnly = null,
                cursor = null,
                limit = null,
            )

            assertEquals(
                listOf("CONTRACT", "INTERNSHIP"),
                sent
                    .single()
                    .url.parameters
                    .getAll("employmentType"),
            )
        }

    @Test
    fun `GET job decodes the standard job's null seniority and empty responsibilities`() =
        runTest {
            val api = KtorJobsApi(mockClient { respondJson(JOB_STANDARD_JSON) })

            val job = (api.getJob("job_13") as NetworkResult.Success).value

            assertEquals(EmploymentType.CONTRACT, job.employmentType)
            assertNull(job.seniority)
            assertEquals(emptyList(), job.responsibilities)
            assertNull(job.companyAbout)
        }

    @Test
    fun `GET job by ID decodes the featured job with its salary range`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorJobsApi(
                    mockClient { request ->
                        sent += request
                        respondJson(JOB_JSON)
                    },
                )

            val result = api.getJob("job_12")

            assertEquals(NetworkResult.Success(expectedJob), result)
            val request = sent.single()
            assertEquals("GET", request.method.value)
            assertEquals("/v1/jobs/job_12", request.url.encodedPath)
        }

    @Test
    fun `GET job decodes the featured placement's sponsor id and name`() =
        runTest {
            val api = KtorJobsApi(mockClient { respondJson(JOB_JSON) })

            val job = (api.getJob("job_12") as NetworkResult.Success).value

            val sponsor = (job.placement as JobPlacementDto.Featured).sponsor
            assertEquals("spn_kasha", sponsor.id)
            assertEquals("Kasha Health", sponsor.name)
        }

    @Test
    fun `GET job decodes a standard job with no salary range, no logo and a closing time`() =
        runTest {
            val api = KtorJobsApi(mockClient { respondJson(JOB_STANDARD_JSON) })

            val result = api.getJob("job_13")

            val job = (result as NetworkResult.Success).value
            assertEquals(JobPlacementDto.Standard, job.placement)
            assertNull(job.salaryRange)
            assertNull(job.companyLogoUrl)
            assertEquals(Instant.parse("2027-01-30T17:00:00Z"), job.closesAt)
            assertEquals(JobStatus.CLOSED, job.status)
            assertEquals(WorkMode.REMOTE, job.workMode)
        }

    @Test
    fun `GET job for an unknown ID gives NotFound`() =
        runTest {
            val api =
                KtorJobsApi(
                    mockClient {
                        respondJson("""{"code":"NOT_FOUND"}""", HttpStatusCode.NotFound)
                    },
                )

            assertEquals(NetworkResult.Failure(NetworkError.NotFound), api.getJob("job_missing"))
        }

    @Test
    fun `GET saved jobs decodes the job IDs`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorJobsApi(
                    mockClient { request ->
                        sent += request
                        respondJson(SAVED_JOBS_JSON)
                    },
                )

            val result = api.getSavedJobs()

            assertEquals(NetworkResult.Success(ItemsDto(listOf("job_12"))), result)
            val request = sent.single()
            assertEquals("GET", request.method.value)
            assertEquals("/v1/me/saved-jobs", request.url.encodedPath)
        }

    @Test
    fun `PUT saved job gives Success Unit on a 204`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorJobsApi(
                    mockClient { request ->
                        sent += request
                        respondJson("", HttpStatusCode.NoContent)
                    },
                )

            val result = api.saveJob("job_12")

            assertEquals(NetworkResult.Success(Unit), result)
            val request = sent.single()
            assertEquals("PUT", request.method.value)
            assertEquals("/v1/me/saved-jobs/job_12", request.url.encodedPath)
        }

    @Test
    fun `DELETE saved job gives Success Unit on a 204`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorJobsApi(
                    mockClient { request ->
                        sent += request
                        respondJson("", HttpStatusCode.NoContent)
                    },
                )

            val result = api.unsaveJob("job_12")

            assertEquals(NetworkResult.Success(Unit), result)
            val request = sent.single()
            assertEquals("DELETE", request.method.value)
            assertEquals("/v1/me/saved-jobs/job_12", request.url.encodedPath)
        }
}
