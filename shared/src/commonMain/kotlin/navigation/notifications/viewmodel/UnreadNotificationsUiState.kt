package ke.kotlinke.android254.navigation.notifications.viewmodel

data class UnreadNotificationsUiState(
    val hasUnread: Boolean = false,
)

sealed interface UnreadNotificationsEvent {
    data object AppForegrounded : UnreadNotificationsEvent
}

sealed interface UnreadNotificationsEffect
