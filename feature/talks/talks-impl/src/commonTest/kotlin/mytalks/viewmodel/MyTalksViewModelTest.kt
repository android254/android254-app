package ke.kotlinke.android254.feature.talks.impl.mytalks.viewmodel

import androidx.paging.testing.asSnapshot
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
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
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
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
    fun `the sections run drafts, submitted, then decided, all year`() =
        runTest {
            val viewModel = viewModel(now = Instant.parse("2027-02-11T00:00:00Z"))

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

    @Test
    fun `edit opens the form on the talk`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onEvent(MyTalksEvent.EditClicked(id = "talk-1"))

            assertEquals(MyTalksEffect.Navigate(SubmitTalkKey("talk-1")), viewModel.effects.flow.first())
        }

    @Test
    fun `a talk is deleted only once it's confirmed`() =
        runTest {
            val viewModel = viewModel()
            val draft = TalkToDelete(Fixtures.draftTalk.id.value, Fixtures.draftTalk.title, submitted = false)

            viewModel.onEvent(MyTalksEvent.DeleteClicked(draft))
            assertEquals(draft, viewModel.state.value.confirmingDelete)
            viewModel.onEvent(MyTalksEvent.DeleteDismissed)
            assertNull(viewModel.state.value.confirmingDelete)
            assertTrue(draft.id in viewModel.rowIds())

            viewModel.onEvent(MyTalksEvent.DeleteClicked(draft))
            viewModel.onEvent(MyTalksEvent.DeleteConfirmed)

            assertEquals(MyTalksEffect.ShowToast(MyTalksMessage.Deleted), viewModel.effects.flow.first())
            assertFalse(draft.id in viewModel.rowIds())
            assertEquals(MyTalksUiState(), viewModel.state.value)
        }

    @Test
    fun `a talk that can't be deleted stays and says why`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.Network))
            val viewModel = viewModel(conditions = conditions)
            val accepted = TalkToDelete(Fixtures.acceptedTalk.id.value, Fixtures.acceptedTalk.title, submitted = false)

            viewModel.onEvent(MyTalksEvent.DeleteClicked(accepted))
            viewModel.onEvent(MyTalksEvent.DeleteConfirmed)
            assertEquals(MyTalksEffect.ShowToast(MyTalksMessage.DeleteFailed), viewModel.effects.flow.first())

            conditions.set(FakeConditionsState(writeFailure = DomainError.Unknown(null)))
            viewModel.onEvent(MyTalksEvent.DeleteClicked(accepted))
            viewModel.onEvent(MyTalksEvent.DeleteConfirmed)
            assertEquals(MyTalksEffect.ShowToast(MyTalksMessage.ServerFailed), viewModel.effects.flow.first())

            conditions.set(FakeConditionsState())
            viewModel.onEvent(MyTalksEvent.DeleteClicked(accepted))
            viewModel.onEvent(MyTalksEvent.DeleteConfirmed)
            assertEquals(MyTalksEffect.ShowToast(MyTalksMessage.DeleteRefused), viewModel.effects.flow.first())
            assertTrue(accepted.id in viewModel.rowIds())
        }

    private suspend fun MyTalksViewModel.rowIds(): List<String> = rows.asSnapshot().filterIsInstance<MyTalksItem.Row>().map { it.row.id }

    private fun viewModel(
        now: Instant = Fixtures.fixedNow,
        connectivity: FakeConnectivityMonitor = FakeConnectivityMonitor(),
        conditions: FakeConditions = FakeConditions(),
    ) = MyTalksViewModel(
        repository = FakeTalkSubmissionRepository(FakeSession(), conditions = conditions),
        connectivity = connectivity,
        clock =
            object : Clock {
                override fun now(): Instant = now
            },
    )
}
