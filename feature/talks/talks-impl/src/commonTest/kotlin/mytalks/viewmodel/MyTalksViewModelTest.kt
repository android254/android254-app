package ke.kotlinke.android254.feature.talks.impl.mytalks.viewmodel

import androidx.paging.testing.asSnapshot
import ke.kotlinke.android254.core.domain.talks.CallForSpeakers
import ke.kotlinke.android254.core.testing.connectivity.FakeConnectivityMonitor
import ke.kotlinke.android254.core.testing.fakes.FakeTalkSubmissionRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import ke.kotlinke.android254.feature.talks.api.SubmitTalkKey
import ke.kotlinke.android254.feature.talks.api.TalkDetailsKey
import ke.kotlinke.android254.feature.talks.impl.mytalks.MyTalksSection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class MyTalksViewModelTest {
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `while the call is open the sections run drafts, submitted, then decided`() =
        runTest {
            val viewModel = viewModel()

            assertFalse(viewModel.state.value.callClosed)
            val items = viewModel.rows.asSnapshot()
            assertEquals(
                listOf(MyTalksSection.Drafts, MyTalksSection.Submitted, MyTalksSection.Decided),
                items.filterIsInstance<MyTalksItem.Header>().map { it.section },
            )
            assertTrue(items.first() is MyTalksItem.Header)
            assertEquals(
                Fixtures.draftTalk.id.value,
                items
                    .filterIsInstance<MyTalksItem.Row>()
                    .first()
                    .row.id,
            )
        }

    @Test
    fun `after the call closes the decided talks come first`() =
        runTest {
            val viewModel = viewModel(now = CallForSpeakers.closesAt + 1.minutes)

            assertTrue(viewModel.state.value.callClosed)
            val items = viewModel.rows.asSnapshot()
            assertEquals(
                listOf(MyTalksSection.Decided, MyTalksSection.Submitted, MyTalksSection.Drafts),
                items.filterIsInstance<MyTalksItem.Header>().map { it.section },
            )
            assertEquals(
                MyTalksSection.Decided,
                items.filterIsInstance<MyTalksItem.Row>().first().section,
            )
        }

    @Test
    fun `offline follows the connectivity monitor`() =
        runTest {
            val connectivity = FakeConnectivityMonitor(initial = true)
            val viewModel = viewModel(connectivity = connectivity)
            assertFalse(viewModel.state.value.offline)

            connectivity.set(false)
            assertTrue(viewModel.state.value.offline)

            connectivity.set(true)
            assertFalse(viewModel.state.value.offline)
        }

    @Test
    fun `starting a new talk opens an empty form`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onEvent(MyTalksEvent.StartNewTalkClicked)

            assertEquals(MyTalksEffect.Navigate(SubmitTalkKey()), viewModel.effects.flow.first())
        }

    @Test
    fun `a draft row opens the form on that draft`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onEvent(MyTalksEvent.RowClicked(id = "draft-1", opensForm = true))

            assertEquals(MyTalksEffect.Navigate(SubmitTalkKey("draft-1")), viewModel.effects.flow.first())
        }

    @Test
    fun `any other row opens the talk details`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onEvent(MyTalksEvent.RowClicked(id = "talk-1", opensForm = false))

            assertEquals(MyTalksEffect.Navigate(TalkDetailsKey("talk-1")), viewModel.effects.flow.first())
        }

    private fun viewModel(
        now: Instant = Fixtures.fixedNow,
        connectivity: FakeConnectivityMonitor = FakeConnectivityMonitor(),
    ) = MyTalksViewModel(
        repository = FakeTalkSubmissionRepository(FakeSession()),
        connectivity = connectivity,
        clock =
            object : Clock {
                override fun now(): Instant = now
            },
    )
}
