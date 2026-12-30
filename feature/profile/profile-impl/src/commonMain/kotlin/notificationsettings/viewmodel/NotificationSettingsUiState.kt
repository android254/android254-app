package ke.kotlinke.android254.feature.profile.impl.notificationsettings.viewmodel

import ke.kotlinke.android254.core.domain.notifications.models.NotificationSettingsDomain

data class NotificationSettingsUiState(
    val settings: NotificationSettingsDomain? = null,
    val isOrganiser: Boolean = false,
    val failed: Boolean = false,
    val offline: Boolean = false,
    val saving: Boolean = false,
)

sealed interface NotificationSettingsEvent {
    data class MeetupRemindersChanged(
        val on: Boolean,
    ) : NotificationSettingsEvent

    data class EventsChanged(
        val on: Boolean,
    ) : NotificationSettingsEvent

    data class RsvpsChanged(
        val on: Boolean,
    ) : NotificationSettingsEvent

    data class SavedSessionsChanged(
        val on: Boolean,
    ) : NotificationSettingsEvent

    data object RetryClicked : NotificationSettingsEvent
}

sealed interface NotificationSettingsEffect {
    data class ShowSaveFailed(
        val offline: Boolean,
    ) : NotificationSettingsEffect
}
