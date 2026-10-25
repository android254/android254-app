package ke.kotlinke.android254.spike

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity
data class SpikeEntity(
    @PrimaryKey val id: Long,
    val name: String,
)
