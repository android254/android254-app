package ke.kotlinke.android254.feature.onboarding.impl.welcome.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.auth.AuthRepository
import ke.kotlinke.android254.core.domain.result.onFailure
import ke.kotlinke.android254.core.domain.result.onSuccess
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import ke.kotlinke.android254.feature.onboarding.api.AuthCallback
import ke.kotlinke.android254.feature.onboarding.api.AuthCallbackInbox
import kotlinx.coroutines.launch

class WelcomeViewModel(
    private val authRepository: AuthRepository,
    private val callbackInbox: AuthCallbackInbox,
) : Android254ViewModel<WelcomeUiState, WelcomeEvent, WelcomeEffect>(WelcomeUiState()) {
    init {
        viewModelScope.launch {
            callbackInbox.callbacks.collect(::onCallback)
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
        viewModelScope.launch {
            authRepository
                .githubSignInUrl()
                .onSuccess { url -> sendEffect(WelcomeEffect.OpenSignIn(url)) }
                .onFailure { sendEffect(WelcomeEffect.ShowError(WelcomeMessage.GithubFailed)) }
        }
    }

    private suspend fun onCallback(callback: AuthCallback) {
        when (callback) {
            is AuthCallback.Code -> completeGithubSignIn(callback.code)
            is AuthCallback.Error -> sendEffect(WelcomeEffect.ShowError(WelcomeMessage.GithubFailed))
        }
    }

    private suspend fun completeGithubSignIn(code: String) {
        setState { copy(signingIn = true) }
        authRepository
            .completeGithubSignIn(code)
            .onFailure { sendEffect(WelcomeEffect.ShowError(WelcomeMessage.GithubFailed)) }
        setState { copy(signingIn = false) }
    }

    private fun continueAsGuest() {
        if (state.value.busy) {
            return
        }
        viewModelScope.launch {
            setState { copy(continuingAsGuest = true) }
            authRepository
                .continueAsGuest()
                .onFailure { sendEffect(WelcomeEffect.ShowError(WelcomeMessage.GuestFailed)) }
            setState { copy(continuingAsGuest = false) }
        }
    }
}
