package ke.kotlinke.android254.navigation.root.viewmodel

import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.testing.fakes.FakeAuthRepository
import ke.kotlinke.android254.core.testing.fakes.FakeOnboardingRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class RootGateViewModelTest {
    private val member = AuthDomain.SignedIn(Fixtures.me.id)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(
        session: FakeSession,
        onboarding: FakeOnboardingRepository = FakeOnboardingRepository(),
    ) = RootGateViewModel(FakeAuthRepository(session), onboarding)

    @Test
    fun `a signed-out viewer sees Welcome whether or not onboarding is done`() {
        assertEquals(RootDestination.Welcome, rootDestination(AuthDomain.SignedOut, onboardingDone = false))
        assertEquals(RootDestination.Welcome, rootDestination(AuthDomain.SignedOut, onboardingDone = true))
    }

    @Test
    fun `a member who hasn't finished onboarding sees the steps`() {
        assertEquals(RootDestination.Onboarding, rootDestination(member, onboardingDone = false))
    }

    @Test
    fun `a member who has finished onboarding goes to the app`() {
        assertEquals(RootDestination.App, rootDestination(member, onboardingDone = true))
    }

    @Test
    fun `a guest goes straight to the app`() {
        assertEquals(RootDestination.App, rootDestination(AuthDomain.Guest, onboardingDone = false))
    }

    @Test
    fun `the gate shows the steps to a new member and the app once onboarding is complete`() =
        runTest {
            val onboarding = FakeOnboardingRepository()
            val viewModel = viewModel(FakeSession(member), onboarding)
            assertEquals(RootDestination.Onboarding, viewModel.state.value.destination)

            onboarding.completeOnboarding()

            assertEquals(RootDestination.App, viewModel.state.value.destination)
        }

    @Test
    fun `signing out moves the gate back to Welcome`() {
        val session = FakeSession(AuthDomain.Guest)
        val viewModel = viewModel(session)
        assertEquals(RootDestination.App, viewModel.state.value.destination)

        session.set(AuthDomain.SignedOut)

        assertEquals(RootDestination.Welcome, viewModel.state.value.destination)
    }
}
