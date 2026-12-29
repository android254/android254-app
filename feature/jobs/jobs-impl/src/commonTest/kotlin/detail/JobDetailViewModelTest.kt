package ke.kotlinke.android254.feature.jobs.impl.detail

import ke.kotlinke.android254.core.domain.analytics.Analytics
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.community.Job
import ke.kotlinke.android254.core.domain.community.JobStatus
import ke.kotlinke.android254.core.domain.ids.JobId
import ke.kotlinke.android254.core.domain.repository.JobFilters
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fakes.FakeJobRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import ke.kotlinke.android254.feature.jobs.impl.JobBoardFilterRequests
import ke.kotlinke.android254.feature.jobs.impl.board.JobLabels
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Instant

class JobDetailViewModelTest {
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `a job loads with its details and a sponsor row when featured`() =
        runTest {
            val job = Fixtures.savannaJob
            val state = viewModel(job.id).loaded()

            assertEquals(job.title, state.card.title)
            assertEquals(true, state.card.featured)
            assertEquals(job.seniority, state.seniority)
            assertEquals(job.description, state.description)
            assertEquals(job.responsibilities, state.responsibilities)
            assertEquals(job.topics.items, state.topics)
            assertEquals(job.companyAbout, state.companyAbout)
            assertEquals(SponsorRow(Fixtures.savannaCloud.name, Fixtures.savannaCloud.websiteUrl), state.sponsor)
            assertEquals(job.applyUrl, state.applyUrl)
            assertEquals(false, state.closed)
            assertEquals(false, state.saved)
            assertEquals(LocalDate(2027, 3, 1), state.closedOn)
        }

    @Test
    fun `a standard job has no sponsor row and no closing date when it has none`() =
        runTest {
            val standard = Fixtures.pwaniJob.copy(placement = Fixtures.kilimaniJob.placement, salaryRange = null)

            val state = viewModel(standard.id, jobs = listOf(standard)).loaded()

            assertNull(state.sponsor)
            assertNull(state.closedOn)
            assertEquals(false, state.card.featured)
        }

    @Test
    fun `an unknown job is an error`() =
        runTest {
            val viewModel = viewModel(JobId("job-missing"))

            assertEquals(JobDetailUiState.Error(offline = false), viewModel.state.value)
        }

    @Test
    fun `a job the phone can't reach the server for is an offline error`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(readFailure = DomainError.Network))

            val viewModel = viewModel(Fixtures.savannaJob.id, conditions = conditions)

            assertEquals(JobDetailUiState.Error(offline = true), viewModel.state.value)
        }

    @Test
    fun `a job marked closed is closed and keeps its closing day`() =
        runTest {
            val closed = Fixtures.kilimaniJob.copy(status = JobStatus.Closed)

            val state = viewModel(closed.id, jobs = listOf(closed)).loaded()

            assertEquals(true, state.closed)
            assertEquals(true, state.card.closed)
            assertEquals(LocalDate(2027, 2, 1), state.closedOn)
        }

    @Test
    fun `a job past its closing time is closed`() =
        runTest {
            val job = Fixtures.closedJob
            val later = Instant.parse("2026-12-16T09:00:00Z")

            val state = viewModel(job.id, now = later).loaded()

            assertEquals(true, state.closed)
            assertEquals(LocalDate(2026, 12, 16), state.closedOn)
        }

    @Test
    fun `apply opens the apply link and logs the event when open`() =
        runTest {
            val analytics = RecordingAnalytics()
            val job = Fixtures.savannaJob
            val viewModel = viewModel(job.id, analytics = analytics)

            viewModel.onEvent(JobDetailEvent.Apply)

            assertEquals(JobDetailEffect.OpenUrl(job.applyUrl), viewModel.effects.flow.first())
            assertEquals(
                Tracked("job_apply_tapped", mapOf("job_id" to job.id.value, "featured" to true)),
                analytics.events.last(),
            )
        }

    @Test
    fun `apply does nothing when applications have closed`() =
        runTest {
            val analytics = RecordingAnalytics()
            val closed = Fixtures.kilimaniJob.copy(status = JobStatus.Closed)
            val viewModel = viewModel(closed.id, jobs = listOf(closed), analytics = analytics)
            val effects = mutableListOf<JobDetailEffect>()
            backgroundScope.launch { viewModel.effects.flow.collect { effects += it } }

            viewModel.onEvent(JobDetailEvent.Apply)

            assertEquals(emptyList(), effects)
            assertEquals(listOf("job_opened"), analytics.events.map { it.event })
        }

    @Test
    fun `browse similar posts the job's topics as filters and goes back`() =
        runTest {
            val requests = JobBoardFilterRequests()
            val job = Fixtures.savannaJob
            val viewModel = viewModel(job.id, requests = requests)

            viewModel.onEvent(JobDetailEvent.BrowseSimilar)

            assertEquals(JobDetailEffect.GoBack, viewModel.effects.flow.first())
            assertEquals(
                JobFilters(
                    topics =
                        job.topics.items
                            .map { it.id }
                            .toSet(),
                ),
                requests.pending.value,
            )
        }

    @Test
    fun `a member saves and unsaves the job and each is logged`() =
        runTest {
            val analytics = RecordingAnalytics()
            val job = Fixtures.pwaniJob
            val viewModel = viewModel(job.id, analytics = analytics)

            viewModel.onEvent(JobDetailEvent.ToggleSave)
            assertEquals(true, viewModel.loaded().saved)
            viewModel.onEvent(JobDetailEvent.ToggleSave)
            assertEquals(false, viewModel.loaded().saved)

            val properties = mapOf("job_id" to job.id.value, "featured" to true)
            assertEquals(
                listOf(Tracked("job_saved", properties), Tracked("job_unsaved", properties)),
                analytics.events.filter { it.event != "job_opened" },
            )
        }

    @Test
    fun `a guest who saves is asked to sign in and nothing changes`() =
        runTest {
            val analytics = RecordingAnalytics()
            val viewModel = viewModel(Fixtures.savannaJob.id, session = FakeSession(AuthDomain.Guest), analytics = analytics)

            viewModel.onEvent(JobDetailEvent.ToggleSave)

            assertEquals(JobDetailEffect.SignInToSave, viewModel.effects.flow.first())
            assertEquals(false, viewModel.loaded().saved)
            assertEquals(listOf("job_opened"), analytics.events.map { it.event })
        }

    @Test
    fun `a failed save shows the failure and nothing changes`() =
        runTest {
            val analytics = RecordingAnalytics()
            val conditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.Network))
            val viewModel = viewModel(Fixtures.savannaJob.id, conditions = conditions, analytics = analytics)

            viewModel.onEvent(JobDetailEvent.ToggleSave)

            assertEquals(JobDetailEffect.SaveFailed, viewModel.effects.flow.first())
            assertEquals(false, viewModel.loaded().saved)
            assertEquals(listOf("job_opened"), analytics.events.map { it.event })
        }

    @Test
    fun `job opened is logged once, however often the job reloads`() =
        runTest {
            val analytics = RecordingAnalytics()
            val viewModel = viewModel(Fixtures.pwaniJob.id, analytics = analytics)

            viewModel.onEvent(JobDetailEvent.ToggleSave)
            viewModel.onEvent(JobDetailEvent.Retry)

            assertEquals(1, analytics.events.count { it.event == "job_opened" })
            assertEquals(
                Tracked("job_opened", mapOf("job_id" to Fixtures.pwaniJob.id.value, "featured" to true)),
                analytics.events.first(),
            )
        }

    @Test
    fun `retry reads the job again`() =
        runTest {
            val viewModel = viewModel(Fixtures.savannaJob.id)

            viewModel.onEvent(JobDetailEvent.Retry)

            assertIs<JobDetailUiState.Loaded>(viewModel.state.value)
        }

    private fun JobDetailViewModel.loaded(): JobDetailUiState.Loaded = assertIs<JobDetailUiState.Loaded>(state.value)

    private fun viewModel(
        jobId: JobId,
        session: FakeSession = FakeSession(),
        jobs: List<Job> = Fixtures.jobs,
        analytics: Analytics = RecordingAnalytics(),
        conditions: FakeConditions = FakeConditions(),
        requests: JobBoardFilterRequests = JobBoardFilterRequests(),
        now: Instant = Fixtures.fixedNow,
    ): JobDetailViewModel =
        JobDetailViewModel(
            jobId = jobId,
            jobRepository = FakeJobRepository(session, jobs = jobs, conditions = conditions),
            analytics = analytics,
            requests = requests,
            clock = FixedClock(now),
        ).also { it.onEvent(JobDetailEvent.LabelsResolved(labels)) }
}

private class FixedClock(
    private val instant: Instant,
) : Clock {
    override fun now(): Instant = instant
}

private val labels =
    JobLabels(
        onsite = "On-site",
        remote = "Remote",
        hybrid = "Hybrid",
        remoteOk = "Remote OK",
        onsiteInLine = "on-site",
        remoteInLine = "remote",
        hybridInLine = "hybrid",
        fullTime = "Full-time",
        partTime = "Part-time",
        contract = "Contract",
        internship = "Internship",
        competitive = "COMPETITIVE",
        today = "TODAY",
        hoursAgo = "{count}H AGO",
        daysAgo = "{count}D AGO",
        weeksAgo = "{count}W AGO",
    )

private data class Tracked(
    val event: String,
    val properties: Map<String, Any>,
)

private class RecordingAnalytics : Analytics {
    val events = mutableListOf<Tracked>()

    override fun track(
        event: String,
        properties: Map<String, Any>,
    ) {
        events += Tracked(event, properties)
    }

    override fun screen(
        name: String,
        properties: Map<String, Any>,
    ) = Unit
}
