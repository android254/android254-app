package ke.kotlinke.android254.core.local.events

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlin.time.Instant

@Entity(tableName = "event_updates", indices = [Index("eventId")])
data class EventUpdateEntity(
    @PrimaryKey val id: String,
    val eventId: String,
    val text: String,
    val sentAt: Instant,
)
