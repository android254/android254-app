package ke.kotlinke.android254.feature.jobs.impl.board

import androidx.paging.testing.asSnapshot
import ke.kotlinke.android254.core.domain.analytics.Analytics
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.community.EmploymentType
import ke.kotlinke.android254.core.domain.community.Job
import ke.kotlinke.android254.core.domain.community.WorkMode
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.repository.JobFilters
import ke.kotlinke.android254.core.domain.repository.JobRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.connectivity.FakeConnectivityMonitor
import ke.kotlinke.android254.core.testing.fakes.FakeJobRepository
import ke.kotlinke.android254.core.testing.fakes.FakeTopicRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import ke.kotlinke.android254.feature.jobs.impl.JobBoardFilterRequests
import ke.kotlinke.android254.feature.jobs.impl.POST_A_ROLE_URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Instant

class JobBoardViewModelTest {
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `the query narrows the results after the debounce`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onEvent(JobBoardEvent.QueryChanged("savanna"))
            assertEquals(Fixtures.jobs.size, viewModel.titles().size)
            advanceTimeBy(301)

            assertEquals("savanna", viewModel.state.value.query)
            assertEquals(listOf(Fixtures.savannaJob.title), viewModel.titles())
            assertEquals(1, viewModel.state.value.openRolesCount)
        }

    @Test
    fun `employment type and work mode chips narrow the results and count as filters`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onEvent(JobBoardEvent.ToggleEmploymentType(EmploymentType.FullTime))
            assertEquals(1, viewModel.state.value.filterCount)
            assertEquals(listOf(Fixtures.savannaJob.title, Fixtures.kilimaniJob.title, Fixtures.closedJob.title), viewModel.titles())

            viewModel.onEvent(JobBoardEvent.ToggleWorkMode(WorkMode.Hybrid))
            assertEquals(2, viewModel.state.value.filterCount)
            assertEquals(listOf(Fixtures.savannaJob.title), viewModel.titles())
            assertEquals(1, viewModel.state.value.openRolesCount)

            viewModel.onEvent(JobBoardEvent.ToggleEmploymentType(EmploymentType.FullTime))
            assertEquals(1, viewModel.state.value.filterCount)
        }

    @Test
    fun `clearing resets the query and the filters`() =
        runTest {
            val viewModel = viewModel()
            viewModel.onEvent(JobBoardEvent.QueryChanged("savanna"))
            viewModel.onEvent(JobBoardEvent.ToggleWorkMode(WorkMode.Remote))
            advanceTimeBy(301)

            viewModel.onEvent(JobBoardEvent.ClearSearchAndFilters)

            val state = viewModel.state.value
            assertEquals("", state.query)
            assertEquals(JobFilters(), state.filters)
            assertEquals(0, state.filterCount)
            assertEquals(Fixtures.jobs.size, viewModel.titles().size)
        }

    @Test
    fun `at most two featured jobs carry the featured label`() =
        runTest {
            val third = Fixtures.kilimaniJob.copy(placement = Fixtures.savannaJob.placement, salaryRange = Fixtures.savannaJob.salaryRange)
            val viewModel = viewModel(jobs = listOf(Fixtures.savannaJob, Fixtures.pwaniJob, third, Fixtures.dhowJob))

            val cards = viewModel.jobs.asSnapshot()

            assertEquals(2, cards.count { it.featured })
            assertEquals(listOf(true, true, false, false), cards.map { it.featured })
        }

    @Test
    fun `for you shows up to two matches for a member`() =
        runTest {
            val viewModel = viewModel()

            val forYou = viewModel.state.value.forYou as ForYouState.Jobs

            assertEquals(2, forYou.jobs.size)
            assertEquals(listOf(Fixtures.savannaJob.id, Fixtures.pwaniJob.id), forYou.jobs.map { it.id })
            assertEquals(Fixtures.me.topics.items, viewModel.state.value.myTopics)
        }

    @Test
    fun `for you has no matches when no job fits the member's topics`() =
        runTest {
            val viewModel = viewModel(myTopicIds = listOf(Fixtures.aiOnDevice.id))

            assertEquals(ForYouState.NoMatches, viewModel.state.value.forYou)
        }

    @Test
    fun `for you is hidden for a guest`() =
        runTest {
            val viewModel = viewModel(session = FakeSession(AuthDomain.Guest))

            assertEquals(ForYouState.Hidden, viewModel.state.value.forYou)
            assertEquals(emptyList(), viewModel.state.value.myTopics)
        }

    @Test
    fun `see all adds the member's topics to the filters`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onEvent(JobBoardEvent.SeeAllForYou)

            val topics =
                Fixtures.me.topics.items
                    .map { it.id }
                    .toSet()
            assertEquals(topics, viewModel.state.value.filters.topics)
            assertEquals(3, viewModel.state.value.filterCount)
            assertEquals(
                setOf(Fixtures.savannaJob.id, Fixtures.pwaniJob.id, Fixtures.kilimaniJob.id, Fixtures.mwanzoJob.id, Fixtures.closedJob.id),
                viewModel.jobs
                    .asSnapshot()
                    .map { it.id }
                    .toSet(),
            )
        }

    @Test
    fun `update topics selects the profile tab`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onEvent(JobBoardEvent.UpdateTopics)

            assertEquals(JobBoardEffect.SelectProfileTab, viewModel.effects.flow.first())
        }

    @Test
    fun `a pending filter request is applied and then cleared`() =
        runTest {
            val requests = JobBoardFilterRequests()
            val request = JobFilters(topics = setOf(TopicId("topic-gradle")))

            requests.pending.value = request
            val viewModel = viewModel(requests = requests)

            assertEquals(request, viewModel.state.value.filters)
            assertNull(requests.pending.value)
            assertEquals(listOf(Fixtures.dhowJob.title, Fixtures.mwanzoJob.title), viewModel.titles())
        }

    @Test
    fun `a request made while the board is open is applied too`() =
        runTest {
            val requests = JobBoardFilterRequests()
            val viewModel = viewModel(requests = requests)
            val request = JobFilters(workModes = setOf(WorkMode.Remote))

            requests.pending.value = request

            assertEquals(request, viewModel.state.value.filters)
            assertNull(requests.pending.value)
        }

    @Test
    fun `a member saving a job marks it saved and logs it, then unsaving logs that`() =
        runTest {
            val analytics = RecordingAnalytics()
            val viewModel = viewModel(analytics = analytics)

            viewModel.onEvent(JobBoardEvent.ToggleSave(Fixtures.savannaJob.id))
            assertEquals(setOf(Fixtures.savannaJob.id), viewModel.state.value.savedIds)
            viewModel.onEvent(JobBoardEvent.ToggleSave(Fixtures.savannaJob.id))
            assertEquals(emptySet(), viewModel.state.value.savedIds)

            assertEquals(
                listOf(
                    Tracked("job_saved", mapOf("job_id" to Fixtures.savannaJob.id.value, "featured" to true)),
                    Tracked("job_unsaved", mapOf("job_id" to Fixtures.savannaJob.id.value, "featured" to true)),
                ),
                analytics.events,
            )
        }

    @Test
    fun `a guest saving a job is asked to sign in and nothing is saved or logged`() =
        runTest {
            val analytics = RecordingAnalytics()
            val viewModel = viewModel(session = FakeSession(AuthDomain.Guest), analytics = analytics)

            viewModel.onEvent(JobBoardEvent.ToggleSave(Fixtures.savannaJob.id))

            assertEquals(JobBoardEffect.SignInToSave, viewModel.effects.flow.first())
            assertEquals(emptySet(), viewModel.state.value.savedIds)
            assertEquals(emptyList(), analytics.events)
        }

    @Test
    fun `a failed save says so and nothing is saved or logged`() =
        runTest {
            val analytics = RecordingAnalytics()
            val conditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.Network))
            val viewModel = viewModel(analytics = analytics, conditions = conditions)

            viewModel.onEvent(JobBoardEvent.ToggleSave(Fixtures.savannaJob.id))

            assertEquals(JobBoardEffect.SaveFailed, viewModel.effects.flow.first())
            assertEquals(emptySet(), viewModel.state.value.savedIds)
            assertEquals(emptyList(), analytics.events)
        }

    @Test
    fun `opening a job navigates to it`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onEvent(JobBoardEvent.OpenJob(Fixtures.pwaniJob.id))

            assertEquals(JobBoardEffect.NavigateToJob(Fixtures.pwaniJob.id), viewModel.effects.flow.first())
        }

    @Test
    fun `post a role opens the link and logs the tap`() =
        runTest {
            val analytics = RecordingAnalytics()
            val viewModel = viewModel(analytics = analytics)

            viewModel.onEvent(JobBoardEvent.PostRole)

            assertEquals(JobBoardEffect.OpenUrl(POST_A_ROLE_URL), viewModel.effects.flow.first())
            assertEquals(listOf(Tracked("job_post_role_tapped", emptyMap())), analytics.events)
        }

    @Test
    fun `the open roles count reads again for each new search and on retry`() =
        runTest {
            val counts = CountingJobs(FakeJobRepository(FakeSession()))
            val viewModel = viewModel(jobsRepository = counts)
            assertEquals(1, counts.countReads)

            viewModel.onEvent(JobBoardEvent.ToggleWorkMode(WorkMode.Remote))
            assertEquals(2, counts.countReads)

            viewModel.onEvent(JobBoardEvent.Retry)
            assertEquals(3, counts.countReads)
            assertEquals(2, viewModel.state.value.openRolesCount)
        }

    @Test
    fun `the board follows the device being offline`() =
        runTest {
            val connectivity = FakeConnectivityMonitor(initial = false)
            val viewModel = viewModel(connectivity = connectivity)
            assertEquals(true, viewModel.state.value.offline)

            connectivity.set(true)

            assertEquals(false, viewModel.state.value.offline)
        }

    private suspend fun JobBoardViewModel.titles(): List<String> = jobs.asSnapshot().map { it.title }

    private fun viewModel(
        session: FakeSession = FakeSession(),
        jobs: List<Job> = Fixtures.jobs,
        analytics: Analytics = RecordingAnalytics(),
        conditions: FakeConditions = FakeConditions(),
        connectivity: FakeConnectivityMonitor = FakeConnectivityMonitor(),
        requests: JobBoardFilterRequests = JobBoardFilterRequests(),
        myTopicIds: List<TopicId> =
            Fixtures.me.topics.items
                .map { it.id },
        jobsRepository: JobRepository =
            FakeJobRepository(session, jobs = jobs, conditions = conditions),
    ): JobBoardViewModel =
        JobBoardViewModel(
            jobRepository = jobsRepository,
            topics = FakeTopicRepository(session, myTopicIds = myTopicIds),
            analytics = analytics,
            connectivity = connectivity,
            requests = requests,
            clock = FixedClock,
        ).also { it.onEvent(JobBoardEvent.LabelsResolved(labels)) }
}

/** A [JobRepository] that counts how often the open roles count is read. */
private class CountingJobs(
    private val inner: JobRepository,
) : JobRepository by inner {
    var countReads = 0

    override fun observeJobCount(
        query: String,
        filters: JobFilters,
    ): Flow<Int?> {
        countReads++
        return inner.observeJobCount(query, filters)
    }
}

private object FixedClock : Clock {
    override fun now(): Instant = Fixtures.fixedNow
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
