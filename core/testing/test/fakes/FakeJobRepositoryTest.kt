package ke.kotlinke.android254.core.testing.fakes

import androidx.paging.testing.asSnapshot
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.community.EmploymentType
import ke.kotlinke.android254.core.domain.community.Seniority
import ke.kotlinke.android254.core.domain.community.WorkMode
import ke.kotlinke.android254.core.domain.repository.JobFilters
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class FakeJobRepositoryTest {
    @Test
    fun `a query matching one job's company gives exactly that job`() =
        runTest {
            val repository = FakeJobRepository(FakeSession())

            val jobs = repository.observeJobs("savanna cloud", JobFilters()).asSnapshot()

            assertEquals(listOf(Fixtures.savannaJob), jobs)
        }

    @Test
    fun `the featured filter gives the two featured jobs, featured first`() =
        runTest {
            val repository = FakeJobRepository(FakeSession())

            val jobs = repository.observeJobs("", JobFilters(featuredOnly = true)).asSnapshot()

            assertEquals(listOf(Fixtures.savannaJob, Fixtures.pwaniJob), jobs)
        }

    @Test
    fun `the employment type filter gives only jobs of those types`() =
        runTest {
            val repository = FakeJobRepository(FakeSession())

            val jobs =
                repository
                    .observeJobs("", JobFilters(employmentTypes = setOf(EmploymentType.FullTime, EmploymentType.Contract)))
                    .asSnapshot()

            assertEquals(
                listOf(Fixtures.savannaJob, Fixtures.pwaniJob, Fixtures.kilimaniJob, Fixtures.closedJob),
                jobs,
            )
        }

    @Test
    fun `employment type and work mode filters combine`() =
        runTest {
            val repository = FakeJobRepository(FakeSession())
            val filters =
                JobFilters(
                    employmentTypes = setOf(EmploymentType.FullTime, EmploymentType.Contract),
                    workModes = setOf(WorkMode.Remote),
                )

            val jobs = repository.observeJobs("", filters).asSnapshot()

            assertEquals(listOf(Fixtures.pwaniJob), jobs)
        }

    @Test
    fun `observeJobCount equals the number of jobs a query matches`() =
        runTest {
            val repository = FakeJobRepository(FakeSession())

            assertEquals(2, repository.observeJobCount("kilimani", JobFilters()).first())
            assertEquals(Fixtures.jobs.size, repository.observeJobCount("", JobFilters()).first())
        }

    @Test
    fun `observeJobCount equals the number of jobs the filters match`() =
        runTest {
            val repository = FakeJobRepository(FakeSession())
            val filters = JobFilters(employmentTypes = setOf(EmploymentType.PartTime, EmploymentType.Internship))

            assertEquals(2, repository.observeJobCount("", filters).first())
            assertEquals(
                repository.observeJobs("", filters).asSnapshot().size,
                repository.observeJobCount("", filters).first(),
            )
        }

    @Test
    fun `the fixtures cover every employment type and seniority`() {
        assertEquals(EmploymentType.entries.toSet(), Fixtures.jobs.map { it.employmentType }.toSet())
        assertEquals(Seniority.entries.toSet(), Fixtures.jobs.mapNotNull { it.seniority }.toSet())
    }

    @Test
    fun `exactly two fixture jobs have responsibilities and a company description`() {
        val described = Fixtures.jobs.filter { it.responsibilities.isNotEmpty() && it.companyAbout != null }

        assertEquals(listOf(Fixtures.savannaJob, Fixtures.pwaniJob), described)
        assertEquals(2, Fixtures.jobs.count { it.responsibilities.isNotEmpty() || it.companyAbout != null })
    }

    @Test
    fun `setSaved makes the job appear in observeSavedJobIds`() =
        runTest {
            val repository = FakeJobRepository(FakeSession())

            repository.setSaved(Fixtures.kilimaniJob.id, saved = true)

            assertContains(repository.observeSavedJobIds().first(), Fixtures.kilimaniJob.id)
        }

    @Test
    fun `setSaved fails with Unauthorized for a guest`() =
        runTest {
            val repository = FakeJobRepository(FakeSession(AuthDomain.Guest))

            assertEquals(
                DomainResult.Failure(DomainError.Unauthorized),
                repository.setSaved(Fixtures.kilimaniJob.id, saved = true),
            )
        }

    @Test
    fun `observeSavedJobIds is empty for a guest`() =
        runTest {
            val repository = FakeJobRepository(FakeSession(AuthDomain.Guest), savedIds = setOf(Fixtures.kilimaniJob.id))

            assertEquals(emptyList(), repository.observeSavedJobIds().first())
        }

    @Test
    fun `observeJob fails with the read failure while one is set`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(readFailure = DomainError.Network))
            val repository = FakeJobRepository(FakeSession(), conditions = conditions)

            assertEquals(DomainResult.Failure(DomainError.Network), repository.observeJob(Fixtures.kilimaniJob.id).first())
        }

    @Test
    fun `observeSavedJobIds keeps the cached IDs under a read failure`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(readFailure = DomainError.Network))
            val repository =
                FakeJobRepository(
                    FakeSession(),
                    savedIds = setOf(Fixtures.kilimaniJob.id),
                    conditions = conditions,
                )

            assertEquals(listOf(Fixtures.kilimaniJob.id), repository.observeSavedJobIds().first())
        }

    @Test
    fun `setSaved fails with the write failure and leaves the saved jobs unchanged`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.Forbidden))
            val repository = FakeJobRepository(FakeSession(), conditions = conditions)

            assertEquals(
                DomainResult.Failure(DomainError.Forbidden),
                repository.setSaved(Fixtures.kilimaniJob.id, saved = true),
            )
            assertEquals(emptyList(), repository.observeSavedJobIds().first())
        }

    @Test
    fun `setSaved fails with Network while offline and leaves the saved jobs unchanged`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(offline = true))
            val repository = FakeJobRepository(FakeSession(), conditions = conditions)

            assertEquals(
                DomainResult.Failure(DomainError.Network),
                repository.setSaved(Fixtures.kilimaniJob.id, saved = true),
            )
            assertEquals(emptyList(), repository.observeSavedJobIds().first())
        }

    @Test
    fun `observeJobs split across pages gives the same jobs as one page`() =
        runTest {
            val unsplit = FakeJobRepository(FakeSession()).observeJobs("", JobFilters()).asSnapshot()
            val conditions = FakeConditions(FakeConditionsState(pageSize = 2))
            val repository = FakeJobRepository(FakeSession(), conditions = conditions)

            val split = repository.observeJobs("", JobFilters()).asSnapshot { scrollTo(Fixtures.jobs.lastIndex) }

            assertEquals(unsplit, split)
            assertEquals(Fixtures.jobs.size, split.size)
        }
}
