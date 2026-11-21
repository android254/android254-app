package ke.kotlinke.android254.navigation.root.viewmodel

import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.testing.fakes.FakeAuthRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class RootGateViewModelTest {
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun destinationFor(session: FakeSession): RootDestination = RootGateViewModel(FakeAuthRepository(session)).state.value.destination

    @Test
    fun `a signed-out viewer sees Welcome`() {
        assertEquals(RootDestination.Welcome, destinationFor(FakeSession(AuthDomain.SignedOut)))
    }

    @Test
    fun `guests and members go to the app`() {
        assertEquals(RootDestination.App, destinationFor(FakeSession(AuthDomain.Guest)))
        assertEquals(RootDestination.App, destinationFor(FakeSession(AuthDomain.SignedIn(Fixtures.me.id))))
    }

    @Test
    fun `signing out moves the gate back to Welcome`() {
        val session = FakeSession(AuthDomain.Guest)
        val viewModel = RootGateViewModel(FakeAuthRepository(session))
        assertEquals(RootDestination.App, viewModel.state.value.destination)

        session.set(AuthDomain.SignedOut)

        assertEquals(RootDestination.Welcome, viewModel.state.value.destination)
    }
}
