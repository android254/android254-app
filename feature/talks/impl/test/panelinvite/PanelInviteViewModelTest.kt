package ke.kotlinke.android254.feature.talks.impl.panelinvite

import ke.kotlinke.android254.core.domain.analytics.Analytics
import ke.kotlinke.android254.core.domain.people.summary
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.talks.PanelInvitation
import ke.kotlinke.android254.core.domain.talks.PanelInvite
import ke.kotlinke.android254.core.domain.talks.PanelInviteStatus
import ke.kotlinke.android254.core.domain.talks.PanelRole
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fakes.FakeTalkSubmissionRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import ke.kotlinke.android254.feature.talks.impl.submit.RecordingAnalytics
import ke.kotlinke.android254.feature.talks.impl.submit.Tracked
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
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
import kotlin.time.Clock
import kotlin.time.Instant

class PanelInviteViewModelTest {
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `a pending invitation shows the days left`() =
        runTest {
            val viewModel = viewModel(Fixtures.panelInvitationForMe)

            val loaded = loaded(viewModel)
            assertEquals(5, loaded.daysLeft)
            assertEquals(PanelInviteStatus.Pending, loaded.invitation.myStatus)
            assertFalse(loaded.responding)
        }

    @Test
    fun `accepting answers the invitation and tracks it`() =
        runTest {
            val analytics = RecordingAnalytics()
            val viewModel = viewModel(Fixtures.panelInvitationForMe, analytics = analytics)

            viewModel.onEvent(PanelInviteEvent.Accept)

            val loaded = loaded(viewModel)
            assertEquals(PanelInviteStatus.Accepted, loaded.invitation.myStatus)
            assertFalse(loaded.responding)
            assertEquals(listOf(Tracked("panel_invite_answered", mapOf("accepted" to true))), analytics.events)
        }

    @Test
    fun `declining answers the invitation and tracks it`() =
        runTest {
            val analytics = RecordingAnalytics()
            val viewModel = viewModel(Fixtures.panelInvitationForMe, analytics = analytics)

            viewModel.onEvent(PanelInviteEvent.Decline)

            assertEquals(PanelInviteStatus.Declined, loaded(viewModel).invitation.myStatus)
            assertEquals(listOf(Tracked("panel_invite_answered", mapOf("accepted" to false))), analytics.events)
        }

    @Test
    fun `a failed answer shows a toast and brings the buttons back`() =
        runTest {
            val analytics = RecordingAnalytics()
            val conditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.Network))
            val viewModel = viewModel(Fixtures.panelInvitationForMe, conditions = conditions, analytics = analytics)

            viewModel.onEvent(PanelInviteEvent.Accept)

            val loaded = loaded(viewModel)
            assertEquals(PanelInviteStatus.Pending, loaded.invitation.myStatus)
            assertFalse(loaded.responding)
            assertEquals(PanelInviteEffect.ShowToast(PanelInviteMessage.RespondFailed), viewModel.effects.flow.first())
            assertTrue(analytics.events.isEmpty())
        }

    @Test
    fun `an expired invitation shows Expired and cannot be answered`() =
        runTest {
            val analytics = RecordingAnalytics()
            val viewModel = viewModel(Fixtures.expiredInvitationForMe, analytics = analytics)

            viewModel.onEvent(PanelInviteEvent.Accept)
            viewModel.onEvent(PanelInviteEvent.Decline)

            val loaded = loaded(viewModel)
            assertEquals(PanelInviteStatus.Expired, loaded.invitation.myStatus)
            assertEquals(0, loaded.daysLeft)
            assertTrue(analytics.events.isEmpty())
        }

    @Test
    fun `leave opens the confirmation and dismiss closes it`() =
        runTest {
            val viewModel = viewModel(Fixtures.panelInvitationForMe)

            viewModel.onEvent(PanelInviteEvent.Leave)
            assertTrue(loaded(viewModel).showLeaveConfirm)

            viewModel.onEvent(PanelInviteEvent.DismissLeave)
            assertFalse(loaded(viewModel).showLeaveConfirm)
        }

    @Test
    fun `confirming leave sends the left toast and closes`() =
        runTest {
            val invitation = Fixtures.panelInvitationForMe
            val viewModel = viewModel(invitation, panelWithViewer = true)

            viewModel.onEvent(PanelInviteEvent.Leave)
            viewModel.onEvent(PanelInviteEvent.ConfirmLeave)

            val effects =
                viewModel.effects.flow
                    .take(2)
                    .toList()
            assertEquals(listOf(PanelInviteEffect.ShowToast(PanelInviteMessage.Left), PanelInviteEffect.Close), effects)
            assertFalse(loaded(viewModel).showLeaveConfirm)
        }

    @Test
    fun `a failed leave shows a toast and keeps the screen`() =
        runTest {
            val viewModel = viewModel(Fixtures.panelInvitationForMe, panelWithViewer = false)

            viewModel.onEvent(PanelInviteEvent.ConfirmLeave)

            assertEquals(PanelInviteEffect.ShowToast(PanelInviteMessage.LeaveFailed), viewModel.effects.flow.first())
            assertFalse(loaded(viewModel).responding)
        }

    @Test
    fun `an invitation the viewer does not have shows Error and retry loads it again`() =
        runTest {
            val session = FakeSession()
            val talks = FakeTalkSubmissionRepository(session, invitations = emptyList())
            val viewModel = PanelInviteViewModel(Fixtures.panelInvitationForMe.submissionId, talks, RecordingAnalytics(), FixedClock)

            assertEquals(PanelInviteUiState.Error, viewModel.state.value)

            viewModel.onEvent(PanelInviteEvent.Retry)
            assertEquals(PanelInviteUiState.Error, viewModel.state.value)
        }

    private fun loaded(viewModel: PanelInviteViewModel): PanelInviteUiState.Loaded = assertIs<PanelInviteUiState.Loaded>(viewModel.state.value)

    private fun viewModel(
        invitation: PanelInvitation,
        conditions: FakeConditions = FakeConditions(),
        analytics: Analytics = RecordingAnalytics(),
        panelWithViewer: Boolean = false,
    ): PanelInviteViewModel {
        val session = FakeSession()
        val submissions =
            if (panelWithViewer) {
                listOf(
                    Fixtures.submittedPanel.copy(
                        id = invitation.submissionId,
                        panelists =
                            listOf(
                                PanelInvite(
                                    member = Fixtures.me.summary(),
                                    status = PanelInviteStatus.Accepted,
                                    role = PanelRole.Panelist,
                                    expiresAt = invitation.expiresAt,
                                ),
                            ),
                    ),
                )
            } else {
                emptyList()
            }
        return PanelInviteViewModel(
            submissionId = invitation.submissionId,
            talks = FakeTalkSubmissionRepository(session, submissions = submissions, invitations = listOf(invitation), conditions = conditions),
            analytics = analytics,
            clock = FixedClock,
        )
    }
}

private object FixedClock : Clock {
    override fun now(): Instant = Fixtures.fixedNow
}
