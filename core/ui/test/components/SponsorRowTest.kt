package ke.kotlinke.android254.core.ui.components

import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SponsorRowTest {
    private val four = listOf("Kasha", "Twiga", "Pesa", "Safaricom").map { Sponsor(it) }

    private val white = 0xFFFFFFFF.toInt()
    private val black = 0xFF000000.toInt()
    private val transparent = 0x00000000

    private fun assertNear(
        expected: Float,
        actual: Float,
    ) {
        assertTrue(abs(expected - actual) < 0.0001f, "expected $expected but was $actual")
    }

    // region Monogram and tiles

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
        val stack = sponsorLogoStack(four.take(3), maxVisible = 3)
        assertEquals(four.take(3), stack.shown)
        assertEquals(0, stack.overflow)
    }

    @Test
    fun `one sponsor past the max takes the last tile for the overflow`() {
        val stack = sponsorLogoStack(four, maxVisible = 3)
        assertEquals(four.take(2), stack.shown)
        assertEquals(2, stack.overflow)
    }

    @Test
    fun `the row never shows more tiles than the max`() {
        val stack = sponsorLogoStack(four + Sponsor("Equity"), maxVisible = 3)
        assertEquals(
            3,
            stack.shown.size +
                if (stack.overflow > 0) {
                    1
                } else {
                    0
                },
        )
    }

    @Test
    fun `no sponsors show nothing`() {
        val stack = sponsorLogoStack(emptyList(), maxVisible = 3)
        assertEquals(emptyList(), stack.shown)
        assertEquals(0, stack.overflow)
    }

    // endregion

    // region Logo choice

    @Test
    fun `the icon is chosen over the wide logo when both are set`() {
        assertEquals("icon.png", sponsorRowLogoUrl(SponsorLogo(iconUrl = "icon.png", wideUrl = "wide.png")))
    }

    @Test
    fun `the wide logo is chosen when there is no icon`() {
        assertEquals("wide.png", sponsorRowLogoUrl(SponsorLogo(wideUrl = "wide.png")))
    }

    @Test
    fun `no URL falls back to the monogram`() {
        assertNull(sponsorRowLogoUrl(SponsorLogo()))
        assertNull(sponsorRowLogoUrl(null))
    }

    // endregion

    // region Luminance

    @Test
    fun `a fully transparent image has no average luminance`() {
        assertNull(averageLuminance(IntArray(16) { transparent }))
    }

    @Test
    fun `transparent pixels are skipped when averaging`() {
        assertNear(1f, averageLuminance(intArrayOf(white, transparent, transparent, transparent))!!)
    }

    @Test
    fun `a light logo has high luminance and a dark logo has low luminance`() {
        assertNear(1f, averageLuminance(IntArray(4) { white })!!)
        assertNear(0f, averageLuminance(IntArray(4) { black })!!)
    }

    @Test
    fun `contrast ratio runs from 1 to 21`() {
        assertNear(21f, contrastRatio(1f, 0f))
        assertNear(1f, contrastRatio(0.5f, 0.5f))
    }

    // endregion

    // region Backdrop

    @Test
    fun `a light logo on the light plate takes the inverse`() {
        val backdrop = wideLogoBackdrop(logoLuminance = 1f, plate = Color.White, inverse = Color.Black)
        assertEquals(Color.Black, backdrop)
    }

    @Test
    fun `a dark logo on the light plate keeps the plate`() {
        val backdrop = wideLogoBackdrop(logoLuminance = 0f, plate = Color.White, inverse = Color.Black)
        assertEquals(Color.White, backdrop)
    }

    @Test
    fun `a dark logo on the dark plate takes the inverse`() {
        val backdrop = wideLogoBackdrop(logoLuminance = 0f, plate = Color.Black, inverse = Color.White)
        assertEquals(Color.White, backdrop)
    }

    @Test
    fun `a light logo on the dark plate keeps the plate`() {
        val backdrop = wideLogoBackdrop(logoLuminance = 1f, plate = Color.Black, inverse = Color.White)
        assertEquals(Color.Black, backdrop)
    }

    @Test
    fun `a mid-tone logo that already contrasts keeps the plate`() {
        val backdrop = wideLogoBackdrop(logoLuminance = 0.2f, plate = Color.White, inverse = Color.Black)
        assertEquals(Color.White, backdrop)
    }

    @Test
    fun `the backdrop changes at the 3 to 1 boundary`() {
        // Against a black plate (luminance 0), a logo at luminance 0.1 is exactly 3:1.
        assertNear(3f, contrastRatio(0.1f, 0f))
        assertEquals(Color.Black, wideLogoBackdrop(logoLuminance = 0.1f + 0.001f, plate = Color.Black, inverse = Color.White))
        assertEquals(Color.White, wideLogoBackdrop(logoLuminance = 0.1f - 0.001f, plate = Color.Black, inverse = Color.White))
    }

    // endregion
}
