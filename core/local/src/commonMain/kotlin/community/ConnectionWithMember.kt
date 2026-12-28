package ke.kotlinke.android254.core.local.community

import androidx.room.Embedded
import ke.kotlinke.android254.core.local.events.MemberSummaryEntity

/**
 * A connection read with the connected member's cached summary.
 *
 * Rows come from an inner join on `member_summaries`, so a connection whose summary is not cached is left out of the
 * list.
 *
 * @property connection the connection row.
 * @property member the connected member's summary.
 */
data class ConnectionWithMember(
    @Embedded val connection: ConnectionEntity,
    @Embedded val member: MemberSummaryEntity,
)
