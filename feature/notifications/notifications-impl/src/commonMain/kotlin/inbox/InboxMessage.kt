package ke.kotlinke.android254.feature.notifications.impl.inbox

import androidx.paging.LoadState
import ke.kotlinke.android254.core.domain.result.isNetworkFailure
import ke.kotlinke.android254.feature.notifications.impl.inbox.viewmodel.NotificationsFilter

sealed interface InboxMessage {
    data object Loading : InboxMessage

    data class Error(
        val offline: Boolean,
    ) : InboxMessage

    data class Empty(
        val filter: NotificationsFilter,
    ) : InboxMessage
}

fun inboxMessage(
    refresh: LoadState,
    append: LoadState,
    itemCount: Int,
    filter: NotificationsFilter,
): InboxMessage? =
    when {
        itemCount > 0 -> null
        refresh is LoadState.Error -> InboxMessage.Error(offline = refresh.error.isNetworkFailure())
        append is LoadState.Error -> InboxMessage.Error(offline = append.error.isNetworkFailure())
        refresh is LoadState.NotLoading && append.endOfPaginationReached -> InboxMessage.Empty(filter)
        else -> InboxMessage.Loading
    }
