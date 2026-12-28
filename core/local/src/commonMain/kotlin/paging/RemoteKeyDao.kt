package ke.kotlinke.android254.core.local.paging

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert

/** Reads and writes the paging cursors of cursor-paged lists. */
@Dao
abstract class RemoteKeyDao {
    /** Returns the cursor stored for [listKey], or `null` when the list has never been paged. */
    @Query("SELECT * FROM remote_keys WHERE listKey = :listKey")
    abstract suspend fun remoteKey(listKey: String): RemoteKeyEntity?

    /** Inserts the cursor, or replaces the existing one for the same list. */
    @Upsert
    abstract suspend fun upsert(key: RemoteKeyEntity)

    /** Deletes the cursor for [listKey], leaving the other lists' cursors in place. */
    @Query("DELETE FROM remote_keys WHERE listKey = :listKey")
    abstract suspend fun delete(listKey: String)
}
