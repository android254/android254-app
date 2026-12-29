package ke.kotlinke.android254.feature.people.impl.connections.viewmodel

import androidx.paging.testing.asSnapshot
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.testing.connectivity.FakeConnectivityMonitor
import ke.kotlinke.android254.core.testing.fakes.FakeConnectionRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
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
import kotlin.test.assertTrue

class ConnectionsViewModelTest {
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `every connection is listed, newest first`() =
        runTest {
            val viewModel = ConnectionsViewModel(FakeConnectionRepository(FakeSession()), FakeConnectivityMonitor())

            val expected = Fixtures.connections.sortedByDescending { it.connectedAt }.map { it.member.displayName }
            assertEquals(expected, viewModel.connections.asSnapshot().map { it.name })
        }

    @Test
    fun `opening a connection goes to their profile`() =
        runTest {
            val viewModel = ConnectionsViewModel(FakeConnectionRepository(FakeSession()), FakeConnectivityMonitor())

            viewModel.onEvent(ConnectionsEvent.OpenMember(MemberId("member-brian")))

            assertEquals(ConnectionsEffect.NavigateToMember(MemberId("member-brian")), viewModel.effects.flow.first())
        }

    @Test
    fun `the screen knows when the phone is offline`() =
        runTest {
            val viewModel = ConnectionsViewModel(FakeConnectionRepository(FakeSession()), FakeConnectivityMonitor(initial = false))

            assertTrue(viewModel.state.value.offline)
        }
}
