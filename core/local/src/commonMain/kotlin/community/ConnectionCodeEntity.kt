package ke.kotlinke.android254.core.local.community

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * The signed-in member's connection code, the QR payload others scan to connect with them. The table holds at most one
 * row, in [slot] 0.
 *
 * @property slot the row's slot, always 0.
 * @property qrPayload the text encoded in the QR code.
 */
@Entity(tableName = "connection_code")
data class ConnectionCodeEntity(
    @PrimaryKey val slot: Int = 0,
    val qrPayload: String,
)
