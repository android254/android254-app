package ke.kotlinke.android254.core.local.events

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlin.time.Instant

/**
 * The paging state of one chapter's event list: where the next page starts and when the list last synced.
 *
 * @property chapterId the chapter the list belongs to.
 * @property nextCursor the server cursor for the next page, or null when the list has no more pages.
 * @property lastSyncedAt when the chapter's list was last replaced from the server, or null when it never has been.
 */
@Entity(tableName = "event_remote_keys")
data class EventRemoteKeyEntity(
    @PrimaryKey val chapterId: String,
    val nextCursor: String?,
    val lastSyncedAt: Instant?,
)
