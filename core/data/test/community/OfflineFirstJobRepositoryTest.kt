package ke.kotlinke.android254.core.data.community

import ke.kotlinke.android254.core.data.support.DirectTransactionRunner
import ke.kotlinke.android254.core.data.support.FakeJobsApi
import ke.kotlinke.android254.core.data.support.RobolectricTests
import ke.kotlinke.android254.core.data.support.inMemoryDatabase
import ke.kotlinke.android254.core.domain.community.JobPlacement
import ke.kotlinke.android254.core.domain.community.JobStatus
import ke.kotlinke.android254.core.domain.community.WorkMode
import ke.kotlinke.android254.core.domain.events.Sponsor
import ke.kotlinke.android254.core.domain.ids.JobId
import ke.kotlinke.android254.core.domain.ids.SponsorId
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.local.community.JobEntity
import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.network.community.JobDto
import ke.kotlinke.android254.core.network.community.JobPlacementDto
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
import kotlin.time.Instant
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
    fun aGuestsRefreshReturnsSuccess() =
        runTest {
            jobsApi.getSavedJobsReplies.enqueue(NetworkResult.Failure(NetworkError.Unauthorized))

            val result = repository.refresh()

            assertEquals(DomainResult.Success(Unit), result)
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
    )

    private fun jobDto(
        id: String,
        title: String = "Android engineer",
        featuredBy: SponsorDto? = null,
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
        topicIds = emptyList(),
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
