package ke.kotlinke.android254.core.data.support

import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.notifications.NotificationDto
import ke.kotlinke.android254.core.network.notifications.NotificationsApi
import ke.kotlinke.android254.core.network.result.NetworkResult

/**
 * A hand-written [NotificationsApi] for tests. Each function answers from its own queue of replies, in the order they were
 * queued, and a call with an empty queue fails the test.
 */
class FakeNotificationsApi : NotificationsApi {
    val getNotificationsReplies = Replies<PageDto<NotificationDto>>("getNotifications")
    val markReadReplies = Replies<Unit>("markRead")
    val markAllReadReplies = Replies<Unit>("markAllRead")

    override suspend fun getNotifications(
        cursor: String?,
        limit: Int?,
    ): NetworkResult<PageDto<NotificationDto>> = getNotificationsReplies.next()

    override suspend fun markRead(id: String): NetworkResult<Unit> = markReadReplies.next()

    override suspend fun markAllRead(): NetworkResult<Unit> = markAllReadReplies.next()
}
