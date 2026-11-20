package ke.kotlinke.android254.core.domain.community

import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.people.MemberSummary

/**
 * The viewer's developer network: their connections and how they relate to each other.
 *
 * @property connectionCount how many members the viewer is connected to.
 * @property sharedTopicCount how many distinct topics the viewer shares with their connections.
 * @property members the connections, most shared topics first.
 * @property links the pairs of connections who know each other.
 */
data class Network(
    val connectionCount: Int,
    val sharedTopicCount: Int,
    val members: List<NetworkMember>,
    val links: List<NetworkLink>,
)

/**
 * A connection in the [Network].
 *
 * @property member the connected member.
 * @property sharedTopics how many topics they share with the viewer.
 */
data class NetworkMember(
    val member: MemberSummary,
    val sharedTopics: Int,
)

/**
 * A link between two connections in the [Network], meaning they know each other. The order of [a] and [b] has no meaning.
 *
 * @property a one end of the link.
 * @property b the other end of the link.
 */
data class NetworkLink(
    val a: MemberId,
    val b: MemberId,
)
