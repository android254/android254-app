package ke.kotlinke.android254.feature.people.impl.network

import ke.kotlinke.android254.core.domain.community.NetworkLink
import ke.kotlinke.android254.core.domain.community.NetworkMember
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.people.MemberSummary
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private fun member(
    id: String,
    shared: Int,
) = NetworkMember(MemberSummary(MemberId(id), id, id, null, emptyList()), shared)

private fun near(
    expected: Float,
    actual: Float,
) = assertTrue(abs(expected - actual) < 0.001f, "expected $expected but was $actual")

class NetworkMapLayoutTest {
    @Test
    fun centreIsInTheMiddle() {
        val layout = layoutNetworkMap(listOf(member("a", 1)), emptyList())
        assertEquals(MapPoint(0.5f, 0.5f), layout.centre)
    }

    @Test
    fun placesAtMostEightNodes() {
        val layout = layoutNetworkMap((1..12).map { member("m$it", 1) }, emptyList())
        assertEquals(8, layout.nodes.size)
        assertEquals(
            "m1",
            layout.nodes
                .first()
                .member.member.id.value,
        )
    }

    @Test
    fun firstNodeIsAtTheTopAndNextIsClockwise() {
        val layout = layoutNetworkMap(listOf(member("a", 1), member("b", 1), member("c", 1), member("d", 1)), emptyList())
        near(0.5f, layout.nodes[0].point.x)
        near(0.12f, layout.nodes[0].point.y)
        near(0.88f, layout.nodes[1].point.x)
        near(0.5f, layout.nodes[1].point.y)
    }

    @Test
    fun weightsAreBetweenOneAndSix() {
        val layout = layoutNetworkMap(listOf(member("a", 0), member("b", 4), member("c", 20)), emptyList())
        assertEquals(listOf(1, 4, 6), layout.nodes.map { it.weight })
    }

    @Test
    fun dropsLinksToUnplacedNodes() {
        val members = (1..3).map { member("m$it", 1) }
        val keep = NetworkLink(MemberId("m1"), MemberId("m2"))
        val layout = layoutNetworkMap(members, listOf(keep, NetworkLink(MemberId("m1"), MemberId("zzz"))), max = 2)
        assertEquals(listOf(keep), layout.links)
    }
}
