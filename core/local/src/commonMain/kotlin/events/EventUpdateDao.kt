package ke.kotlinke.android254.core.local.events

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface EventUpdateDao {
    @Query("SELECT * FROM event_updates WHERE eventId = :eventId ORDER BY sentAt DESC, id")
    fun observe(eventId: String): Flow<List<EventUpdateEntity>>

    @Transaction
    suspend fun replace(
        eventId: String,
        updates: List<EventUpdateEntity>,
    ) {
        clearEvent(eventId)
        insert(updates)
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(updates: List<EventUpdateEntity>)

    @Query("DELETE FROM event_updates WHERE eventId = :eventId")
    suspend fun clearEvent(eventId: String)

    @Query("DELETE FROM event_updates")
    suspend fun clearMine()
}
