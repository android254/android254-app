package ke.kotlinke.android254.navigation

import kotlin.test.Test
import kotlin.test.assertEquals

class NavigationLayoutTest {
    @Test
    fun `phone widths below 600dp show the bar`() {
        assertEquals(NavigationLayout.Bar, navigationLayoutFor(360))
        assertEquals(NavigationLayout.Bar, navigationLayoutFor(599))
    }

    @Test
    fun `widths from 600dp show the rail`() {
        assertEquals(NavigationLayout.Rail, navigationLayoutFor(600))
        assertEquals(NavigationLayout.Rail, navigationLayoutFor(840))
    }
}
