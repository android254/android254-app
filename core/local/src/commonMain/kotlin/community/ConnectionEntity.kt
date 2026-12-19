package ke.kotlinke.android254.core.local.community

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlin.time.Instant

/**
 * A member the signed-in member is connected with, in the connections list.
 *
 * There is no foreign key to `member_summaries`. A foreign key with cascade would delete connections whenever a summary
 * is replaced, because `REPLACE` deletes the old row first. Connections are written through [ConnectionDao], which
 * sets [position] from the list order, so the `position` passed in is ignored.
 *
 * @property memberId the connected member, whose summary is in `member_summaries`.
 * @property connectedAt when the connection was made.
 * @property position the connection's index in the list. Set by [ConnectionDao].
 */
@Entity(tableName = "connections")
data class ConnectionEntity(
    @PrimaryKey val memberId: String,
    val connectedAt: Instant,
    val position: Int,
)
