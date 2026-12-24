package ke.kotlinke.android254.core.domain.common

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CappedListTest {
    @Test
    fun `a total count below the number of loaded items is rejected`() {
        assertFailsWith<IllegalArgumentException> { CappedList(items = listOf(1, 2, 3), totalCount = 2) }
    }

    @Test
    fun `a total count equal to the number of loaded items is accepted`() {
        CappedList(items = listOf(1, 2, 3), totalCount = 3)
    }

    @Test
    fun `a total count above the number of loaded items is accepted`() {
        CappedList(items = listOf(1, 2, 3), totalCount = 12)
    }

    @Test
    fun `remaining is the total count less the loaded items`() {
        val list = CappedList(items = listOf(1, 2, 3, 4, 5), totalCount = 12)

        assertEquals(7, list.remaining)
    }
}
