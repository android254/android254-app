package ke.kotlinke.android254.core.local.notifications

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/** Reads and writes cached notifications for the signed-in member. */
@Dao
abstract class NotificationDao {
    /** Pages the notifications newest first, by `createdAt` descending, then by `id` ascending. */
    @Query("SELECT * FROM notifications ORDER BY createdAt DESC, id ASC")
    abstract fun pagingSource(): PagingSource<Int, NotificationEntity>

    @Query("SELECT * FROM notifications WHERE type IN (:types) ORDER BY createdAt DESC, id ASC")
    abstract fun pagingSourceOfTypes(types: List<String>): PagingSource<Int, NotificationEntity>

    /** Deletes every notification, then inserts [rows]. Runs in one transaction. */
    @Transaction
    open suspend fun replaceFirstPage(rows: List<NotificationEntity>) {
        deleteAll()
        insertAll(rows)
    }

    /** Inserts or replaces [rows], keeping the notifications already stored. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun appendPage(rows: List<NotificationEntity>)

    /** Emits the number of notifications that are not read, and re-emits on change. */
    @Query("SELECT COUNT(*) FROM notifications WHERE isRead = 0")
    abstract fun observeUnreadCount(): Flow<Int>

    /** Marks the notification with [id] as read. Other notifications are not changed. */
    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    abstract suspend fun markRead(id: String)

    /** Marks every notification as read. */
    @Query("UPDATE notifications SET isRead = 1")
    abstract suspend fun markAllRead()

    /** Deletes every notification. Used on sign-out. */
    @Query("DELETE FROM notifications")
    abstract suspend fun clearMine()

    /** Deletes every notification. Used by [replaceFirstPage]. */
    @Query("DELETE FROM notifications")
    protected abstract suspend fun deleteAll()

    /** Inserts or replaces notification rows. Used by [replaceFirstPage]. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun insertAll(rows: List<NotificationEntity>)
}
