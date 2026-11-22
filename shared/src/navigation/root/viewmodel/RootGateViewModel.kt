package ke.kotlinke.android254.navigation.root.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.auth.AuthRepository
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import kotlinx.coroutines.launch

class RootGateViewModel(
    private val authRepository: AuthRepository,
) : Android254ViewModel<RootGateUiState, RootGateEvent, RootGateEffect>(RootGateUiState()) {
    init {
        viewModelScope.launch {
            authRepository.auth.collect { auth ->
                setState { copy(destination = auth.toDestination()) }
            }
        }
    }

    override fun onEvent(event: RootGateEvent) = Unit

    private fun AuthDomain.toDestination(): RootDestination =
        when (this) {
            AuthDomain.SignedOut -> RootDestination.Welcome
            AuthDomain.Guest, is AuthDomain.SignedIn -> RootDestination.App
        }
}
