package ke.kotlinke.android254.core.network.notifications.models

import kotlinx.serialization.Serializable

@Serializable
data class NotificationSettingsDto(
    val meetupReminders: Boolean,
    val events: Boolean,
    val rsvps: Boolean,
    val savedSessions: Boolean,
)
