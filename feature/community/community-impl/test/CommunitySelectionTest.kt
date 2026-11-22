package ke.kotlinke.android254.feature.community.impl

import ke.kotlinke.android254.feature.community.api.CommunityTabOrder
import kotlin.test.Test
import kotlin.test.assertEquals

class CommunitySelectionTest {
    @Test
    fun defaultsToTheFirstTab() {
        assertEquals(0, CommunitySelection().index)
    }

    @Test
    fun keepsTheSelectedTab() {
        val selection = CommunitySelection()

        selection.select(1)

        assertEquals(1, selection.index)
        assertEquals(1, selection.indexIn(count = 2))
    }

    @Test
    fun clampsAStaleSelectionToTheLastTab() {
        val selection = CommunitySelection()
        selection.select(3)

        assertEquals(1, selection.indexIn(count = 2))
    }

    @Test
    fun opensATabByItsOrderUntilTheRequestIsCleared() {
        val selection = CommunitySelection()

        OpenCommunityTabImpl(selection)(CommunityTabOrder.JOBS)
        assertEquals(CommunityTabOrder.JOBS, selection.requestedOrder)

        selection.clearRequest()
        assertEquals(null, selection.requestedOrder)
    }

    @Test
    fun staysAtZeroWithNoTabs() {
        assertEquals(0, CommunitySelection().indexIn(count = 0))
    }
}
