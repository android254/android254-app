package ke.kotlinke.android254.feature.onboarding.impl.welcome.viewmodel

import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fakes.FakeAuthRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import ke.kotlinke.android254.feature.onboarding.impl.callback.AuthCallbackInboxImpl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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

@OptIn(ExperimentalCoroutinesApi::class)
class WelcomeViewModelTest {
    private val session = FakeSession(AuthDomain.SignedOut)
    private val conditions = FakeConditions()
    private val repository = FakeAuthRepository(session, conditions)
    private val inbox = AuthCallbackInboxImpl()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = WelcomeViewModel(repository, inbox)

    @Test
    fun `continue with GitHub opens the sign-in url`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onEvent(WelcomeEvent.ContinueWithGithub)

            val effect = assertIs<WelcomeEffect.OpenSignIn>(viewModel.effects.flow.first())
            assertEquals(FakeAuthRepository.SIGN_IN_URL, effect.url)
        }

    @Test
    fun `a callback code signs the member in`() =
        runTest {
            val viewModel = viewModel()

            inbox.handle("android254://auth/callback?code=abc")

            assertEquals(AuthDomain.SignedIn(Fixtures.me.id), repository.auth.first())
            assertFalse(viewModel.state.value.busy)
        }

    @Test
    fun `a failed exchange shows the GitHub error and leaves the viewer signed out`() =
        runTest {
            conditions.set(FakeConditionsState(writeFailure = DomainError.Network))
            val viewModel = viewModel()

            inbox.handle("android254://auth/callback?code=abc")

            assertEquals(WelcomeEffect.ShowError(WelcomeMessage.GithubFailed), viewModel.effects.flow.first())
            assertEquals(AuthDomain.SignedOut, repository.auth.first())
            assertFalse(viewModel.state.value.busy)
        }

    @Test
    fun `a callback error shows the GitHub error`() =
        runTest {
            val viewModel = viewModel()

            inbox.handle("android254://auth/callback?error=access_denied")

            assertEquals(WelcomeEffect.ShowError(WelcomeMessage.GithubFailed), viewModel.effects.flow.first())
        }

    @Test
    fun `explore as a guest starts a guest session`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onEvent(WelcomeEvent.ExploreAsGuest)

            assertEquals(AuthDomain.Guest, repository.auth.first())
            assertFalse(viewModel.state.value.busy)
        }

    @Test
    fun `a failed guest session shows the guest error`() =
        runTest {
            conditions.set(FakeConditionsState(offline = true))
            val viewModel = viewModel()

            viewModel.onEvent(WelcomeEvent.ExploreAsGuest)

            assertEquals(WelcomeEffect.ShowError(WelcomeMessage.GuestFailed), viewModel.effects.flow.first())
            assertEquals(AuthDomain.SignedOut, repository.auth.first())
        }
}
