package ke.kotlinke.android254.core.domain.notifications.models

data class NotificationSettingsDomain(
    val meetupReminders: Boolean,
    val events: Boolean,
    val rsvps: Boolean = true,
    val savedSessions: Boolean = true,
)
