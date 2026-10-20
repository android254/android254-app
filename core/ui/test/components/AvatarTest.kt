package ke.kotlinke.android254.core.ui.components

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import ke.kotlinke.android254.core.ui.theme.Android254Sizes
import ke.kotlinke.android254.core.ui.theme.android254Typography
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AvatarTest {
    private fun assertNear(
        expectedDp: Float,
        actual: Dp,
    ) {
        assertTrue(abs(expectedDp - actual.value) < 0.0001f, "expected $expectedDp dp but was ${actual.value} dp")
    }

    @Test
    fun `full name gives the first and last initials`() {
        assertEquals("ZO", initialsOf("Zawadi Ochieng"))
    }

    @Test
    fun `a single word gives one initial`() {
        assertEquals("A", initialsOf("amani"))
    }

    @Test
    fun `a blank name gives no initials`() {
        assertEquals("", initialsOf("  "))
    }

    @Test
    fun `more than two words gives the first and last initials only`() {
        assertEquals("MK", initialsOf("Mary Wanjiku Kamau"))
    }

    @Test
    fun `extra spaces around and between words are ignored`() {
        assertEquals("ZO", initialsOf("  zawadi    ochieng "))
    }

    @Test
    fun `each size has Figma's diameter`() {
        assertEquals(24.dp, AvatarSize.XS.diameter())
        assertEquals(32.dp, AvatarSize.SM.diameter())
        assertEquals(40.dp, AvatarSize.MD.diameter())
        assertEquals(48.dp, AvatarSize.LG.diameter())
        assertEquals(64.dp, AvatarSize.XL.diameter())
    }

    @Test
    fun `tracking offset is half the tracking at font scale 1`() {
        val style = AvatarSize.XS.initialsStyle(android254Typography(FontFamily.Default, FontFamily.Default))
        // 0.3sp at density 2 is 0.6px, so half is 0.15dp.
        assertNear(0.15f, initialsCentreOffset(style, Density(density = 2f, fontScale = 1f)))
    }

    @Test
    fun `tracking offset follows the font scale`() {
        val style = AvatarSize.XS.initialsStyle(android254Typography(FontFamily.Default, FontFamily.Default))
        // At 200% font scale the sp tracking doubles, so the offset doubles to 0.3dp.
        assertNear(0.3f, initialsCentreOffset(style, Density(density = 2f, fontScale = 2f)))
    }

    @Test
    fun `negative tracking gives a negative offset`() {
        val style = AvatarSize.XL.initialsStyle(android254Typography(FontFamily.Default, FontFamily.Default))
        // XL uses -0.3sp, so the offset is -0.15dp at density 2.
        assertNear(-0.15f, initialsCentreOffset(style, Density(density = 2f, fontScale = 1f)))
    }

    @Test
    fun `em tracking is resolved against the font size`() {
        // 0.1em of 20sp at density 2 is 4px, so half is 2px, which is 1dp.
        val style = TextStyle(fontSize = 20.sp, letterSpacing = 0.1.em)
        assertNear(1f, initialsCentreOffset(style, Density(density = 2f, fontScale = 1f)))
    }

    @Test
    fun `sizes with no tracking have no offset`() {
        val typography = android254Typography(FontFamily.Default, FontFamily.Default)
        assertNear(0f, initialsCentreOffset(AvatarSize.MD.initialsStyle(typography), Density(2f, 2f)))
        assertNear(0f, initialsCentreOffset(AvatarSize.LG.initialsStyle(typography), Density(2f, 2f)))
    }

    @Test
    fun `placeholder glyph grows with the size`() {
        assertEquals(Android254Sizes.iconSm, AvatarSize.XS.placeholderIconSize())
        assertEquals(Android254Sizes.iconSm, AvatarSize.SM.placeholderIconSize())
        assertEquals(Android254Sizes.iconMd, AvatarSize.MD.placeholderIconSize())
        assertEquals(Android254Sizes.iconLg, AvatarSize.LG.placeholderIconSize())
        assertEquals(Android254Sizes.iconLg, AvatarSize.XL.placeholderIconSize())
    }
}
