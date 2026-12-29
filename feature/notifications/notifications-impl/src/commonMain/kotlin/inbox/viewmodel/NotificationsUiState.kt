package ke.kotlinke.android254.feature.notifications.impl.inbox.viewmodel

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.domain.notifications.models.NotificationCategoryDomain
import ke.kotlinke.android254.feature.notifications.impl.inbox.NotificationRow

data class NotificationsUiState(
    val loading: Boolean = true,
    val guest: Boolean = false,
    val filter: NotificationsFilter = NotificationsFilter.All,
    val unreadCount: Int = 0,
    val markingAllRead: Boolean = false,
) {
    val showsMarkAllRead: Boolean
        get() = filter == NotificationsFilter.All && unreadCount > 0
}

enum class NotificationsFilter(
    val category: NotificationCategoryDomain?,
) {
    All(null),
    Events(NotificationCategoryDomain.Events),
    Talks(NotificationCategoryDomain.Talks),
    Mentors(NotificationCategoryDomain.Mentorship),
}

enum class NotificationsMessage { MarkAllReadFailed, RefreshFailed, ServerFailed }

sealed interface NotificationsEvent {
    data class FilterPicked(
        val filter: NotificationsFilter,
    ) : NotificationsEvent

    data class NotificationClicked(
        val item: NotificationRow.Item,
    ) : NotificationsEvent

    data object MarkAllReadClicked : NotificationsEvent

    data class PullRefreshFailed(
        val offline: Boolean,
    ) : NotificationsEvent

    data object SignInClicked : NotificationsEvent
}

sealed interface NotificationsEffect {
    data class Navigate(
        val key: NavKey,
    ) : NotificationsEffect

    data object OpenSignIn : NotificationsEffect

    data class ShowMessage(
        val message: NotificationsMessage,
    ) : NotificationsEffect
}
