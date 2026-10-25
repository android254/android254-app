package ke.kotlinke.android254.spike

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface SpikeDao {
    @Insert
    suspend fun insert(entity: SpikeEntity)

    @Query("SELECT * FROM SpikeEntity")
    suspend fun getAll(): List<SpikeEntity>
}
