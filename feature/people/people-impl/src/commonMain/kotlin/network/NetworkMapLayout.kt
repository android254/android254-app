package ke.kotlinke.android254.feature.people.impl.network

import ke.kotlinke.android254.core.domain.community.NetworkLink
import ke.kotlinke.android254.core.domain.community.NetworkMember
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val CENTRE = 0.5f
private const val RADIUS = 0.38f
private const val MIN_WEIGHT = 1
private const val MAX_WEIGHT = 6
private const val DEFAULT_MAX_NODES = 8

/** A point in unit coordinates, where (0, 0) is the top left and (1, 1) the bottom right. */
data class MapPoint(
    val x: Float,
    val y: Float,
)

/**
 * A connection placed on the map.
 *
 * @property member the connection.
 * @property point where it sits.
 * @property weight how heavy its spoke to the centre is, from 1 to 6.
 */
data class MapNode(
    val member: NetworkMember,
    val point: MapPoint,
    val weight: Int,
)

/**
 * The network map in unit coordinates.
 *
 * @property centre where the viewer sits.
 * @property nodes the placed connections, most shared first.
 * @property links the links whose two ends are both in [nodes].
 */
data class NetworkMapLayout(
    val centre: MapPoint,
    val nodes: List<MapNode>,
    val links: List<NetworkLink>,
)

/**
 * Places the viewer at the centre and up to [max] of [members] evenly on a circle, starting at the top and going
 * clockwise, in the order given (most shared first). Spoke weights grow with shared topics, from 1 to 6.
 */
fun layoutNetworkMap(
    members: List<NetworkMember>,
    links: List<NetworkLink>,
    max: Int = DEFAULT_MAX_NODES,
): NetworkMapLayout {
    val placed = members.take(max)
    val nodes =
        placed.mapIndexed { index, member ->
            val angle = 2 * PI * index / placed.size
            MapNode(
                member = member,
                point =
                    MapPoint(
                        x = (CENTRE + RADIUS * sin(angle)).toFloat(),
                        y = (CENTRE - RADIUS * cos(angle)).toFloat(),
                    ),
                weight = member.sharedTopics.coerceIn(MIN_WEIGHT, MAX_WEIGHT),
            )
        }
    val ids = placed.map { it.member.id }.toSet()
    return NetworkMapLayout(
        centre = MapPoint(CENTRE, CENTRE),
        nodes = nodes,
        links = links.filter { it.a in ids && it.b in ids },
    )
}
