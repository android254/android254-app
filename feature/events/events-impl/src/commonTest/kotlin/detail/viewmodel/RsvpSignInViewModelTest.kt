package ke.kotlinke.android254.feature.events.impl.detail.viewmodel

import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fakes.FakeAuthRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import ke.kotlinke.android254.feature.onboarding.api.AuthCallback
import ke.kotlinke.android254.feature.onboarding.api.AuthCallbackInbox
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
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

class RsvpSignInViewModelTest {
    private val session = FakeSession(AuthDomain.Guest)
    private val conditions = FakeConditions()
    private val inbox = TestCallbackInbox()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `the prompt shows when sign-in is needed and closes on Not now`() {
        val viewModel = viewModel()

        viewModel.onEvent(RsvpSignInEvent.SignInNeeded)
        assertTrue(viewModel.state.value.asking)

        viewModel.onEvent(RsvpSignInEvent.Dismissed)
        assertFalse(viewModel.state.value.asking)
    }

    @Test
    fun `signing in opens the GitHub link page and closes the prompt`() =
        runTest {
            val viewModel = viewModel()
            viewModel.onEvent(RsvpSignInEvent.SignInNeeded)

            viewModel.onEvent(RsvpSignInEvent.SignInClicked)

            assertEquals(RsvpSignInEffect.OpenSignIn(FakeAuthRepository.LINK_URL), viewModel.effects.flow.first())
            assertEquals(RsvpSignInUiState(), viewModel.state.value)
        }

    @Test
    fun `a sign-in page that can't load says so and closes the prompt`() =
        runTest {
            conditions.set(FakeConditionsState(writeFailure = DomainError.Network))
            val viewModel = viewModel()
            viewModel.onEvent(RsvpSignInEvent.SignInNeeded)

            viewModel.onEvent(RsvpSignInEvent.SignInClicked)

            assertEquals(RsvpSignInEffect.SignInFailed, viewModel.effects.flow.first())
            assertEquals(RsvpSignInUiState(), viewModel.state.value)
        }

    @Test
    fun `a guest back from GitHub is signed in once the event is on screen`() {
        val viewModel = viewModel()

        inbox.send(AuthCallback.Code("abc"))
        assertEquals(AuthDomain.Guest, session.state.value)

        viewModel.onEvent(RsvpSignInEvent.Shown)
        assertEquals(AuthDomain.SignedIn(Fixtures.me.id), session.state.value)
    }

    @Test
    fun `a hidden event leaves the answer for the screen that is showing`() {
        val viewModel = viewModel()
        viewModel.onEvent(RsvpSignInEvent.Shown)
        viewModel.onEvent(RsvpSignInEvent.Hidden)

        inbox.send(AuthCallback.Code("abc"))

        assertEquals(AuthDomain.Guest, session.state.value)
    }

    @Test
    fun `a GitHub account that is already a member opens the normal sign-in`() =
        runTest {
            val viewModel = viewModel()
            viewModel.onEvent(RsvpSignInEvent.Shown)

            inbox.send(AuthCallback.AccountExists)

            assertEquals(RsvpSignInEffect.OpenSignIn(FakeAuthRepository.SIGN_IN_URL), viewModel.effects.flow.first())
        }

    @Test
    fun `a cancelled sign-in says it failed and stays a guest`() =
        runTest {
            val viewModel = viewModel()
            viewModel.onEvent(RsvpSignInEvent.Shown)

            inbox.send(AuthCallback.Error("access_denied"))

            assertEquals(RsvpSignInEffect.SignInFailed, viewModel.effects.flow.first())
            assertEquals(AuthDomain.Guest, session.state.value)
        }

    private fun viewModel() = RsvpSignInViewModel(FakeAuthRepository(session, conditions), inbox)

    private class TestCallbackInbox : AuthCallbackInbox {
        private val channel = Channel<AuthCallback>(Channel.BUFFERED)

        override val callbacks: Flow<AuthCallback> = channel.receiveAsFlow()

        override fun handle(uri: String): Boolean = false

        fun send(callback: AuthCallback) {
            channel.trySend(callback)
        }
    }
}
