package ke.kotlinke.android254.core.local.events

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** Reads and writes cached [VenueEntity] rows. */
@Dao
interface VenueDao {
    /** Inserts the venue, or replaces the existing row with the same ID. */
    @Upsert
    suspend fun upsert(venue: VenueEntity)

    /** Emits the venue with [id] and re-emits on change, or `null` while no such venue is cached. */
    @Query("SELECT * FROM venues WHERE id = :id")
    fun observe(id: String): Flow<VenueEntity?>

    @Query("UPDATE venues SET wifiNetwork = NULL, wifiPassword = NULL")
    suspend fun clearWifi()
}
