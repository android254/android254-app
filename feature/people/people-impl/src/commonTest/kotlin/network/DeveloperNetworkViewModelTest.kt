package ke.kotlinke.android254.feature.people.impl.network

import androidx.paging.LoadState
import androidx.paging.testing.asSnapshot
import ke.kotlinke.android254.core.domain.analytics.Analytics
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.community.Connection
import ke.kotlinke.android254.core.domain.connectionrequests.models.ConnectionRequestDomain
import ke.kotlinke.android254.core.domain.connectionrequests.models.ConnectionRequestsDomain
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.repository.ConnectionRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.connectivity.FakeConnectivityMonitor
import ke.kotlinke.android254.core.testing.fakes.FakeAuthRepository
import ke.kotlinke.android254.core.testing.fakes.FakeBlockRepository
import ke.kotlinke.android254.core.testing.fakes.FakeConnectionRepository
import ke.kotlinke.android254.core.testing.fakes.FakeConnectionRequestRepository
import ke.kotlinke.android254.core.testing.fakes.FakeMemberRepository
import ke.kotlinke.android254.core.testing.fakes.FakeTopicRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import ke.kotlinke.android254.feature.people.impl.PeopleLabels
import ke.kotlinke.android254.feature.people.impl.profile.ConnectSheetModel
import kotlinx.coroutines.Dispatchers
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
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class DeveloperNetworkViewModelTest {
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `the query reaches the directory after the debounce`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onEvent(DeveloperNetworkEvent.QueryChanged("amani"))
            assertEquals(Fixtures.members.size - 1, viewModel.names().size)
            advanceTimeBy(301)

            assertEquals("amani", viewModel.state.value.query)
            assertEquals(listOf(Fixtures.amani.displayName), viewModel.names())
        }

    @Test
    fun `each chip narrows the directory and logs the filter`() =
        runTest {
            val analytics = RecordingAnalytics()
            val viewModel = viewModel(analytics = analytics)
            val mentors = PeopleFilter.chips[1]
            val speakers = PeopleFilter.chips[2]

            viewModel.onEvent(DeveloperNetworkEvent.FilterSelected(mentors))
            assertEquals(setOf("Amani", "Faith", "Achieng"), viewModel.names().map { it.split(" ").first() }.toSet())
            viewModel.onEvent(DeveloperNetworkEvent.FilterSelected(speakers))
            assertEquals(
                Fixtures.members
                    .filter { m -> m.tags.any { it.id.value == "speaker" } }
                    .map { it.displayName }
                    .toSet(),
                viewModel.names().toSet(),
            )
            viewModel.onEvent(DeveloperNetworkEvent.FilterSelected(PeopleFilter.OpenToWork))
            assertEquals(
                Fixtures.members
                    .filter { it.openToWork }
                    .map { it.displayName }
                    .toSet(),
                viewModel.names().toSet(),
            )
            viewModel.onEvent(DeveloperNetworkEvent.FilterSelected(PeopleFilter.Everyone))

            assertEquals(
                listOf("mentor", "speaker", "open_to_work", "everyone").map { Tracked("people_filter_selected", mapOf("filter" to it)) },
                analytics.events,
            )
        }

    @Test
    fun `member rows carry the overline built from tags, open to work and shared topics`() =
        runTest {
            val viewModel = viewModel()

            val faith = viewModel.members.asSnapshot().first { it.id == Fixtures.faith.id }

            assertEquals(Fixtures.faith.displayName, faith.name)
            assertEquals(Fixtures.faith.headline, faith.headline)
            assertTrue(faith.overline.orEmpty().startsWith("MENTOR") || faith.overline.orEmpty().contains("MENTOR"))
        }

    @Test
    fun `the default sections hide with a query or a filter and return on clear`() =
        runTest {
            val viewModel = viewModel()
            assertTrue(viewModel.state.value.showDefaultSections)

            viewModel.onEvent(DeveloperNetworkEvent.QueryChanged("faith"))
            assertEquals(false, viewModel.state.value.showDefaultSections)
            viewModel.onEvent(DeveloperNetworkEvent.ClearSearch)
            assertTrue(viewModel.state.value.showDefaultSections)

            viewModel.onEvent(DeveloperNetworkEvent.FilterSelected(PeopleFilter.OpenToWork))
            assertEquals(false, viewModel.state.value.showDefaultSections)
            viewModel.onEvent(DeveloperNetworkEvent.ClearSearch)
            assertEquals(PeopleFilter.Everyone, viewModel.state.value.filter)
            assertEquals("", viewModel.state.value.query)
            assertTrue(viewModel.state.value.showDefaultSections)
        }

    @Test
    fun `retry after a failed read brings the network and the directory back`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(readFailure = DomainError.Network))
            val viewModel = viewModel(conditions = conditions)
            assertEquals(NetworkSection.Hidden, viewModel.state.value.network)

            conditions.set(FakeConditionsState())
            viewModel.onEvent(DeveloperNetworkEvent.Retry)

            assertIs<NetworkSection.Card>(viewModel.state.value.network)
            assertEquals(Fixtures.members.size - 1, viewModel.names().size)
        }

    @Test
    fun `clearing the search resets the query and filter and restores the directory`() =
        runTest {
            val viewModel = viewModel()
            viewModel.onEvent(DeveloperNetworkEvent.FilterSelected(PeopleFilter.OpenToWork))
            viewModel.onEvent(DeveloperNetworkEvent.QueryChanged("faith"))
            advanceTimeBy(301)
            assertEquals(false, viewModel.state.value.showDefaultSections)

            viewModel.onEvent(DeveloperNetworkEvent.ClearSearch)
            advanceTimeBy(301)

            assertEquals("", viewModel.state.value.query)
            assertEquals(PeopleFilter.Everyone, viewModel.state.value.filter)
            assertTrue(viewModel.state.value.showDefaultSections)
            assertEquals(Fixtures.members.size - 1, viewModel.names().size)
        }

    @Test
    fun `the network card counts connections and shared topics and lists up to six avatars`() =
        runTest {
            val session = FakeSession()
            val viewModel = viewModel(session = session)
            val network = (FakeConnectionRepository(session).observeNetwork().first() as DomainResult.Success).value

            val card = assertIs<NetworkSection.Card>(viewModel.state.value.network)

            assertEquals(3, card.connectionCount)
            assertEquals(network.sharedTopicCount, card.sharedTopicCount)
            assertEquals(3, card.avatars.size)
            assertEquals(3, card.map.layout.nodes.size)
            assertEquals("Amani", card.map.firstNames[Fixtures.amani.id])
            assertEquals(false, card.expanded)
            assertEquals(false, viewModel.state.value.isNewMember)
        }

    @Test
    fun `the viewer's avatar reaches the map model`() =
        runTest {
            val card = assertIs<NetworkSection.Card>(viewModel().state.value.network)

            assertEquals(Fixtures.me.avatarUrl, card.map.viewerAvatarUrl)
            assertNotNull(card.map.viewerAvatarUrl)
        }

    @Test
    fun `a member with no connections is new and gets no card`() =
        runTest {
            val viewModel = viewModel(connections = emptyList())

            assertEquals(NetworkSection.NewMember, viewModel.state.value.network)
            assertTrue(viewModel.state.value.isNewMember)
        }

    @Test
    fun `toggling the map expands and collapses the card`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onEvent(DeveloperNetworkEvent.ToggleMap)
            assertTrue(assertIs<NetworkSection.Card>(viewModel.state.value.network).expanded)
            viewModel.onEvent(DeveloperNetworkEvent.ToggleMap)
            assertEquals(false, assertIs<NetworkSection.Card>(viewModel.state.value.network).expanded)
        }

    @Test
    fun `a guest has no card and no suggestions`() =
        runTest {
            val viewModel = viewModel(session = FakeSession(AuthDomain.Guest))

            assertEquals(NetworkSection.Hidden, viewModel.state.value.network)
            assertEquals(emptyList(), viewModel.state.value.suggestions)
            assertTrue(viewModel.state.value.guest)
        }

    @Test
    fun `suggestions are people the viewer is not connected to, with their first tag and shared topics`() =
        runTest {
            val viewModel = viewModel()

            val suggestions = viewModel.state.value.suggestions
            val connected = setOf(Fixtures.brian.id, Fixtures.faith.id, Fixtures.amani.id, Fixtures.me.id)

            assertTrue(suggestions.isNotEmpty())
            assertTrue(suggestions.none { it.id in connected })
            assertTrue(suggestions.none { it.requested })
            val achieng = suggestions.first { it.id == Fixtures.achieng.id }
            assertEquals(
                Fixtures.achieng.tags
                    .first()
                    .label
                    .uppercase(),
                achieng.overline,
            )
        }

    @Test
    fun `two waiting requests show the banner naming the first requester`() =
        runTest {
            val viewModel = viewModel(requests = requests(Fixtures.kevin, Fixtures.achieng))

            assertEquals(
                RequestsBannerModel(count = 2, firstName = Fixtures.kevin.displayName.substringBefore(" "), avatarUrl = Fixtures.kevin.avatarUrl),
                viewModel.state.value.requestsBanner,
            )
        }

    @Test
    fun `no banner with no requests, on a failed read, or for a guest`() =
        runTest {
            assertNull(viewModel().state.value.requestsBanner)
            val failing = FakeConditions(FakeConditionsState(readFailure = DomainError.Network))
            assertNull(viewModel(requests = requests(Fixtures.kevin), conditions = failing).state.value.requestsBanner)
            assertNull(viewModel(session = FakeSession(AuthDomain.Guest), requests = requests(Fixtures.kevin)).state.value.requestsBanner)
        }

    @Test
    fun `tapping the banner opens the connection requests`() =
        runTest {
            val viewModel = viewModel(requests = requests(Fixtures.kevin))

            viewModel.onEvent(DeveloperNetworkEvent.RequestsBannerTapped)

            assertEquals(DeveloperNetworkEffect.OpenConnectionRequests, viewModel.effects.flow.first())
        }

    @Test
    fun `connect opens the sheet for the suggestion and cancel closes it`() =
        runTest {
            val viewModel = viewModel()
            val target =
                viewModel.state.value.suggestions
                    .first()

            viewModel.onEvent(DeveloperNetworkEvent.Connect(target.id))

            assertEquals(ConnectSheetModel(note = "", sending = false, failed = false), viewModel.state.value.connectSheet)
            assertEquals(target, viewModel.state.value.connectTarget)
            assertFalse(
                viewModel.state.value.suggestions
                    .first { it.id == target.id }
                    .requested,
            )

            viewModel.onEvent(DeveloperNetworkEvent.CancelSheet)

            assertNull(viewModel.state.value.connectSheet)
            assertNull(viewModel.state.value.connectTarget)
        }

    @Test
    fun `sending marks the suggestion requested, closes the sheet and logs the suggestion source`() =
        runTest {
            val analytics = RecordingAnalytics()
            val requestRepository = requestRepository()
            val viewModel = viewModel(analytics = analytics, requestRepository = requestRepository)
            val target =
                viewModel.state.value.suggestions
                    .first()

            viewModel.onEvent(DeveloperNetworkEvent.Connect(target.id))
            viewModel.onEvent(DeveloperNetworkEvent.NoteChanged("  Loved your talk  "))
            viewModel.onEvent(DeveloperNetworkEvent.SendRequest)

            assertTrue(
                viewModel.state.value.suggestions
                    .first { it.id == target.id }
                    .requested,
            )
            assertNull(viewModel.state.value.connectSheet)
            assertEquals(listOf(target.id to "Loved your talk"), requestRepository.sent)
            assertEquals(
                DeveloperNetworkEffect.RequestSent(
                    Fixtures.members
                        .first { it.id == target.id }
                        .displayName
                        .substringBefore(" "),
                ),
                viewModel.effects.flow.first(),
            )
            assertEquals(
                listOf(Tracked("connection_request_sent", mapOf("member_id" to target.id.value, "source" to "suggestion"))),
                analytics.events,
            )
        }

    @Test
    fun `offline, sending closes the sheet and marks the suggestion requested`() =
        runTest {
            val viewModel = viewModel(conditions = FakeConditions(FakeConditionsState(offline = true)))
            val target =
                viewModel.state.value.suggestions
                    .first()
            viewModel.onEvent(DeveloperNetworkEvent.Connect(target.id))

            viewModel.onEvent(DeveloperNetworkEvent.SendRequest)

            assertNull(viewModel.state.value.connectSheet)
            assertTrue(
                viewModel.state.value.suggestions
                    .first { it.id == target.id }
                    .requested,
            )
        }

    @Test
    fun `a member tapping quick connect opens it`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onEvent(DeveloperNetworkEvent.QuickConnectTapped)

            assertEquals(DeveloperNetworkEffect.OpenQuickConnect, viewModel.effects.flow.first())
        }

    @Test
    fun `a guest tapping quick connect is asked to sign in`() =
        runTest {
            val viewModel = viewModel(session = FakeSession(AuthDomain.Guest))

            viewModel.onEvent(DeveloperNetworkEvent.QuickConnectTapped)

            assertEquals(DeveloperNetworkEffect.SignInToConnect, viewModel.effects.flow.first())
        }

    @Test
    fun `a guest connecting is asked to sign in and no sheet opens`() =
        runTest {
            val viewModel = viewModel(session = FakeSession(AuthDomain.Guest))

            viewModel.onEvent(DeveloperNetworkEvent.Connect(Fixtures.kevin.id))

            assertEquals(DeveloperNetworkEffect.SignInToConnect, viewModel.effects.flow.first())
            assertNull(viewModel.state.value.connectSheet)
        }

    @Test
    fun `a failed send keeps the sheet and the note and marks it failed`() =
        runTest {
            val analytics = RecordingAnalytics()
            val conditions = FakeConditions()
            val viewModel = viewModel(analytics = analytics, conditions = conditions)
            val target =
                viewModel.state.value.suggestions
                    .first()
            viewModel.onEvent(DeveloperNetworkEvent.Connect(target.id))
            viewModel.onEvent(DeveloperNetworkEvent.NoteChanged("Hello"))
            conditions.set(FakeConditionsState(writeFailure = DomainError.Network))

            viewModel.onEvent(DeveloperNetworkEvent.SendRequest)

            assertEquals(ConnectSheetModel(note = "Hello", sending = false, failed = true), viewModel.state.value.connectSheet)
            assertFalse(
                viewModel.state.value.suggestions
                    .first { it.id == target.id }
                    .requested,
            )
            assertEquals(emptyList(), analytics.events)
        }

    @Test
    fun `opening a member selects the row and navigates`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onEvent(DeveloperNetworkEvent.OpenMember(Fixtures.faith.id))

            assertEquals(DeveloperNetworkEffect.NavigateToMember(Fixtures.faith.id), viewModel.effects.flow.first())
            assertEquals(Fixtures.faith.id.value, viewModel.state.value.selectedMemberId)
        }

    @Test
    fun `the screen follows the device being offline`() =
        runTest {
            val connectivity = FakeConnectivityMonitor(initial = false)
            val viewModel = viewModel(connectivity = connectivity)
            assertTrue(viewModel.state.value.offline)

            connectivity.set(true)

            assertEquals(false, viewModel.state.value.offline)
        }

    @Test
    fun `see all opens the viewer's connections`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onEvent(DeveloperNetworkEvent.SeeAllConnections)

            assertEquals(DeveloperNetworkEffect.OpenConnections, viewModel.effects.flow.first())
        }

    @Test
    fun `a blocked member leaves the lists and comes back when unblocked`() =
        runTest {
            val blocks = FakeBlockRepository(FakeSession())
            val viewModel = viewModel(blocks = blocks)
            val suggestion =
                viewModel.state.value.suggestions
                    .first()

            blocks.block(suggestion.id)
            assertFalse(suggestion.name in viewModel.names())
            assertFalse(
                viewModel.state.value.suggestions
                    .any { it.id == suggestion.id },
            )

            blocks.unblock(suggestion.id)
            assertTrue(suggestion.name in viewModel.names())
            assertTrue(
                viewModel.state.value.suggestions
                    .any { it.id == suggestion.id },
            )
        }

    @Test
    fun `networkMessage covers every branch`() {
        val error = LoadState.Error(IllegalStateException())
        val idle = LoadState.NotLoading(endOfPaginationReached = true)
        val everyone = PeopleFilter.Everyone

        assertNull(networkMessage(idle, 3, "", everyone, offline = false, guest = false))
        assertNull(networkMessage(error, 1, "", everyone, offline = true, guest = true))
        assertEquals(NetworkMessage.Loading, networkMessage(LoadState.Loading, 0, "", everyone, offline = false, guest = false))
        assertEquals(NetworkMessage.NoResults("kmp"), networkMessage(idle, 0, " kmp ", everyone, offline = false, guest = false))
        assertEquals(NetworkMessage.NoResultsForFilter, networkMessage(idle, 0, "", PeopleFilter.OpenToWork, offline = false, guest = false))
        assertEquals(NetworkMessage.Error, networkMessage(error, 0, "", everyone, offline = false, guest = false))
        assertEquals(NetworkMessage.Offline, networkMessage(error, 0, "", everyone, offline = true, guest = false))
        assertEquals(NetworkMessage.Guest, networkMessage(error, 0, "", everyone, offline = true, guest = true))
    }

    private fun requestRepository(
        session: FakeSession = FakeSession(),
        requests: ConnectionRequestsDomain = ConnectionRequestsDomain(received = emptyList(), sentCount = 0),
        conditions: FakeConditions = FakeConditions(),
    ) = FakeConnectionRequestRepository(session, requests = requests, conditions = conditions)

    private fun requests(vararg senders: Member) =
        ConnectionRequestsDomain(
            received = senders.map { ConnectionRequestDomain(it, note = null, sentAt = Instant.parse("2027-01-30T09:00:00Z"), sharedTopics = emptyList()) },
            sentCount = 0,
        )

    private suspend fun DeveloperNetworkViewModel.names(): List<String> = members.asSnapshot().map { it.name }

    private fun viewModel(
        session: FakeSession = FakeSession(),
        analytics: Analytics = RecordingAnalytics(),
        conditions: FakeConditions = FakeConditions(),
        connectivity: FakeConnectivityMonitor = FakeConnectivityMonitor(),
        connections: List<Connection> = Fixtures.connections,
        requests: ConnectionRequestsDomain = ConnectionRequestsDomain(received = emptyList(), sentCount = 0),
        requestRepository: FakeConnectionRequestRepository = requestRepository(session, requests, conditions),
        blocks: FakeBlockRepository = FakeBlockRepository(session),
    ): DeveloperNetworkViewModel {
        val connectionRepository: ConnectionRepository =
            FakeConnectionRepository(session, connections = connections, conditions = conditions)
        return DeveloperNetworkViewModel(
            memberRepository =
                FakeMemberRepository(
                    session,
                    conditions = conditions,
                    connectedIds = { connections.mapTo(HashSet()) { it.member.id } },
                ),
            connections = connectionRepository,
            connectionRequests = requestRepository,
            blocks = blocks,
            topics = FakeTopicRepository(session),
            auth = FakeAuthRepository(session),
            analytics = analytics,
            connectivity = connectivity,
        ).also { it.onEvent(DeveloperNetworkEvent.LabelsResolved(labels)) }
    }
}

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
