package ke.kotlinke.android254.navigation.push.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.notifications.NotificationTargetParser
import ke.kotlinke.android254.core.domain.repository.NotificationRepository
import ke.kotlinke.android254.core.domain.result.getOrNull
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import ke.kotlinke.android254.feature.notifications.api.NotificationDestinations
import ke.kotlinke.android254.feature.notifications.api.NotificationsKey
import ke.kotlinke.android254.navigation.push.PushInbox
import ke.kotlinke.android254.navigation.push.TappedPush
import kotlinx.coroutines.launch

class TappedPushViewModel(
    private val targetParser: NotificationTargetParser,
    private val destinations: NotificationDestinations,
    private val notificationRepository: NotificationRepository,
    inbox: PushInbox,
) : Android254ViewModel<TappedPushUiState, TappedPushEvent, TappedPushEffect>(TappedPushUiState) {
    init {
        viewModelScope.launch { inbox.effects.flow.collect(::open) }
    }

    override fun onEvent(event: TappedPushEvent) = Unit

    private fun open(push: TappedPush) {
        val key = targetParser.parse(push.target).getOrNull()?.let(destinations::keyFor)
        sendEffect(TappedPushEffect.Navigate(key ?: NotificationsKey))
        viewModelScope.launch {
            notificationRepository.markRead(push.notificationId)
            notificationRepository.refresh()
        }
    }
}
