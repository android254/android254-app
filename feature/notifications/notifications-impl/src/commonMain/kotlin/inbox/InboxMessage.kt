package ke.kotlinke.android254.feature.notifications.impl.inbox

import androidx.paging.LoadState
import ke.kotlinke.android254.feature.notifications.impl.inbox.viewmodel.NotificationsFilter

sealed interface InboxMessage {
    data object Loading : InboxMessage

    data object Error : InboxMessage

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
        refresh is LoadState.Error || append is LoadState.Error -> InboxMessage.Error
        refresh is LoadState.NotLoading && append.endOfPaginationReached -> InboxMessage.Empty(filter)
        else -> InboxMessage.Loading
    }
