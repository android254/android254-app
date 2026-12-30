package ke.kotlinke.android254.feature.profile.impl.notificationsettings.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.notifications.NotificationSettingsRepository
import ke.kotlinke.android254.core.domain.notifications.models.NotificationSettingsDomain
import ke.kotlinke.android254.core.domain.repository.MemberRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.onFailure
import ke.kotlinke.android254.core.domain.result.onSuccess
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class NotificationSettingsViewModel(
    private val notificationSettingsRepository: NotificationSettingsRepository,
    private val memberRepository: MemberRepository,
) : Android254ViewModel<NotificationSettingsUiState, NotificationSettingsEvent, NotificationSettingsEffect>(
        NotificationSettingsUiState(),
    ) {
    private var loadJob: Job? = null

    init {
        viewModelScope.launch {
            memberRepository.observeMe().collect { me -> me.onSuccess { setState { copy(isOrganiser = it.isOrganiser) } } }
        }
        load()
    }

    override fun onEvent(event: NotificationSettingsEvent) {
        when (event) {
            is NotificationSettingsEvent.MeetupRemindersChanged -> save { copy(meetupReminders = event.on) }
            is NotificationSettingsEvent.EventsChanged -> save { copy(events = event.on) }
            is NotificationSettingsEvent.RsvpsChanged -> save { copy(rsvps = event.on) }
            is NotificationSettingsEvent.SavedSessionsChanged -> save { copy(savedSessions = event.on) }
            NotificationSettingsEvent.RetryClicked -> load()
        }
    }

    private fun load() {
        loadJob?.cancel()
        setState { copy(failed = false) }
        loadJob =
            viewModelScope.launch {
                notificationSettingsRepository.observeSettings().collect { result ->
                    result
                        .onSuccess { setState { copy(settings = it, failed = false) } }
                        .onFailure { error -> setState { copy(failed = settings == null, offline = error == DomainError.Network) } }
                }
            }
    }

    private fun save(change: NotificationSettingsDomain.() -> NotificationSettingsDomain) {
        val saved = state.value.settings
        if (saved == null || state.value.saving) {
            return
        }
        val changed = saved.change()
        setState { copy(settings = changed, saving = true) }
        viewModelScope.launch {
            notificationSettingsRepository.updateSettings(changed).onFailure {
                setState { copy(settings = saved) }
                sendEffect(NotificationSettingsEffect.ShowSaveFailed(offline = it == DomainError.Network))
            }
            setState { copy(saving = false) }
        }
    }
}
