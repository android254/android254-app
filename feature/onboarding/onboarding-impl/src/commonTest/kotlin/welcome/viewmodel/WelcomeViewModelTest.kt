package ke.kotlinke.android254.feature.onboarding.impl.welcome.viewmodel

import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.getOrNull
import ke.kotlinke.android254.core.testing.analytics.RecordingAnalytics
import ke.kotlinke.android254.core.testing.analytics.RecordingAnalytics.Call
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fakes.FakeAuthRepository
import ke.kotlinke.android254.core.testing.fakes.FakeLegalLinksReader
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import ke.kotlinke.android254.feature.onboarding.api.AuthCallback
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
import kotlin.test.assertNull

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

    private val analytics = RecordingAnalytics()

    private val legalLinks = FakeLegalLinksReader()

    private fun viewModel() = WelcomeViewModel(repository, inbox, analytics, legalLinks)

    private val github = mapOf("variant" to "B", "provider" to "github")

    @Test
    fun `the legal links are shown when the build has them`() {
        assertEquals(legalLinks.readLegalLinks().getOrNull(), viewModel().state.value.legalLinks)

        legalLinks.failWith = DomainError.NotFound

        assertNull(viewModel().state.value.legalLinks)
    }

    @Test
    fun `a GitHub sign-in is tracked from start to success`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onEvent(WelcomeEvent.ContinueWithGithub)
            viewModel.effects.flow.first()
            inbox.handle("android254://auth/callback?code=abc")

            assertEquals(
                listOf(Call.Track("sign_in_started", github), Call.Track("sign_in_succeeded", github)),
                analytics.calls,
            )
        }

    @Test
    fun `a guest's callback is left for the screen that started it`() =
        runTest {
            viewModel()
            session.set(AuthDomain.Guest)

            inbox.handle("android254://auth/callback?code=abc")

            assertEquals(AuthCallback.Code("abc"), inbox.callbacks.first())
            assertEquals(AuthDomain.Guest, session.state.value)
        }

    @Test
    fun `a GitHub sign-in that cannot start is tracked as failed`() =
        runTest {
            conditions.set(FakeConditionsState(offline = true))
            val viewModel = viewModel()

            viewModel.onEvent(WelcomeEvent.ContinueWithGithub)
            viewModel.effects.flow.first()

            assertEquals(
                listOf(Call.Track("sign_in_started", github), Call.Track("sign_in_failed", github)),
                analytics.calls,
            )
        }

    @Test
    fun `a GitHub error from the browser is tracked as failed`() =
        runTest {
            val viewModel = viewModel()

            inbox.handle("android254://auth/callback?error=access_denied")
            viewModel.effects.flow.first()

            assertEquals(listOf(Call.Track("sign_in_failed", github)), analytics.calls)
        }

    @Test
    fun `continuing as a guest is tracked, a failed guest session is not`() =
        runTest {
            viewModel().onEvent(WelcomeEvent.ExploreAsGuest)
            assertEquals(listOf(Call.Track("guest_continued", mapOf("variant" to "B"))), analytics.calls)

            session.set(AuthDomain.SignedOut)
            conditions.set(FakeConditionsState(offline = true))
            viewModel().onEvent(WelcomeEvent.ExploreAsGuest)

            assertEquals(1, analytics.calls.size)
        }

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

            assertEquals(WelcomeEffect.ShowError(WelcomeMessage.GithubUnreachable), viewModel.effects.flow.first())
            assertEquals(AuthDomain.SignedOut, repository.auth.first())
            assertFalse(viewModel.state.value.busy)
        }

    @Test
    fun `an exchange the server refuses says the sign-in failed`() =
        runTest {
            conditions.set(FakeConditionsState(writeFailure = DomainError.Unknown(null)))
            val viewModel = viewModel()

            inbox.handle("android254://auth/callback?code=abc")

            assertEquals(WelcomeEffect.ShowError(WelcomeMessage.SignInFailed), viewModel.effects.flow.first())
        }

    @Test
    fun `a callback error says the sign-in failed`() =
        runTest {
            val viewModel = viewModel()

            inbox.handle("android254://auth/callback?error=access_denied")

            assertEquals(WelcomeEffect.ShowError(WelcomeMessage.SignInFailed), viewModel.effects.flow.first())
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

            assertEquals(WelcomeEffect.ShowError(WelcomeMessage.GuestUnreachable), viewModel.effects.flow.first())
            assertEquals(AuthDomain.SignedOut, repository.auth.first())

            conditions.set(FakeConditionsState(writeFailure = DomainError.Unknown(null)))
            viewModel.onEvent(WelcomeEvent.ExploreAsGuest)
            assertEquals(WelcomeEffect.ShowError(WelcomeMessage.GuestFailed), viewModel.effects.flow.first())
        }
}
