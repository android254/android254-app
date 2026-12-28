package ke.kotlinke.android254.navigation.notifications.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.auth.AuthRepository
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.repository.NotificationRepository
import ke.kotlinke.android254.core.platform.push.PushArrivals
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class UnreadNotificationsViewModel(
    private val notificationRepository: NotificationRepository,
    authRepository: AuthRepository,
    pushArrivals: PushArrivals,
) : Android254ViewModel<UnreadNotificationsUiState, UnreadNotificationsEvent, UnreadNotificationsEffect>(
        UnreadNotificationsUiState(),
    ) {
    private val auth = authRepository.auth.distinctUntilChanged()
    private val refreshCount = MutableStateFlow(0)

    init {
        viewModelScope.launch {
            combine(auth, notificationRepository.observeUnreadCount()) { auth, count ->
                auth is AuthDomain.SignedIn && count > 0
            }.collect { hasUnread -> setState { copy(hasUnread = hasUnread) } }
        }
        viewModelScope.launch {
            combine(auth, refreshCount, ::Pair).collectLatest { (auth, count) ->
                if (auth is AuthDomain.SignedIn && count > 0) {
                    notificationRepository.refresh()
                }
            }
        }
        viewModelScope.launch {
            pushArrivals.arrivals.collect { refreshCount.update { it + 1 } }
        }
    }

    override fun onEvent(event: UnreadNotificationsEvent) {
        when (event) {
            UnreadNotificationsEvent.AppForegrounded -> refreshCount.update { it + 1 }
        }
    }
}
