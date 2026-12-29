package ke.kotlinke.android254.feature.people.impl.profile

import ke.kotlinke.android254.core.domain.analytics.Analytics
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.community.ConnectionState
import ke.kotlinke.android254.core.domain.connectionrequests.models.ConnectionRequestDomain
import ke.kotlinke.android254.core.domain.connectionrequests.models.ConnectionRequestsDomain
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.ProfileLinkType
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.safety.models.ReportReasonDomain
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fakes.FakeAuthRepository
import ke.kotlinke.android254.core.testing.fakes.FakeBlockRepository
import ke.kotlinke.android254.core.testing.fakes.FakeConnectionRepository
import ke.kotlinke.android254.core.testing.fakes.FakeConnectionRequestRepository
import ke.kotlinke.android254.core.testing.fakes.FakeMemberRepository
import ke.kotlinke.android254.core.testing.fakes.FakeReportRepository
import ke.kotlinke.android254.core.testing.fakes.FakeShareService
import ke.kotlinke.android254.core.testing.fakes.FakeTopicRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import ke.kotlinke.android254.feature.people.impl.PeopleLabels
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
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class MemberProfileViewModelTest {
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `a member loads with badge, links, topics in common and talks upcoming and past`() =
        runTest {
            val viewModel = viewModel(Fixtures.amani)

            val loaded = viewModel.loaded()
            assertEquals("Amani Kimani", loaded.name)
            assertEquals("Android GDE", loaded.headline)
            assertEquals("GDE · Mentor", loaded.tagBadge)
            assertEquals(listOf("Jetpack Compose", "Kotlin Multiplatform"), loaded.inCommon)
            assertEquals(ConnectionStatus.Connected, loaded.connection)
            assertFalse(loaded.isMe)
            assertEquals(
                listOf(
                    TalkModel(Fixtures.amaniUpcomingTalk.sessionId, "UPCOMING · 23 JAN", "Compose previews that earn their place", "Nairobi meetup: January 2027 · 30 min"),
                    TalkModel(Fixtures.amaniPastTalk.sessionId, "PAST · OCT 2026", "Architecture you can delete", "Nairobi meetup: October 2026 · 25 min"),
                ),
                loaded.talks,
            )
        }

    @Test
    fun `links carry their type, a short label and the address`() =
        runTest {
            val loaded = viewModel(Fixtures.kevin).loaded()

            assertEquals(
                listOf(LinkModel(ProfileLinkType.Website, "kevin.example.com", "https://kevin.example.com")),
                loaded.links,
            )
        }

    @Test
    fun `an unknown member is an error, and retry loads once the read works`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(readFailure = DomainError.NotFound))
            val viewModel = viewModel(Fixtures.amani, conditions = conditions)
            assertEquals(MemberProfileUiState.Error, viewModel.state.value)

            conditions.set(FakeConditionsState())
            viewModel.onEvent(MemberProfileEvent.Retry)

            assertIs<MemberProfileUiState.Loaded>(viewModel.state.value)
        }

    @Test
    fun `connect opens the sheet with an empty note`() =
        runTest {
            val viewModel = viewModel(Fixtures.kevin)

            viewModel.onEvent(MemberProfileEvent.Connect)

            assertEquals(ConnectSheetModel(note = "", sending = false, failed = false), viewModel.loaded().connectSheet)
            assertEquals(ConnectionStatus.NotConnected, viewModel.loaded().connection)
        }

    @Test
    fun `sending a request closes the sheet, says so and shows requested`() =
        runTest {
            val analytics = RecordingAnalytics()
            val viewModel = viewModel(Fixtures.kevin, analytics = analytics)

            viewModel.onEvent(MemberProfileEvent.Connect)
            viewModel.onEvent(MemberProfileEvent.NoteChanged("Loved your talk"))
            viewModel.onEvent(MemberProfileEvent.SendRequest)

            assertNull(viewModel.loaded().connectSheet)
            assertEquals(ConnectionStatus.Requested, viewModel.loaded().connection)
            assertEquals(MemberProfileEffect.RequestSent("Kevin"), viewModel.effects.flow.first())
            assertTrue(Tracked("connection_request_sent", mapOf("member_id" to Fixtures.kevin.id.value, "source" to "profile")) in analytics.events)
        }

    @Test
    fun `offline, sending closes the sheet and shows requested`() =
        runTest {
            val viewModel = viewModel(Fixtures.kevin, conditions = FakeConditions(FakeConditionsState(offline = true)))
            viewModel.onEvent(MemberProfileEvent.Connect)
            viewModel.onEvent(MemberProfileEvent.NoteChanged("Loved your talk"))

            viewModel.onEvent(MemberProfileEvent.SendRequest)

            assertNull(viewModel.loaded().connectSheet)
            assertEquals(ConnectionStatus.Requested, viewModel.loaded().connection)
            assertEquals(MemberProfileEffect.RequestSent("Kevin"), viewModel.effects.flow.first())
        }

    @Test
    fun `offline, withdrawing a queued request lets the member connect again`() =
        runTest {
            val viewModel = viewModel(Fixtures.kevin, conditions = FakeConditions(FakeConditionsState(offline = true)))
            viewModel.onEvent(MemberProfileEvent.Connect)
            viewModel.onEvent(MemberProfileEvent.SendRequest)

            viewModel.onEvent(MemberProfileEvent.RequestedTapped)
            viewModel.onEvent(MemberProfileEvent.ConfirmWithdraw)

            assertEquals(ConnectionStatus.NotConnected, viewModel.loaded().connection)
        }

    @Test
    fun `a failed send keeps the sheet and the note and marks it failed`() =
        runTest {
            val conditions = FakeConditions()
            val viewModel = viewModel(Fixtures.kevin, conditions = conditions)
            viewModel.onEvent(MemberProfileEvent.Connect)
            viewModel.onEvent(MemberProfileEvent.NoteChanged("Loved your talk"))
            conditions.set(FakeConditionsState(writeFailure = DomainError.Network))

            viewModel.onEvent(MemberProfileEvent.SendRequest)

            assertEquals(ConnectSheetModel(note = "Loved your talk", sending = false, failed = true), viewModel.loaded().connectSheet)
            assertEquals(ConnectionStatus.NotConnected, viewModel.loaded().connection)
        }

    @Test
    fun `cancelling the sheet closes it`() =
        runTest {
            val viewModel = viewModel(Fixtures.kevin)
            viewModel.onEvent(MemberProfileEvent.Connect)

            viewModel.onEvent(MemberProfileEvent.CancelSheet)

            assertNull(viewModel.loaded().connectSheet)
        }

    @Test
    fun `a guest who connects is asked to sign in`() =
        runTest {
            val session = FakeSession()
            val viewModel = viewModel(Fixtures.kevin, session = session)
            session.set(AuthDomain.Guest)

            viewModel.onEvent(MemberProfileEvent.Connect)

            assertEquals(MemberProfileEffect.SignInToConnect, viewModel.effects.flow.first())
        }

    @Test
    fun `tapping requested asks, and withdrawing makes the member not connected`() =
        runTest {
            val viewModel = viewModel(Fixtures.kevin)
            viewModel.onEvent(MemberProfileEvent.Connect)
            viewModel.onEvent(MemberProfileEvent.SendRequest)

            viewModel.onEvent(MemberProfileEvent.RequestedTapped)
            assertTrue(viewModel.loaded().confirmingWithdraw)
            viewModel.onEvent(MemberProfileEvent.ConfirmWithdraw)

            assertFalse(viewModel.loaded().confirmingWithdraw)
            assertEquals(ConnectionStatus.NotConnected, viewModel.loaded().connection)
        }

    @Test
    fun `keeping the request closes the dialog and stays requested`() =
        runTest {
            val viewModel = viewModel(Fixtures.kevin)
            viewModel.onEvent(MemberProfileEvent.Connect)
            viewModel.onEvent(MemberProfileEvent.SendRequest)

            viewModel.onEvent(MemberProfileEvent.RequestedTapped)
            viewModel.onEvent(MemberProfileEvent.KeepRequest)

            assertFalse(viewModel.loaded().confirmingWithdraw)
            assertEquals(ConnectionStatus.Requested, viewModel.loaded().connection)
        }

    @Test
    fun `undo withdraws the request just sent`() =
        runTest {
            val viewModel = viewModel(Fixtures.kevin)
            viewModel.onEvent(MemberProfileEvent.Connect)
            viewModel.onEvent(MemberProfileEvent.SendRequest)

            viewModel.onEvent(MemberProfileEvent.UndoRequest)

            assertEquals(ConnectionStatus.NotConnected, viewModel.loaded().connection)
        }

    @Test
    fun `withdrawing the request says so`() =
        runTest {
            val viewModel = viewModel(Fixtures.kevin)
            viewModel.onEvent(MemberProfileEvent.Connect)
            viewModel.onEvent(MemberProfileEvent.SendRequest)
            assertEquals(MemberProfileEffect.RequestSent("Kevin"), viewModel.effects.flow.first())
            viewModel.onEvent(MemberProfileEvent.RequestedTapped)

            viewModel.onEvent(MemberProfileEvent.ConfirmWithdraw)

            assertEquals(MemberProfileEffect.RequestWithdrawn("Kevin"), viewModel.effects.flow.first())
        }

    @Test
    fun `a received request shows the card with its note and age`() =
        runTest {
            val viewModel = viewModel(Fixtures.kevin, received = receivedFromKevin)

            val loaded = viewModel.loaded()
            assertEquals(ConnectionStatus.RequestReceived, loaded.connection)
            assertEquals(ReceivedRequestModel(note = "Met you at the meetup", age = "2h"), loaded.receivedRequest)
        }

    @Test
    fun `accepting a received request connects and says so`() =
        runTest {
            val viewModel = viewModel(Fixtures.kevin, received = receivedFromKevin)

            viewModel.onEvent(MemberProfileEvent.AcceptRequest)

            assertEquals(ConnectionStatus.Connected, viewModel.loaded().connection)
            assertNull(viewModel.loaded().receivedRequest)
            assertEquals(MemberProfileEffect.NowConnected("Kevin"), viewModel.effects.flow.first())
        }

    @Test
    fun `ignoring a received request leaves the member not connected and says so`() =
        runTest {
            val viewModel = viewModel(Fixtures.kevin, received = receivedFromKevin)

            viewModel.onEvent(MemberProfileEvent.IgnoreRequest)

            assertEquals(ConnectionStatus.NotConnected, viewModel.loaded().connection)
            assertNull(viewModel.loaded().receivedRequest)
            assertEquals(MemberProfileEffect.RequestIgnored("Kevin"), viewModel.effects.flow.first())
        }

    @Test
    fun `undoing an ignore brings the received request back`() =
        runTest {
            val viewModel = viewModel(Fixtures.kevin, received = receivedFromKevin)

            viewModel.onEvent(MemberProfileEvent.IgnoreRequest)
            viewModel.onEvent(MemberProfileEvent.UndoIgnore)

            assertEquals(ConnectionStatus.RequestReceived, viewModel.loaded().connection)
            assertEquals("Met you at the meetup", viewModel.loaded().receivedRequest?.note)
        }

    @Test
    fun `tapping connected asks, and confirming removes the connection`() =
        runTest {
            val analytics = RecordingAnalytics()
            val viewModel = viewModel(Fixtures.amani, analytics = analytics)

            viewModel.onEvent(MemberProfileEvent.ConnectedTapped)
            assertTrue(viewModel.loaded().confirmingRemove)
            viewModel.onEvent(MemberProfileEvent.ConfirmRemove)

            assertFalse(viewModel.loaded().confirmingRemove)
            assertEquals(ConnectionStatus.NotConnected, viewModel.loaded().connection)
            assertTrue(Tracked("connection_removed", mapOf("member_id" to Fixtures.amani.id.value)) in analytics.events)
        }

    @Test
    fun `cancelling keeps the connection`() =
        runTest {
            val analytics = RecordingAnalytics()
            val viewModel = viewModel(Fixtures.amani, analytics = analytics)

            viewModel.onEvent(MemberProfileEvent.ConnectedTapped)
            viewModel.onEvent(MemberProfileEvent.CancelRemove)

            assertFalse(viewModel.loaded().confirmingRemove)
            assertEquals(ConnectionStatus.Connected, viewModel.loaded().connection)
            assertTrue(analytics.events.none { it.event == "connection_removed" })
        }

    @Test
    fun `a failed remove says so and stays connected`() =
        runTest {
            val conditions = FakeConditions()
            val viewModel = viewModel(Fixtures.amani, conditions = conditions)
            conditions.set(FakeConditionsState(writeFailure = DomainError.Network))

            viewModel.onEvent(MemberProfileEvent.ConnectedTapped)
            viewModel.onEvent(MemberProfileEvent.ConfirmRemove)

            assertEquals(MemberProfileEffect.RemoveFailed, viewModel.effects.flow.first())
            assertEquals(ConnectionStatus.Connected, viewModel.loaded().connection)
        }

    @Test
    fun `mentorship shows only for a member who accepts mentees, and not on the viewer's own profile`() =
        runTest {
            assertTrue(viewModel(Fixtures.amani).loaded().mentorshipVisible)
            assertFalse(viewModel(Fixtures.kevin).loaded().mentorshipVisible)

            val own = viewModel(Fixtures.me).loaded()
            assertTrue(own.isMe)
            assertFalse(own.mentorshipVisible)

            val mentoring = Fixtures.me.copy(acceptsMentees = true)
            val everyone = Fixtures.members.filterNot { it.id == mentoring.id } + mentoring
            val ownAcceptingMentees = viewModel(mentoring, members = everyone).loaded()
            assertFalse(ownAcceptingMentees.mentorshipVisible)
        }

    @Test
    fun `requesting mentorship sends, then says already asked on the second request`() =
        runTest {
            val analytics = RecordingAnalytics()
            val viewModel = viewModel(Fixtures.amani, analytics = analytics)

            viewModel.onEvent(MemberProfileEvent.RequestMentorship)
            assertEquals(MemberProfileEffect.MentorshipSent, viewModel.effects.flow.first())
            viewModel.onEvent(MemberProfileEvent.RequestMentorship)
            assertEquals(MemberProfileEffect.MentorshipAlready("Amani"), viewModel.effects.flow.first())

            assertFalse(viewModel.loaded().requestingMentorship)
            assertEquals(
                listOf("sent", "already"),
                analytics.events.filter { it.event == "mentorship_requested" }.map { it.properties["result"] },
            )
        }

    @Test
    fun `tapping a talk asks to open its session`() =
        runTest {
            val viewModel = viewModel(Fixtures.amani)

            viewModel.onEvent(MemberProfileEvent.TalkClicked(Fixtures.amaniUpcomingTalk.sessionId))

            assertEquals(MemberProfileEffect.OpenSession(Fixtures.amaniUpcomingTalk.sessionId), viewModel.effects.flow.first())
        }

    @Test
    fun `requesting mentorship does nothing for a member who does not accept mentees`() =
        runTest {
            val analytics = RecordingAnalytics()
            val viewModel = viewModel(Fixtures.kevin, analytics = analytics)

            viewModel.onEvent(MemberProfileEvent.RequestMentorship)
            viewModel.onEvent(MemberProfileEvent.OpenLink("https://kevin.example.com"))

            assertEquals(MemberProfileEffect.OpenUrl("https://kevin.example.com"), viewModel.effects.flow.first())
            assertTrue(analytics.events.none { it.event == "mentorship_requested" })
            assertFalse(viewModel.loaded().requestingMentorship)
        }

    @Test
    fun `requesting mentorship does nothing on the viewer's own profile`() =
        runTest {
            val analytics = RecordingAnalytics()
            val mentoring = Fixtures.me.copy(acceptsMentees = true)
            val everyone = Fixtures.members.filterNot { it.id == mentoring.id } + mentoring
            val viewModel = viewModel(mentoring, analytics = analytics, members = everyone)

            viewModel.onEvent(MemberProfileEvent.RequestMentorship)
            viewModel.onEvent(MemberProfileEvent.OpenLink("https://me.example.com"))

            assertEquals(MemberProfileEffect.OpenUrl("https://me.example.com"), viewModel.effects.flow.first())
            assertTrue(analytics.events.none { it.event == "mentorship_requested" })
        }

    @Test
    fun `a failed mentorship request says so`() =
        runTest {
            val conditions = FakeConditions()
            val analytics = RecordingAnalytics()
            val viewModel = viewModel(Fixtures.amani, conditions = conditions, analytics = analytics)
            conditions.set(FakeConditionsState(writeFailure = DomainError.Network))

            viewModel.onEvent(MemberProfileEvent.RequestMentorship)

            assertEquals(MemberProfileEffect.MentorshipFailed, viewModel.effects.flow.first())
            assertEquals(
                Tracked("mentorship_requested", mapOf("member_id" to Fixtures.amani.id.value, "result" to "failed")),
                analytics.events.last { it.event == "mentorship_requested" },
            )
        }

    @Test
    fun `sharing sends the name and profile address, and logs it`() =
        runTest {
            val share = FakeShareService()
            val analytics = RecordingAnalytics()
            val viewModel = viewModel(Fixtures.amani, share = share, analytics = analytics)

            viewModel.onEvent(MemberProfileEvent.Share)

            assertEquals(listOf("Amani Kimani on Android254: https://android254.dev/members/member-amani"), share.shared)
            assertTrue(Tracked("member_profile_shared", mapOf("member_id" to Fixtures.amani.id.value)) in analytics.events)
        }

    @Test
    fun `opening a link is an effect`() =
        runTest {
            val viewModel = viewModel(Fixtures.kevin)

            viewModel.onEvent(MemberProfileEvent.OpenLink("https://kevin.example.com"))

            assertEquals(MemberProfileEffect.OpenUrl("https://kevin.example.com"), viewModel.effects.flow.first())
        }

    @Test
    fun `the profile open is logged once, even as the profile changes`() =
        runTest {
            val analytics = RecordingAnalytics()
            val viewModel = viewModel(Fixtures.amani, analytics = analytics)

            viewModel.onEvent(MemberProfileEvent.ConnectedTapped)
            viewModel.onEvent(MemberProfileEvent.ConfirmRemove)
            viewModel.onEvent(MemberProfileEvent.Connect)

            assertEquals(
                listOf(Tracked("member_profile_opened", mapOf("member_id" to Fixtures.amani.id.value))),
                analytics.events.filter { it.event == "member_profile_opened" },
            )
        }

    @Test
    fun `reporting needs a reason and says when it's sent`() =
        runTest {
            val session = FakeSession()
            val reports = FakeReportRepository(session)
            val viewModel = viewModel(Fixtures.kevin, session = session, reports = reports)

            viewModel.onEvent(MemberProfileEvent.Report)
            viewModel.onEvent(MemberProfileEvent.SendReport)
            assertEquals(emptyList(), reports.reported)

            viewModel.onEvent(MemberProfileEvent.ReasonPicked(ReportReasonDomain.Spam))
            viewModel.onEvent(MemberProfileEvent.SendReport)

            assertEquals(MemberProfileEffect.ReportSent, viewModel.effects.flow.first())
            assertEquals(listOf(Fixtures.kevin.id to ReportReasonDomain.Spam), reports.reported)
            assertNull(viewModel.loaded().reporting)
        }

    @Test
    fun `a report that fails keeps the sheet and the reason`() =
        runTest {
            val conditions = FakeConditions()
            val viewModel = viewModel(Fixtures.kevin, conditions = conditions)
            conditions.set(FakeConditionsState(writeFailure = DomainError.Network))

            viewModel.onEvent(MemberProfileEvent.Report)
            viewModel.onEvent(MemberProfileEvent.ReasonPicked(ReportReasonDomain.Harassment))
            viewModel.onEvent(MemberProfileEvent.SendReport)

            assertEquals(MemberProfileEffect.RequestActionFailed, viewModel.effects.flow.first())
            assertEquals(ReportReasonDomain.Harassment, viewModel.loaded().reporting?.reason)
            assertEquals(false, viewModel.loaded().reporting?.sending)
        }

    @Test
    fun `blocking asks first and then closes the profile`() =
        runTest {
            val session = FakeSession()
            val blocks = FakeBlockRepository(session)
            val viewModel = viewModel(Fixtures.kevin, session = session, blocks = blocks)

            viewModel.onEvent(MemberProfileEvent.Block)
            assertTrue(viewModel.loaded().confirmingBlock)
            viewModel.onEvent(MemberProfileEvent.CancelBlock)
            viewModel.onEvent(MemberProfileEvent.ConfirmBlock)
            assertEquals(emptyList(), blocks.blocked)

            viewModel.onEvent(MemberProfileEvent.Block)
            viewModel.onEvent(MemberProfileEvent.ConfirmBlock)

            assertEquals(MemberProfileEffect.Blocked(Fixtures.kevin.displayName.substringBefore(' ')), viewModel.effects.flow.first())
            assertEquals(listOf(Fixtures.kevin.id), blocks.blocked)
        }

    @Test
    fun `only a signed-in viewer can report or block, and never themselves`() =
        runTest {
            assertTrue(viewModel(Fixtures.kevin).loaded().canReportOrBlock)
            assertFalse(viewModel(Fixtures.me).loaded().canReportOrBlock)
        }

    private fun MemberProfileViewModel.loaded(): MemberProfileUiState.Loaded = assertIs<MemberProfileUiState.Loaded>(state.value)

    private fun viewModel(
        member: Member,
        session: FakeSession = FakeSession(),
        conditions: FakeConditions = FakeConditions(),
        analytics: Analytics = RecordingAnalytics(),
        share: FakeShareService = FakeShareService(),
        members: List<Member> = Fixtures.members,
        received: ConnectionRequestDomain? = null,
        blocks: FakeBlockRepository = FakeBlockRepository(session, members = members, conditions = conditions),
        reports: FakeReportRepository = FakeReportRepository(session, members = members, conditions = conditions),
    ): MemberProfileViewModel {
        val connections =
            FakeConnectionRepository(
                session,
                members = members,
                conditions = conditions,
                requestStates = received?.let { mapOf(it.member.id to ConnectionState.RequestReceived(it)) }.orEmpty(),
            )
        val requests =
            FakeConnectionRequestRepository(
                session,
                members = members,
                requests = ConnectionRequestsDomain(received = listOfNotNull(received), sentCount = 0),
                conditions = conditions,
            )
        return MemberProfileViewModel(
            memberId = MemberId(member.id.value),
            members = FakeMemberRepository(session, members = members, conditions = conditions),
            connections = connections,
            connectionRequests = requests,
            blocks = blocks,
            reports = reports,
            topics = FakeTopicRepository(session),
            auth = FakeAuthRepository(session),
            shareService = share,
            analytics = analytics,
            clock = FixedClock,
        ).also { it.onEvent(MemberProfileEvent.LabelsResolved(labels)) }
    }
}

private object FixedClock : Clock {
    override fun now(): Instant = Instant.parse("2026-11-20T09:00:00Z")
}

private val receivedFromKevin =
    ConnectionRequestDomain(
        member = Fixtures.kevin,
        note = "Met you at the meetup",
        sentAt = Instant.parse("2026-11-20T07:00:00Z"),
        sharedTopics = emptyList(),
    )

private val labels =
    PeopleLabels(
        openToWork = "OPEN TO WORK",
        sharedCount = "{count} SHARED",
        sharedTopicsOne = "1 shared topic",
        sharedTopicsMany = "{count} shared topics",
        upcoming = "UPCOMING",
        past = "PAST",
        minutes = "{count} min",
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
