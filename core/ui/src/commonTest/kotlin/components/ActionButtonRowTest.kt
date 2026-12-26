package ke.kotlinke.android254.core.ui.components

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ActionButtonRowTest {
    @Test
    fun `labels that fit with the gap share one line`() {
        assertTrue(actionButtonsFitOnOneLine(listOf(100, 150), gap = 8, available = 258))
    }

    @Test
    fun `labels that exceed the width stack`() {
        assertFalse(actionButtonsFitOnOneLine(listOf(100, 150), gap = 8, available = 257))
    }

    @Test
    fun `a single button always fits`() {
        assertTrue(actionButtonsFitOnOneLine(listOf(500), gap = 8, available = 100))
    }
}
