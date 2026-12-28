package ke.kotlinke.android254.core.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SearchFieldTest {
    @Test
    fun `clear shows for a non-empty query`() {
        assertTrue(showClear("Kotlin"))
    }

    @Test
    fun `clear hides for an empty query`() {
        assertFalse(showClear(""))
    }

    @Test
    fun `filters state reads the count when filters are applied`() {
        assertEquals("1 applied", filtersStateDescription(1, "%1\$d applied"))
        assertEquals("3 applied", filtersStateDescription(3, "%1\$d applied"))
    }

    @Test
    fun `filters state is null when no filter is applied`() {
        assertNull(filtersStateDescription(0, "%1\$d applied"))
    }
}
