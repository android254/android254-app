package ke.kotlinke.android254.feature.quickconnect.impl.scan.viewmodel

import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.community.Connection
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.testing.analytics.RecordingAnalytics
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fakes.FakeAuthRepository
import ke.kotlinke.android254.core.testing.fakes.FakeConnectionRepository
import ke.kotlinke.android254.core.testing.fakes.FakeMemberRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import ke.kotlinke.android254.feature.community.api.CommunityTabOrder
import ke.kotlinke.android254.feature.community.api.OpenCommunityTab
import ke.kotlinke.android254.feature.quickconnect.api.QuickConnectSource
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
import kotlin.test.assertTrue

class ScanViewModelTest {
    private val kevinCode = Fixtures.memberCodes.getValue(Fixtures.kevin.id)
    private val amaniCode = Fixtures.memberCodes.getValue(Fixtures.amani.id)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `a member code opens the sheet with the topics in common`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onEvent(ScanEvent.Scanned(kevinCode))

            val sheet = assertIs<ScanSheet.MemberFound>(viewModel.state.value.sheet)
            assertEquals(Fixtures.kevin.id, sheet.member.id)
            assertFalse(sheet.alreadyConnected)
            assertFalse(sheet.connecting)
            val mine =
                Fixtures.me.topics.items
                    .map { it.id }
                    .toSet()
            assertEquals(
                Fixtures.kevin.topics.items
                    .filter { it.id in mine },
                sheet.sharedTopics,
            )
        }

    @Test
    fun `an already connected member is marked on the sheet`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onEvent(ScanEvent.Scanned(amaniCode))

            val sheet = assertIs<ScanSheet.MemberFound>(viewModel.state.value.sheet)
            assertTrue(sheet.alreadyConnected)
        }

    @Test
    fun `a payload that is not a member code shows the toast and no sheet`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onEvent(ScanEvent.Scanned("https://example.com"))

            assertEquals(ScanEffect.ShowToast(ScanToast.NotAMemberCode), viewModel.effects.flow.first())
            assertEquals(ScanSheet.None, viewModel.state.value.sheet)
        }

    @Test
    fun `an unknown member code shows the not a member code toast`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onEvent(ScanEvent.Scanned("kke254:member:nobody-here"))

            assertEquals(ScanEffect.ShowToast(ScanToast.NotAMemberCode), viewModel.effects.flow.first())
            assertEquals(ScanSheet.None, viewModel.state.value.sheet)
        }

    @Test
    fun `the viewer's own code shows the own code toast`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onEvent(ScanEvent.Scanned(Fixtures.meCode))

            assertEquals(ScanEffect.ShowToast(ScanToast.OwnCode), viewModel.effects.flow.first())
            assertEquals(ScanSheet.None, viewModel.state.value.sheet)
        }

    @Test
    fun `a failed lookup shows the network toast`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(offline = true))
            val viewModel = viewModel(conditions = conditions)

            viewModel.onEvent(ScanEvent.Scanned(kevinCode))

            assertEquals(ScanEffect.ShowToast(ScanToast.NetworkError), viewModel.effects.flow.first())
            assertEquals(ScanSheet.None, viewModel.state.value.sheet)
        }

    @Test
    fun `a second scan while the sheet is open is ignored`() =
        runTest {
            val viewModel = viewModel()
            viewModel.onEvent(ScanEvent.Scanned(kevinCode))

            viewModel.onEvent(ScanEvent.Scanned(amaniCode))

            val sheet = assertIs<ScanSheet.MemberFound>(viewModel.state.value.sheet)
            assertEquals(Fixtures.kevin.id, sheet.member.id)
        }

    @Test
    fun `connecting with a first connection shows the celebration`() =
        runTest {
            val viewModel = viewModel(connections = emptyList())
            viewModel.onEvent(ScanEvent.Scanned(kevinCode))

            viewModel.onEvent(ScanEvent.ConnectTapped)

            val sheet = assertIs<ScanSheet.FirstConnection>(viewModel.state.value.sheet)
            assertEquals(Fixtures.kevin.id, sheet.member.id)
        }

    @Test
    fun `connecting with more connections closes the sheet and shows the toast`() =
        runTest {
            val viewModel = viewModel()
            viewModel.onEvent(ScanEvent.Scanned(kevinCode))

            viewModel.onEvent(ScanEvent.ConnectTapped)

            assertEquals(ScanSheet.None, viewModel.state.value.sheet)
            assertEquals(
                ScanEffect.ShowToast(ScanToast.Connected, Fixtures.kevin.displayName, Fixtures.kevin.id),
                viewModel.effects.flow.first(),
            )
        }

    @Test
    fun `connecting when the count can't be read shows the toast`() =
        runTest {
            val conditions = FakeConditions()
            val viewModel = viewModel(conditions = conditions)
            viewModel.onEvent(ScanEvent.Scanned(kevinCode))
            conditions.set(FakeConditionsState(readFailure = DomainError.Network))

            viewModel.onEvent(ScanEvent.ConnectTapped)

            assertEquals(ScanSheet.None, viewModel.state.value.sheet)
            assertEquals(
                ScanEffect.ShowToast(ScanToast.Connected, Fixtures.kevin.displayName, Fixtures.kevin.id),
                viewModel.effects.flow.first(),
            )
        }

    @Test
    fun `a failed connect keeps the sheet open and stops the progress`() =
        runTest {
            val conditions = FakeConditions()
            val viewModel = viewModel(conditions = conditions)
            viewModel.onEvent(ScanEvent.Scanned(kevinCode))
            conditions.set(FakeConditionsState(writeFailure = DomainError.Network))

            viewModel.onEvent(ScanEvent.ConnectTapped)

            val sheet = assertIs<ScanSheet.MemberFound>(viewModel.state.value.sheet)
            assertFalse(sheet.connecting)
            assertEquals(ScanEffect.ShowToast(ScanToast.NetworkError), viewModel.effects.flow.first())
        }

    @Test
    fun `not now and scan another clear the sheet`() =
        runTest {
            val viewModel = viewModel()
            viewModel.onEvent(ScanEvent.Scanned(kevinCode))

            viewModel.onEvent(ScanEvent.DismissSheet)
            assertEquals(ScanSheet.None, viewModel.state.value.sheet)

            val firstViewModel = viewModel(connections = emptyList())
            firstViewModel.onEvent(ScanEvent.Scanned(kevinCode))
            firstViewModel.onEvent(ScanEvent.ConnectTapped)
            firstViewModel.onEvent(ScanEvent.ScanAnother)
            assertEquals(ScanSheet.None, firstViewModel.state.value.sheet)
        }

    @Test
    fun `view profile opens the member's profile`() =
        runTest {
            val viewModel = viewModel()
            viewModel.onEvent(ScanEvent.Scanned(amaniCode))

            viewModel.onEvent(ScanEvent.ViewProfile)

            assertEquals(ScanEffect.OpenProfile(Fixtures.amani.id), viewModel.effects.flow.first())
        }

    @Test
    fun `find by name opens the people tab and leaves the scanner`() =
        runTest {
            val opened = mutableListOf<Int>()
            val viewModel = viewModel(openCommunityTab = { opened += it })

            viewModel.onEvent(ScanEvent.FindByName)

            assertEquals(listOf(CommunityTabOrder.PEOPLE), opened)
            assertEquals(ScanEffect.OpenPeople, viewModel.effects.flow.first())
        }

    @Test
    fun `a guest is marked in the state`() =
        runTest {
            val viewModel = viewModel(session = FakeSession(AuthDomain.Guest))

            assertTrue(viewModel.state.value.guest)
            assertFalse(viewModel().state.value.guest)
        }

    @Test
    fun `opening, scanning and connecting are tracked`() =
        runTest {
            val analytics = RecordingAnalytics()
            val viewModel = viewModel(analytics = analytics, source = QuickConnectSource.Home, connections = emptyList())

            viewModel.onEvent(ScanEvent.Scanned("nonsense"))
            viewModel.onEvent(ScanEvent.Scanned(kevinCode))
            viewModel.onEvent(ScanEvent.ConnectTapped)

            assertEquals(
                listOf(
                    RecordingAnalytics.Call.Track("quick_connect_opened", mapOf("source" to "home")),
                    RecordingAnalytics.Call.Track("quick_connect_scanned", mapOf("result" to "not_member")),
                    RecordingAnalytics.Call.Track("quick_connect_scanned", mapOf("result" to "member")),
                    RecordingAnalytics.Call.Track("quick_connect_connected", mapOf("member_id" to Fixtures.kevin.id.value, "first" to true)),
                ),
                analytics.calls,
            )
        }

    private fun viewModel(
        session: FakeSession = FakeSession(),
        conditions: FakeConditions = FakeConditions(),
        analytics: RecordingAnalytics = RecordingAnalytics(),
        source: QuickConnectSource = QuickConnectSource.People,
        connections: List<Connection> = Fixtures.connections,
        openCommunityTab: OpenCommunityTab = OpenCommunityTab { },
    ) = ScanViewModel(
        connections = FakeConnectionRepository(session, connections = connections, conditions = conditions),
        members = FakeMemberRepository(session, conditions = conditions),
        auth = FakeAuthRepository(session),
        openCommunityTab = openCommunityTab,
        analytics = analytics,
        source = source,
    )
}
