package ke.kotlinke.android254.core.ui.components

import ke.kotlinke.android254.core.ui.theme.Android254Sizes
import kotlin.test.Test
import kotlin.test.assertEquals

class ListItemTest {

    @Test
    fun `a headline alone is one line`() {
        assertEquals(1, listItemLineCount(hasOverline = false, hasSupporting = false))
    }

    @Test
    fun `a headline with supporting text is two lines`() {
        assertEquals(2, listItemLineCount(hasOverline = false, hasSupporting = true))
    }

    @Test
    fun `an overline with supporting text is three lines`() {
        assertEquals(3, listItemLineCount(hasOverline = true, hasSupporting = true))
    }

    @Test
    fun `an overline alone is two lines`() {
        assertEquals(2, listItemLineCount(hasOverline = true, hasSupporting = false))
    }

    @Test
    fun `one line is 56dp tall`() {
        assertEquals(Android254Sizes.listItemOneLine, listItemMinHeight(1))
        assertEquals(56f, listItemMinHeight(1).value)
    }

    @Test
    fun `two lines is 72dp tall`() {
        assertEquals(72f, listItemMinHeight(2).value)
    }

    @Test
    fun `three lines is 88dp tall`() {
        assertEquals(88f, listItemMinHeight(3).value)
    }
}
