package ke.kotlinke.android254.core.domain.repository

import androidx.paging.PagingData
import ke.kotlinke.android254.core.domain.ids.NotificationId
import ke.kotlinke.android254.core.domain.notifications.Notification
import ke.kotlinke.android254.core.domain.notifications.models.NotificationCategoryDomain
import ke.kotlinke.android254.core.domain.result.DomainResult
import kotlinx.coroutines.flow.Flow

/**
 * Reads the viewer's notifications and unread count, and marks them as read. Reads come from the local cache first.
 */
interface NotificationRepository {
    /**
     * The viewer's notifications, newest first, one page at a time.
     *
     * Emits: pages come from the local cache, and more load from the network as the list is read. Failures arrive as
     * `LoadState.Error` holding a `DomainException`. [refresh] updates the cache. Newest first.
     *
     * Guest: the first load fails with `LoadState.Error` holding `Unauthorized`.
     *
     * @param category the only category to emit, or null for every notification.
     */
    fun observeNotifications(category: NotificationCategoryDomain? = null): Flow<PagingData<Notification>>

    /**
     * How many of the viewer's notifications are unread.
     *
     * Emits: the cached count first when there is one, then the count after each change. Emits `0` when there are no
     * notifications. Never fails.
     *
     * Guest: emits `0`.
     */
    fun observeUnreadCount(): Flow<Int>

    /**
     * Marks one notification as read.
     *
     * Returns: `Success(true)` once the backend has recorded it. `Failure` with `NotFound`, `Unauthorized` or
     * `Network`.
     *
     * Guest: `Failure(Unauthorized)`.
     *
     * @param id the notification to mark as read.
     */
    suspend fun markRead(id: NotificationId): DomainResult<Boolean>

    /**
     * Marks every notification as read.
     *
     * Returns: `Success(true)` once the backend has recorded it. `Failure` with `Unauthorized` or `Network`.
     *
     * Guest: `Failure(Unauthorized)`.
     */
    suspend fun markAllRead(): DomainResult<Boolean>

    /**
     * Fetches the viewer's notifications from the backend and updates the caches that the observe functions read.
     *
     * Returns: `Success(true)` when the caches are up to date. `Failure` with `Unauthorized`, `Network` or `Unknown`.
     *
     * Guest: `Failure(Unauthorized)`.
     */
    suspend fun refresh(): DomainResult<Boolean>
}
