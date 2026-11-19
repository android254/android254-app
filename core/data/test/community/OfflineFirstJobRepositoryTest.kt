package ke.kotlinke.android254.core.data.community

import androidx.paging.testing.asSnapshot
import ke.kotlinke.android254.core.data.support.DirectTransactionRunner
import ke.kotlinke.android254.core.data.support.FakeJobsApi
import ke.kotlinke.android254.core.data.support.RobolectricTests
import ke.kotlinke.android254.core.data.support.SearchJobsRequest
import ke.kotlinke.android254.core.data.support.inMemoryDatabase
import ke.kotlinke.android254.core.domain.community.EmploymentType
import ke.kotlinke.android254.core.domain.community.JobPlacement
import ke.kotlinke.android254.core.domain.community.JobStatus
import ke.kotlinke.android254.core.domain.community.WorkMode
import ke.kotlinke.android254.core.domain.events.Sponsor
import ke.kotlinke.android254.core.domain.ids.JobId
import ke.kotlinke.android254.core.domain.ids.SponsorId
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.repository.JobFilters
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainException
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.local.community.JobEntity
import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.network.common.ItemsDto
import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.community.JobDto
import ke.kotlinke.android254.core.network.community.JobPlacementDto
import ke.kotlinke.android254.core.network.community.JobResponsibilityDto
import ke.kotlinke.android254.core.network.community.MoneyDto
import ke.kotlinke.android254.core.network.community.SalaryRangeDto
import ke.kotlinke.android254.core.network.events.SponsorDto
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Instant
import ke.kotlinke.android254.core.network.community.EmploymentType as EmploymentTypeDto
import ke.kotlinke.android254.core.network.community.JobStatus as JobStatusDto
import ke.kotlinke.android254.core.network.community.WorkMode as WorkModeDto

class OfflineFirstJobRepositoryTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private val jobsApi = FakeJobsApi()
    private val repository =
        OfflineFirstJobRepository(
            jobsApi = jobsApi,
            jobDao = database.jobDao(),
            eventDao = database.eventDao(),
            chapterTopicDao = database.chapterTopicDao(),
            transactionRunner = DirectTransactionRunner,
        )

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun aFeaturedJobRoundTripsWithItsSponsorName() =
        runTest {
            jobsApi.getJobReplies.enqueue(NetworkResult.Success(jobDto(id = "job_1", featuredBy = sponsorDto("spn_acme", "Acme"))))

            val job = (repository.observeJob(JobId("job_1")).first() as DomainResult.Success).value

            assertEquals(JobPlacement.Featured(Sponsor(SponsorId("spn_acme"), "Acme", LOGO, null, null)), job.placement)
        }

    @Test
    fun observeJobEmitsTheCachedJobThenTheFreshOne() =
        runTest {
            database.jobDao().upsertJobs(listOf(jobEntity(id = "job_1", title = "Old title")), emptyList())
            jobsApi.getJobReplies.enqueue(NetworkResult.Success(jobDto(id = "job_1", title = "New title")))

            val emitted = repository.observeJob(JobId("job_1")).take(2).toList()

            assertEquals(
                listOf("Old title", "New title"),
                emitted.map { (it as DomainResult.Success).value.title },
            )
        }

    @Test
    fun notFoundWithNoCacheGivesNotFound() =
        runTest {
            jobsApi.getJobReplies.enqueue(NetworkResult.Failure(NetworkError.NotFound))

            val result = repository.observeJob(JobId("job_missing")).first()

            assertEquals(DomainResult.Failure(DomainError.NotFound), result)
        }

    @Test
    fun setSavedTrueThenObserveSavedJobIdsContainsIt() =
        runTest {
            jobsApi.saveJobReplies.enqueue(NetworkResult.Success(Unit))
            jobsApi.getSavedJobsReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            val result = repository.setSaved(JobId("job_1"), saved = true)
            val saved = repository.observeSavedJobIds().first { JobId("job_1") in it }

            assertEquals(DomainResult.Success(Unit), result)
            assertEquals(listOf(JobId("job_1")), saved)
        }

    @Test
    fun setSavedWithAnUnreachableServerReturnsNetworkAndLeavesTheSetUnchanged() =
        runTest {
            repeat(3) { jobsApi.saveJobReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable)) }
            jobsApi.getSavedJobsReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            val result = repository.setSaved(JobId("job_1"), saved = true)
            val saved = repository.observeSavedJobIds().first()

            assertEquals(DomainResult.Failure(DomainError.Network), result)
            assertEquals(emptyList(), saved)
        }

    @Test
    fun aGuestsRefreshStoresThePublicPostingsAndReturnsSuccess() =
        runTest {
            jobsApi.searchJobsReplies.enqueue(
                NetworkResult.Success(PageDto(items = listOf(jobDto(id = "job_1")), nextCursor = null)),
            )
            jobsApi.getSavedJobsReplies.enqueue(NetworkResult.Failure(NetworkError.Unauthorized))

            val result = repository.refresh()

            assertEquals(DomainResult.Success(Unit), result)
            assertEquals(
                "Android engineer",
                database
                    .jobDao()
                    .observeJob("job_1")
                    .first()
                    ?.job
                    ?.title,
            )
        }

    @Test
    fun refreshStoresTheFirstPageWithItsTopicsAndSponsors() =
        runTest {
            jobsApi.searchJobsReplies.enqueue(
                NetworkResult.Success(
                    PageDto(
                        items =
                            listOf(
                                jobDto(
                                    id = "job_1",
                                    featuredBy = sponsorDto("spn_acme", "Acme"),
                                    topicIds = listOf("top_kotlin", "top_compose"),
                                ),
                            ),
                        nextCursor = "page-2",
                    ),
                ),
            )
            jobsApi.getSavedJobsReplies.enqueue(NetworkResult.Success(ItemsDto(items = emptyList())))

            val result = repository.refresh()

            val row = database.jobDao().observeJob("job_1").first()
            assertEquals(DomainResult.Success(Unit), result)
            assertEquals(listOf("top_kotlin", "top_compose"), row?.topicIds)
            assertEquals("spn_acme", row?.job?.sponsorId)
            assertEquals("Acme", database.eventDao().sponsorById("spn_acme")?.name)
        }

    @Test
    fun refreshWithAnUnreachableServerReturnsNetwork() =
        runTest {
            repeat(3) { jobsApi.searchJobsReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable)) }

            val result = repository.refresh()

            assertEquals(DomainResult.Failure(DomainError.Network), result)
        }

    @Test
    fun observeJobsAsksForTheQueryAndFiltersItWasGiven() =
        runTest {
            jobsApi.searchJobsReplies.enqueue(NetworkResult.Success(PageDto(items = emptyList(), nextCursor = null)))

            repository
                .observeJobs(
                    query = "kotlin",
                    filters =
                        JobFilters(
                            workModes = setOf(WorkMode.Remote),
                            employmentTypes = setOf(EmploymentType.Contract),
                            topics = setOf(TopicId("top_kotlin")),
                            featuredOnly = true,
                        ),
                ).asSnapshot()

            assertEquals(
                SearchJobsRequest(
                    query = "kotlin",
                    workMode = listOf(WorkModeDto.REMOTE),
                    employmentType = listOf(EmploymentTypeDto.CONTRACT),
                    topic = listOf("top_kotlin"),
                    featuredOnly = true,
                    cursor = null,
                    limit = null,
                ),
                jobsApi.searchJobsRequests.single().copy(limit = null),
            )
        }

    @Test
    fun observeJobCountEmitsTheTotalCountOfTheFirstPage() =
        runTest {
            jobsApi.searchJobsReplies.enqueue(
                NetworkResult.Success(PageDto(items = listOf(jobDto(id = "job_1")), nextCursor = "page-2", totalCount = 42)),
            )

            val count =
                repository
                    .observeJobCount(query = "kotlin", filters = JobFilters(employmentTypes = setOf(EmploymentType.Internship)))
                    .first()

            assertEquals(42, count)
            val request = jobsApi.searchJobsRequests.single()
            assertEquals("kotlin", request.query)
            assertEquals(listOf(EmploymentTypeDto.INTERNSHIP), request.employmentType)
            assertEquals(null, request.cursor)
        }

    @Test
    fun observeJobCountEmitsNullWhenTheServerIsUnreachable() =
        runTest {
            jobsApi.searchJobsReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            assertEquals(null, repository.observeJobCount(query = "", filters = JobFilters()).first())
        }

    @Test
    fun observeJobsReturnsTwoPagesInTheServersOrder() =
        runTest {
            jobsApi.searchJobsReplies.enqueue(
                NetworkResult.Success(PageDto(items = listOf(jobDto(id = "job_2")), nextCursor = "page-2")),
            )
            jobsApi.searchJobsReplies.enqueue(
                NetworkResult.Success(PageDto(items = listOf(jobDto(id = "job_1")), nextCursor = null)),
            )

            val ids = repository.observeJobs(query = "", filters = JobFilters()).asSnapshot().map { it.id.value }

            assertEquals(listOf("job_2", "job_1"), ids)
        }

    @Test
    fun aLoadedJobIsReadableThroughObserveJobAfterwards() =
        runTest {
            jobsApi.searchJobsReplies.enqueue(
                NetworkResult.Success(PageDto(items = listOf(jobDto(id = "job_1")), nextCursor = null)),
            )
            jobsApi.getJobReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            repository.observeJobs(query = "", filters = JobFilters()).asSnapshot()
            val result = repository.observeJob(JobId("job_1")).first()

            assertEquals("Android engineer", (result as DomainResult.Success).value.title)
        }

    @Test
    fun anUnreachableServerIsALoadErrorHoldingNetwork() =
        runTest {
            jobsApi.searchJobsReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            val failure = assertFailsWith<DomainException> { repository.observeJobs(query = "", filters = JobFilters()).asSnapshot() }

            assertEquals(DomainError.Network, failure.error)
        }

    private fun jobEntity(
        id: String,
        title: String,
    ) = JobEntity(
        id = id,
        title = title,
        company = "Acme",
        companyLogoUrl = null,
        location = "Nairobi",
        workMode = WorkMode.Remote.name,
        placement = "STANDARD",
        sponsorId = null,
        salaryMinCents = null,
        salaryMaxCents = null,
        salaryCurrency = null,
        status = JobStatus.Open.name,
        postedAt = POSTED_AT,
        closesAt = null,
        applyUrl = "https://jobs.example.com/apply",
        description = "Build Android features.",
        employmentType = EmploymentType.FullTime.name,
        seniority = null,
        responsibilities = "[]",
        companyAbout = null,
    )

    private fun jobDto(
        id: String,
        title: String = "Android engineer",
        featuredBy: SponsorDto? = null,
        topicIds: List<String> = emptyList(),
    ) = JobDto(
        id = id,
        title = title,
        company = "Acme",
        companyLogoUrl = null,
        location = "Nairobi",
        workMode = WorkModeDto.REMOTE,
        placement = featuredBy?.let { JobPlacementDto.Featured(it) } ?: JobPlacementDto.Standard,
        salaryRange =
            if (featuredBy != null) {
                SalaryRangeDto(MoneyDto(150_000_00, "KES"), MoneyDto(200_000_00, "KES"))
            } else {
                null
            },
        status = JobStatusDto.OPEN,
        postedAt = POSTED_AT,
        closesAt = null,
        applyUrl = "https://jobs.example.com/apply",
        description = "Build Android features.",
        topicIds = topicIds,
        employmentType = EmploymentTypeDto.FULL_TIME,
        seniority = null,
        responsibilities = emptyList(),
        companyAbout = null,
    )

    private fun sponsorDto(
        id: String,
        name: String,
    ) = SponsorDto(id = id, name = name, logoUrl = LOGO, websiteUrl = null, description = null)

    private companion object {
        val POSTED_AT: Instant = Instant.parse("2026-11-01T09:00:00Z")
        const val LOGO = "https://img.example.com/logo.png"
    }
}
