package ke.kotlinke.android254.core.local.activity

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MemberActivityDao {
    @Query("SELECT * FROM member_activity WHERE memberId = :memberId")
    fun observe(memberId: String): Flow<MemberActivityEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(activity: MemberActivityEntity)

    @Query("DELETE FROM member_activity")
    suspend fun clearMine()
}
