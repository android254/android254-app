package ke.kotlinke.android254.feature.talks.impl.details

import ke.kotlinke.android254.core.domain.common.SyncStatus
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.talks.PanelInviteStatus
import ke.kotlinke.android254.core.domain.talks.PanelRole
import ke.kotlinke.android254.core.domain.talks.TalkSubmission
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fakes.FakeMemberRepository
import ke.kotlinke.android254.core.testing.fakes.FakeTalkSubmissionRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class TalkDetailsViewModelTest {
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `a full session shows its fields and no speakers`() =
        runTest {
            val talk = Fixtures.acceptedTalk
            val viewModel = viewModel(talk)

            val loaded = loaded(viewModel)
            assertEquals(talk, loaded.submission)
            assertTrue(loaded.speakers.isEmpty())
            assertFalse(loaded.isSending)
        }

    @Test
    fun `a panel lists the author first, then each invite with its role and status`() =
        runTest {
            val panel = Fixtures.submittedPanel
            val viewModel = viewModel(panel)

            val speakers = loaded(viewModel).speakers
            assertEquals(panel.panelists.size + 1, speakers.size)
            assertEquals(Fixtures.me.displayName, speakers.first().member.displayName)
            assertEquals(PanelRole.Moderator, speakers.first().role)
            assertEquals(PanelInviteStatus.Accepted, speakers.first().status)
            assertEquals(
                panel.panelists.map { Triple(it.member.displayName, it.role, it.status) },
                speakers.drop(1).map { Triple(it.member.displayName, it.role, it.status) },
            )
        }

    @Test
    fun `a queued submission is sending`() =
        runTest {
            val viewModel = viewModel(Fixtures.submittedPanel.copy(sync = SyncStatus.Pending))

            assertTrue(loaded(viewModel).isSending)
        }

    @Test
    fun `a submission that does not exist shows Error`() =
        runTest {
            val viewModel = viewModel(Fixtures.acceptedTalk, id = TalkSubmissionId("missing"))

            assertEquals(TalkDetailsUiState.Error, viewModel.state.value)
        }

    @Test
    fun `retry reads the submission again`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(readFailure = DomainError.Network))
            val viewModel = viewModel(Fixtures.acceptedTalk, conditions = conditions)
            assertEquals(TalkDetailsUiState.Error, viewModel.state.value)

            conditions.set(FakeConditionsState())
            viewModel.onEvent(TalkDetailsEvent.Retry)

            assertEquals(Fixtures.acceptedTalk, loaded(viewModel).submission)
        }

    private fun loaded(viewModel: TalkDetailsViewModel): TalkDetailsUiState.Loaded = assertIs<TalkDetailsUiState.Loaded>(viewModel.state.value)

    private fun viewModel(
        talk: TalkSubmission,
        id: TalkSubmissionId = talk.id,
        conditions: FakeConditions = FakeConditions(),
    ): TalkDetailsViewModel {
        val session = FakeSession()
        return TalkDetailsViewModel(
            submissionId = id,
            talks = FakeTalkSubmissionRepository(session, submissions = listOf(talk), conditions = conditions),
            members = FakeMemberRepository(session, conditions = conditions),
        )
    }
}
