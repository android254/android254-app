package ke.kotlinke.android254.core.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals

class CelebrationTest {
    @Test
    fun `the first speck starts when the badge rests at 300ms`() {
        assertEquals(300, celebrateToastSpeckStartMillis(0))
    }

    @Test
    fun `the last speck starts four stagger steps after the first`() {
        assertEquals(460, celebrateToastSpeckStartMillis(4))
    }

    @Test
    fun `the toast timeline ends when the last speck stops spinning`() {
        assertEquals(910, CELEBRATE_TOAST_TIMELINE_MILLIS)
    }
}
