package ke.kotlinke.android254.core.data.community

import ke.kotlinke.android254.core.data.people.MemberGraph
import ke.kotlinke.android254.core.local.community.ConnectionEntity
import ke.kotlinke.android254.core.local.events.MemberSummaryEntity

/**
 * The rows one connection payload is stored as: the connection row, the connected member's profile rows and the
 * summary that the connection list joins.
 *
 * @property connection the connection's row. Its position is set by `ConnectionDao`, so it is 0 here.
 * @property member the connected member's profile rows.
 * @property summary the connected member's summary.
 */
internal data class ConnectionGraph(
    val connection: ConnectionEntity,
    val member: MemberGraph,
    val summary: MemberSummaryEntity,
)
