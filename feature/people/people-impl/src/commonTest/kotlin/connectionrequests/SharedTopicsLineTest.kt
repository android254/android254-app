package ke.kotlinke.android254.feature.people.impl.connectionrequests

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private val labels =
    SharedTopicsLabels(
        one = "1 topic in common",
        many = "{count} topics in common",
    )

class SharedTopicsLineTest {
    @Test
    fun singleTopicIsSingular() {
        assertEquals("1 topic in common · Compose", sharedTopicsLine(listOf("Compose"), labels))
    }

    @Test
    fun threeTopicsNameAllWithoutMore() {
        assertEquals(
            "3 topics in common · Ktor, KMP, Testing",
            sharedTopicsLine(listOf("Ktor", "KMP", "Testing"), labels),
        )
    }

    @Test
    fun sixTopicsNameThreeAndCountTheRest() {
        assertEquals(
            "6 topics in common · Compose, Coroutines, KMP +3",
            sharedTopicsLine(listOf("Compose", "Coroutines", "KMP", "Architecture", "Testing", "Ktor"), labels),
        )
    }

    @Test
    fun noTopicsIsNull() {
        assertNull(sharedTopicsLine(emptyList(), labels))
    }
}
