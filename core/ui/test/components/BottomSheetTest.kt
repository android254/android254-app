package ke.kotlinke.android254.core.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals

class BottomSheetTest {
    private val primary = BottomSheetAction("Save topics") {}
    private val secondary = BottomSheetAction("Not now") {}

    @Test
    fun `no primary shows no actions, even with a secondary`() {
        assertEquals(0, bottomSheetActionCount(primary = null, secondary = null))
        assertEquals(0, bottomSheetActionCount(primary = null, secondary = secondary))
    }

    @Test
    fun `a primary alone shows one action`() {
        assertEquals(1, bottomSheetActionCount(primary = primary, secondary = null))
    }

    @Test
    fun `a primary with a secondary shows two actions`() {
        assertEquals(2, bottomSheetActionCount(primary = primary, secondary = secondary))
    }
}
