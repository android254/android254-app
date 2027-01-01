package ke.kotlinke.android254.feature.events.impl.detail.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.auth.AuthRepository
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.result.onFailure
import ke.kotlinke.android254.core.domain.result.onSuccess
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import ke.kotlinke.android254.feature.onboarding.api.AuthCallback
import ke.kotlinke.android254.feature.onboarding.api.AuthCallbackInbox
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class RsvpSignInViewModel(
    private val authRepository: AuthRepository,
    private val callbackInbox: AuthCallbackInbox,
) : Android254ViewModel<RsvpSignInUiState, RsvpSignInEvent, RsvpSignInEffect>(RsvpSignInUiState()) {
    private val onScreen = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            combine(authRepository.auth, onScreen) { auth, visible -> visible && auth == AuthDomain.Guest }
                .distinctUntilChanged()
                .flatMapLatest { listening ->
                    when (listening) {
                        true -> callbackInbox.callbacks
                        false -> emptyFlow()
                    }
                }.collect(::onCallback)
        }
    }

    override fun onEvent(event: RsvpSignInEvent) {
        when (event) {
            RsvpSignInEvent.Shown -> onScreen.value = true
            RsvpSignInEvent.Hidden -> onScreen.value = false
            RsvpSignInEvent.SignInNeeded -> setState { copy(asking = !signingIn) }
            RsvpSignInEvent.SignInClicked -> linkGithub()
            RsvpSignInEvent.Dismissed -> setState { copy(asking = false) }
        }
    }

    private fun linkGithub() {
        if (state.value.signingIn) {
            return
        }
        viewModelScope.launch {
            signingIn { authRepository.githubLinkUrl().onSuccess(::openSignIn) }
        }
    }

    private suspend fun onCallback(callback: AuthCallback) {
        when (callback) {
            is AuthCallback.Code -> signingIn { authRepository.completeGithubSignIn(callback.code) }
            AuthCallback.AccountExists -> signingIn { authRepository.githubSignInUrl().onSuccess(::openSignIn) }
            is AuthCallback.Error -> sendEffect(RsvpSignInEffect.SignInFailed)
        }
    }

    private suspend fun <T> signingIn(action: suspend () -> DomainResult<T>) {
        setState { copy(signingIn = true) }
        action().onFailure { sendEffect(RsvpSignInEffect.SignInFailed) }
        setState { copy(asking = false, signingIn = false) }
    }

    private fun openSignIn(url: String) {
        sendEffect(RsvpSignInEffect.OpenSignIn(url))
    }
}
