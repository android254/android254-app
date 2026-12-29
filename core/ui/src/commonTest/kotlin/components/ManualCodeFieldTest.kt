package ke.kotlinke.android254.core.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals

class ManualCodeFieldTest {
    @Test
    fun `a pasted code loses its separators and is uppercased`() {
        assertEquals("M4XK7Q", filterManualCode(" m4x-k7q\n"))
    }

    @Test
    fun `letters outside a to z are dropped`() {
        assertEquals("AB1", filterManualCode("áAéB٣1"))
    }

    @Test
    fun `anything past the code length is dropped`() {
        assertEquals("ABCDEF", filterManualCode("ABCDEFGH"))
    }
}
