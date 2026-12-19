package ke.kotlinke.android254.navigation.root.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.auth.AuthRepository
import ke.kotlinke.android254.core.domain.onboarding.OnboardingRepository
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class RootGateViewModel(
    private val authRepository: AuthRepository,
    private val onboardingRepository: OnboardingRepository,
) : Android254ViewModel<RootGateUiState, RootGateEvent, RootGateEffect>(RootGateUiState()) {
    init {
        viewModelScope.launch {
            combine(authRepository.auth, onboardingRepository.onboardingDone, ::rootDestination).collect { destination ->
                setState { copy(destination = destination) }
            }
        }
    }

    override fun onEvent(event: RootGateEvent) = Unit
}
