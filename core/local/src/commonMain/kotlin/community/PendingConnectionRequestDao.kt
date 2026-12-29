package ke.kotlinke.android254.core.local.community

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
abstract class PendingConnectionRequestDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insert(request: PendingConnectionRequestEntity)

    @Query("DELETE FROM pending_connection_requests WHERE memberId = :memberId")
    abstract suspend fun deleteByMember(memberId: String)

    @Query("DELETE FROM pending_connection_requests")
    abstract suspend fun deleteAll()

    @Query("SELECT * FROM pending_connection_requests ORDER BY queuedAt ASC")
    abstract suspend fun getAll(): List<PendingConnectionRequestEntity>

    @Query("SELECT * FROM pending_connection_requests ORDER BY queuedAt ASC")
    abstract fun observeAll(): Flow<List<PendingConnectionRequestEntity>>

    @Query("SELECT * FROM pending_connection_requests WHERE memberId = :memberId")
    abstract fun observeByMember(memberId: String): Flow<PendingConnectionRequestEntity?>
}
