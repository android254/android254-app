package ke.kotlinke.android254.core.local.paging

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * The paging cursor for one cursor-paged list, so the list can resume where it stopped.
 *
 * The keys in use are:
 * - `connections`: the signed-in member's connection list.
 * - `notifications`: the signed-in member's notification list.
 * - `talk_submissions`: the talk submissions list.
 *
 * @property listKey the list the cursor belongs to, one of the keys above.
 * @property nextCursor the server cursor for the next page, or null when the list has no more pages.
 */
@Entity(tableName = "remote_keys")
data class RemoteKeyEntity(
    @PrimaryKey val listKey: String,
    val nextCursor: String?,
)
