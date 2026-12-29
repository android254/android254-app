package ke.kotlinke.android254.feature.talks.impl.invite

import androidx.paging.testing.asSnapshot
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.summary
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.talks.PanelInvite
import ke.kotlinke.android254.core.domain.talks.PanelInviteStatus
import ke.kotlinke.android254.core.domain.talks.PanelRole
import ke.kotlinke.android254.core.domain.talks.TalkFormat
import ke.kotlinke.android254.core.domain.talks.TalkSubmission
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fakes.FakeMemberRepository
import ke.kotlinke.android254.core.testing.fakes.FakeTalkSubmissionRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import ke.kotlinke.android254.feature.talks.impl.submit.RecordingAnalytics
import ke.kotlinke.android254.feature.talks.impl.submit.Tracked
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
import kotlin.test.assertTrue

class InviteSpeakerViewModelTest {
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `inviting a member adds a pending invite with the chosen role and tracks it`() =
        runTest {
            val analytics = RecordingAnalytics()
            val viewModel = viewModel(panel = panel(), analytics = analytics)
            val brian = Fixtures.members[1]

            viewModel.onEvent(InviteSpeakerEvent.Invite(brian.id, PanelRole.Moderator))

            val invite =
                viewModel.state.value.panel
                    .single()
            assertEquals(brian.id, invite.member.id)
            assertEquals(PanelInviteStatus.Pending, invite.status)
            assertEquals(PanelRole.Moderator, invite.role)
            assertTrue(
                viewModel.state.value.inviting
                    .isEmpty(),
            )
            assertEquals(listOf(Tracked("panelist_invited", mapOf("role" to "Moderator", "result" to "success"))), analytics.events)
        }

    @Test
    fun `a failed invite shows the invite failed state and tracks the failure`() =
        runTest {
            val analytics = RecordingAnalytics()
            val conditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.Network))
            val viewModel = viewModel(panel = panel(), conditions = conditions, analytics = analytics)

            viewModel.onEvent(InviteSpeakerEvent.Invite(Fixtures.members[1].id, PanelRole.Panelist))

            assertTrue(viewModel.state.value.inviteFailed)
            assertTrue(viewModel.state.value.inviteOffline)
            assertTrue(
                viewModel.state.value.panel
                    .isEmpty(),
            )
            assertEquals(listOf(Tracked("panelist_invited", mapOf("role" to "Panelist", "result" to "failure"))), analytics.events)

            viewModel.onEvent(InviteSpeakerEvent.QueryChanged("am"))
            assertFalse(viewModel.state.value.inviteFailed)
        }

    @Test
    fun `an invite the server refuses is not blamed on the connection`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.Unknown(null)))
            val viewModel = viewModel(panel = panel(), conditions = conditions)

            viewModel.onEvent(InviteSpeakerEvent.Invite(Fixtures.members[1].id, PanelRole.Panelist))

            assertTrue(viewModel.state.value.inviteFailed)
            assertFalse(viewModel.state.value.inviteOffline)
        }

    @Test
    fun `members already on the panel are marked and are not invited again`() =
        runTest {
            val analytics = RecordingAnalytics()
            val brian = Fixtures.members[1]
            val viewModel = viewModel(panel = panel(listOf(invite(brian))), analytics = analytics)

            assertEquals(setOf(brian.id), viewModel.state.value.invitedMemberIds)
            viewModel.onEvent(InviteSpeakerEvent.Invite(brian.id, PanelRole.Panelist))

            assertEquals(1, viewModel.state.value.panel.size)
            assertTrue(analytics.events.isEmpty())
        }

    @Test
    fun `a fifth active invite is refused`() =
        runTest {
            val analytics = RecordingAnalytics()
            val fifth = Fixtures.members.first().copy(id = MemberId("member-fifth"), displayName = "Fifth Speaker")
            val four =
                Fixtures.members
                    .drop(1)
                    .take(4)
                    .map(::invite)
            val viewModel = viewModel(panel = panel(four), extraMembers = listOf(fifth), analytics = analytics)

            assertEquals(4, viewModel.state.value.activeCount)
            assertFalse(viewModel.state.value.canInvite)
            viewModel.onEvent(InviteSpeakerEvent.Invite(fifth.id, PanelRole.Panelist))

            assertEquals(4, viewModel.state.value.panel.size)
            assertTrue(analytics.events.isEmpty())
        }

    @Test
    fun `declined and expired invites do not count towards the cap`() =
        runTest {
            val others = Fixtures.members.drop(1).take(4)
            val invites =
                listOf(
                    invite(others[0], PanelInviteStatus.Declined),
                    invite(others[1], PanelInviteStatus.Expired),
                    invite(others[2]),
                    invite(others[3]),
                )
            val viewModel = viewModel(panel = panel(invites))

            assertEquals(2, viewModel.state.value.activeCount)
            assertTrue(viewModel.state.value.canInvite)
        }

    @Test
    fun `typing searches members by name`() =
        runTest {
            val viewModel = viewModel(panel = panel())
            val name = Fixtures.members[1].displayName
            viewModel.onEvent(InviteSpeakerEvent.QueryChanged(name))

            assertEquals(listOf(name), viewModel.results.asSnapshot().map { it.displayName })
        }

    @Test
    fun `closing the sheet clears the query and the invite error`() =
        runTest {
            val viewModel = viewModel(panel = panel())
            val name = Fixtures.members[1].displayName
            viewModel.onEvent(InviteSpeakerEvent.QueryChanged(name))

            viewModel.onEvent(InviteSpeakerEvent.Closed)

            // A blank query is what makes the sheet show its "Type a name to find a member." hint and no results.
            assertEquals("", viewModel.state.value.query)
            assertFalse(viewModel.state.value.inviteFailed)
        }

    private fun invite(
        member: Member,
        status: PanelInviteStatus = PanelInviteStatus.Pending,
    ) = PanelInvite(
        member = member.summary(),
        status = status,
        role = PanelRole.Panelist,
        expiresAt = Fixtures.fixedNow,
    )

    private fun panel(invites: List<PanelInvite> = emptyList()): TalkSubmission = Fixtures.talkSubmissions.first().copy(format = TalkFormat.Panel, panelists = invites)

    private fun viewModel(
        panel: TalkSubmission,
        extraMembers: List<Member> = emptyList(),
        conditions: FakeConditions = FakeConditions(),
        analytics: RecordingAnalytics = RecordingAnalytics(),
    ): InviteSpeakerViewModel {
        val session = FakeSession()
        val members = Fixtures.members + extraMembers
        return InviteSpeakerViewModel(
            submissionId = panel.id,
            members = FakeMemberRepository(session, members = members, conditions = conditions),
            talks = FakeTalkSubmissionRepository(session, submissions = listOf(panel), members = members, conditions = conditions),
            analytics = analytics,
        )
    }
}
