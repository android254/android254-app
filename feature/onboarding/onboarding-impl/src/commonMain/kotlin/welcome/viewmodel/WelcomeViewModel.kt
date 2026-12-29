package ke.kotlinke.android254.feature.onboarding.impl.welcome.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.analytics.Analytics
import ke.kotlinke.android254.core.domain.auth.AuthRepository
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.legal.LegalLinksReader
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.getOrNull
import ke.kotlinke.android254.core.domain.result.onFailure
import ke.kotlinke.android254.core.domain.result.onSuccess
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import ke.kotlinke.android254.feature.onboarding.api.AuthCallback
import ke.kotlinke.android254.feature.onboarding.api.AuthCallbackInbox
import ke.kotlinke.android254.feature.onboarding.impl.analytics.OnboardingEvents
import ke.kotlinke.android254.feature.onboarding.impl.analytics.trackOnboarding
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class WelcomeViewModel(
    private val authRepository: AuthRepository,
    private val callbackInbox: AuthCallbackInbox,
    private val analytics: Analytics,
    legalLinksReader: LegalLinksReader,
) : Android254ViewModel<WelcomeUiState, WelcomeEvent, WelcomeEffect>(
        WelcomeUiState(legalLinks = legalLinksReader.readLegalLinks().getOrNull()),
    ) {
    init {
        viewModelScope.launch {
            authRepository.auth
                .flatMapLatest { auth ->
                    when (auth) {
                        AuthDomain.SignedOut -> callbackInbox.callbacks
                        else -> emptyFlow()
                    }
                }.collect(::onCallback)
        }
    }

    override fun onEvent(event: WelcomeEvent) {
        when (event) {
            WelcomeEvent.ContinueWithGithub -> startGithubSignIn()
            WelcomeEvent.ExploreAsGuest -> continueAsGuest()
        }
    }

    private fun startGithubSignIn() {
        if (state.value.busy) {
            return
        }
        trackGithub(OnboardingEvents.SIGN_IN_STARTED)
        viewModelScope.launch {
            authRepository
                .githubSignInUrl()
                .onSuccess { url -> sendEffect(WelcomeEffect.OpenSignIn(url)) }
                .onFailure(::failGithubSignIn)
        }
    }

    private suspend fun onCallback(callback: AuthCallback) {
        when (callback) {
            is AuthCallback.Code -> completeGithubSignIn(callback.code)
            AuthCallback.AccountExists, is AuthCallback.Error -> failGithubSignIn()
        }
    }

    private suspend fun completeGithubSignIn(code: String) {
        setState { copy(signingIn = true) }
        authRepository
            .completeGithubSignIn(code)
            .onSuccess { trackGithub(OnboardingEvents.SIGN_IN_SUCCEEDED) }
            .onFailure(::failGithubSignIn)
        setState { copy(signingIn = false) }
    }

    private fun failGithubSignIn(error: DomainError? = null) {
        trackGithub(OnboardingEvents.SIGN_IN_FAILED)
        showFailure(error, whenOffline = WelcomeMessage.GithubUnreachable, otherwise = WelcomeMessage.SignInFailed)
    }

    private fun showFailure(
        error: DomainError?,
        whenOffline: WelcomeMessage,
        otherwise: WelcomeMessage,
    ) {
        sendEffect(WelcomeEffect.ShowError(whenOffline.takeIf { error == DomainError.Network } ?: otherwise))
    }

    private fun trackGithub(event: String) {
        analytics.trackOnboarding(event, OnboardingEvents.PROVIDER to OnboardingEvents.PROVIDER_GITHUB)
    }

    private fun continueAsGuest() {
        if (state.value.busy) {
            return
        }
        viewModelScope.launch {
            setState { copy(continuingAsGuest = true) }
            authRepository
                .continueAsGuest()
                .onSuccess { analytics.trackOnboarding(OnboardingEvents.GUEST_CONTINUED) }
                .onFailure { showFailure(it, whenOffline = WelcomeMessage.GuestUnreachable, otherwise = WelcomeMessage.GuestFailed) }
            setState { copy(continuingAsGuest = false) }
        }
    }
}
