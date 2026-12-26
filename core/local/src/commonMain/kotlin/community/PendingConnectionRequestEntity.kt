package ke.kotlinke.android254.core.local.community

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlin.time.Instant

@Entity(tableName = "pending_connection_requests")
data class PendingConnectionRequestEntity(
    @PrimaryKey val memberId: String,
    val note: String?,
    val idempotencyKey: String,
    val queuedAt: Instant,
)
