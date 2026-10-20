package ke.kotlinke.android254.core.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals

class SponsorRowTest {

    private val four = listOf("Kasha", "Twiga", "Pesa", "Safaricom")

    @Test
    fun `monogram is the upper-cased first letter`() {
        assertEquals("K", sponsorMonogram("kasha health"))
    }

    @Test
    fun `monogram of a blank name is empty`() {
        assertEquals("", sponsorMonogram("   "))
    }

    @Test
    fun `sponsors within the max all show with no overflow`() {
        val stack = sponsorLogoStack(listOf("Kasha", "Twiga", "Pesa"), maxVisible = 3)
        assertEquals(listOf("Kasha", "Twiga", "Pesa"), stack.shown)
        assertEquals(0, stack.overflow)
    }

    @Test
    fun `one sponsor past the max takes the last tile for the overflow`() {
        val stack = sponsorLogoStack(listOf("Kasha", "Twiga", "Pesa", "Safaricom"), maxVisible = 3)
        assertEquals(listOf("Kasha", "Twiga"), stack.shown)
        assertEquals(2, stack.overflow)
    }

    @Test
    fun `the row never shows more tiles than the max`() {
        val stack = sponsorLogoStack(four.plus("Equity"), maxVisible = 3)
        assertEquals(3, stack.shown.size + if (stack.overflow > 0) 1 else 0)
    }

    @Test
    fun `no sponsors show nothing`() {
        val stack = sponsorLogoStack(emptyList(), maxVisible = 3)
        assertEquals(emptyList(), stack.shown)
        assertEquals(0, stack.overflow)
    }
}
