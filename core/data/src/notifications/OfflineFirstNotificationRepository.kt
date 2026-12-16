package ke.kotlinke.android254.core.data.notifications

import androidx.paging.ExperimentalPagingApi
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import ke.kotlinke.android254.core.data.error.toDomainError
import ke.kotlinke.android254.core.data.paging.CursorRemoteMediator
import ke.kotlinke.android254.core.data.paging.RefreshInvalidatedSources
import ke.kotlinke.android254.core.data.write.WriteStrategy
import ke.kotlinke.android254.core.data.write.toDomainResult
import ke.kotlinke.android254.core.data.write.write
import ke.kotlinke.android254.core.domain.ids.NotificationId
import ke.kotlinke.android254.core.domain.notifications.Notification
import ke.kotlinke.android254.core.domain.notifications.models.NotificationCategoryDomain
import ke.kotlinke.android254.core.domain.notifications.models.category
import ke.kotlinke.android254.core.domain.repository.NotificationRepository
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.result.map
import ke.kotlinke.android254.core.local.database.DatabaseTransactionRunner
import ke.kotlinke.android254.core.local.notifications.NotificationDao
import ke.kotlinke.android254.core.local.notifications.NotificationEntity
import ke.kotlinke.android254.core.local.paging.RemoteKeyDao
import ke.kotlinke.android254.core.local.paging.RemoteKeyEntity
import ke.kotlinke.android254.core.network.notifications.NotificationDto
import ke.kotlinke.android254.core.network.notifications.NotificationsApi
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * The offline-first [NotificationRepository]. The notification list pages through [NotificationsApi] into the cache that
 * it reads, newest first. The unread count is counted from the cache, so a guest with nothing cached sees 0.
 *
 * [markRead] and [markAllRead] are Persistent writes: the cache changes only after the server confirms them. [refresh]
 * replaces the first page and stores its cursor in one transaction.
 */
class OfflineFirstNotificationRepository(
    private val notificationsApi: NotificationsApi,
    private val notificationDao: NotificationDao,
    private val remoteKeyDao: RemoteKeyDao,
    private val transactionRunner: DatabaseTransactionRunner,
) : NotificationRepository {
    @OptIn(ExperimentalPagingApi::class)
    override fun observeNotifications(category: NotificationCategoryDomain?): Flow<PagingData<Notification>> {
        val sources =
            RefreshInvalidatedSources {
                when (category) {
                    null -> notificationDao.pagingSource()
                    else -> notificationDao.pagingSourceOfTypes(category.toStoredTypes())
                }
            }
        return Pager(
            config = PagingConfig(pageSize = NOTIFICATION_PAGE_SIZE),
            remoteMediator =
                CursorRemoteMediator<NotificationDto, NotificationEntity>(
                    listKey = NOTIFICATIONS_LIST_KEY,
                    remoteKeyDao = remoteKeyDao,
                    transactionRunner = transactionRunner,
                    fetch = { cursor, limit -> notificationsApi.getNotifications(cursor, limit) },
                    storePage = { items, isRefresh -> storeNotificationPage(items, isRefresh) },
                    onRefreshStored = sources::invalidate,
                    hasShownItems = { items -> category == null || items.any { it.type.toDomain().category == category } },
                ),
            pagingSourceFactory = sources::newSource,
        ).flow.map { pages -> pages.map { it.toDomain() } }
    }

    override fun observeUnreadCount(): Flow<Int> = notificationDao.observeUnreadCount()

    /** Marks one notification as read under the Persistent rules. The cached row changes once the server confirms it. */
    override suspend fun markRead(id: NotificationId): DomainResult<Boolean> =
        write(
            strategy = WriteStrategy.Persistent,
            remotePush = { notificationsApi.markRead(id.value) },
            onSynced = { notificationDao.markRead(id.value) },
            onNeedsAttention = {},
        ).toDomainResult().map { true }

    /** Marks every notification as read under the Persistent rules. The cached rows change once the server confirms it. */
    override suspend fun markAllRead(): DomainResult<Boolean> =
        write(
            strategy = WriteStrategy.Persistent,
            remotePush = { notificationsApi.markAllRead() },
            onSynced = { notificationDao.markAllRead() },
            onNeedsAttention = {},
        ).toDomainResult().map { true }

    /** Fetches the first page, then replaces the cached first page and its cursor in one transaction. */
    override suspend fun refresh(): DomainResult<Boolean> =
        when (val result = notificationsApi.getNotifications(cursor = null, limit = NOTIFICATION_PAGE_SIZE)) {
            is NetworkResult.Success -> {
                transactionRunner.inTransaction {
                    notificationDao.replaceFirstPage(result.value.items.map { it.toEntity() })
                    remoteKeyDao.upsert(RemoteKeyEntity(listKey = NOTIFICATIONS_LIST_KEY, nextCursor = result.value.nextCursor))
                }
                DomainResult.Success(true)
            }

            is NetworkResult.Failure -> {
                DomainResult.Failure(result.error.toDomainError())
            }
        }

    /** Writes one page: a refresh replaces the cached rows, any other page is appended. */
    private suspend fun storeNotificationPage(
        items: List<NotificationDto>,
        isRefresh: Boolean,
    ) {
        val rows = items.map { it.toEntity() }
        if (isRefresh) {
            notificationDao.replaceFirstPage(rows)
        } else {
            notificationDao.appendPage(rows)
        }
    }

    private companion object {
        const val NOTIFICATION_PAGE_SIZE = 20
        const val NOTIFICATIONS_LIST_KEY = "notifications"
    }
}
