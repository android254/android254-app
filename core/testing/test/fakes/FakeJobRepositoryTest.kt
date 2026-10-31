package ke.kotlinke.android254.core.testing.fakes

import androidx.paging.testing.asSnapshot
import ke.kotlinke.android254.core.domain.repository.AuthState
import ke.kotlinke.android254.core.domain.repository.JobFilters
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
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
    fun `setSaved makes the job appear in observeSavedJobIds`() =
        runTest {
            val repository = FakeJobRepository(FakeSession())

            repository.setSaved(Fixtures.kilimaniJob.id, saved = true)

            assertContains(repository.observeSavedJobIds().first(), Fixtures.kilimaniJob.id)
        }

    @Test
    fun `setSaved fails with Unauthorized for a guest`() =
        runTest {
            val repository = FakeJobRepository(FakeSession(AuthState.Guest))

            assertEquals(
                DomainResult.Failure(DomainError.Unauthorized),
                repository.setSaved(Fixtures.kilimaniJob.id, saved = true),
            )
        }

    @Test
    fun `observeSavedJobIds is empty for a guest`() =
        runTest {
            val repository = FakeJobRepository(FakeSession(AuthState.Guest), savedIds = setOf(Fixtures.kilimaniJob.id))

            assertEquals(emptyList(), repository.observeSavedJobIds().first())
        }
}
