package ke.kotlinke.android254.feature.notifications.impl.inbox.viewmodel

import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import ke.kotlinke.android254.core.domain.auth.AuthRepository
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.repository.NotificationRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.onFailure
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import ke.kotlinke.android254.feature.notifications.api.NotificationDestinations
import ke.kotlinke.android254.feature.notifications.impl.inbox.NotificationRow
import ke.kotlinke.android254.feature.notifications.impl.inbox.toRows
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.time.Clock

class NotificationsViewModel(
    private val notificationRepository: NotificationRepository,
    private val destinations: NotificationDestinations,
    private val clock: Clock,
    authRepository: AuthRepository,
) : Android254ViewModel<NotificationsUiState, NotificationsEvent, NotificationsEffect>(NotificationsUiState()) {
    private val auth = authRepository.auth.distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    val notifications: Flow<PagingData<NotificationRow>> =
        combine(auth, state.map { it.filter }.distinctUntilChanged(), ::Pair)
            .flatMapLatest { (auth, filter) ->
                when (auth) {
                    is AuthDomain.SignedIn -> {
                        notificationRepository
                            .observeNotifications(filter.category)
                            .map { page -> page.toRows(clock.now(), destinations) }
                    }

                    AuthDomain.Guest, AuthDomain.SignedOut -> {
                        emptyFlow()
                    }
                }
            }.cachedIn(viewModelScope)

    init {
        viewModelScope.launch {
            auth.collect { auth -> setState { copy(loading = false, guest = auth !is AuthDomain.SignedIn) } }
        }
        viewModelScope.launch {
            notificationRepository.observeUnreadCount().collect { count -> setState { copy(unreadCount = count) } }
        }
    }

    override fun onEvent(event: NotificationsEvent) {
        when (event) {
            is NotificationsEvent.FilterPicked -> setState { copy(filter = event.filter) }
            is NotificationsEvent.NotificationClicked -> open(event.item)
            NotificationsEvent.MarkAllReadClicked -> markAllRead()
            is NotificationsEvent.PullRefreshFailed -> showFailure(event.offline, NotificationsMessage.RefreshFailed)
            NotificationsEvent.SignInClicked -> sendEffect(NotificationsEffect.OpenSignIn)
        }
    }

    private fun open(item: NotificationRow.Item) {
        item.key?.let { sendEffect(NotificationsEffect.Navigate(it)) }
        if (item.unread) {
            viewModelScope.launch { notificationRepository.markRead(item.id) }
        }
    }

    private fun markAllRead() {
        if (state.value.markingAllRead) {
            return
        }
        setState { copy(markingAllRead = true) }
        viewModelScope.launch {
            notificationRepository
                .markAllRead()
                .onFailure { showFailure(offline = it == DomainError.Network, NotificationsMessage.MarkAllReadFailed) }
            setState { copy(markingAllRead = false) }
        }
    }

    private fun showFailure(
        offline: Boolean,
        whenOffline: NotificationsMessage,
    ) {
        sendEffect(NotificationsEffect.ShowMessage(whenOffline.takeIf { offline } ?: NotificationsMessage.ServerFailed))
    }
}
