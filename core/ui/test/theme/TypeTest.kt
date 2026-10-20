package ke.kotlinke.android254.core.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TypeTest {
    private val typography = android254Typography(FontFamily.Default, FontFamily.Default)
    private val mono = monoTypography(FontFamily.Default)

    private fun assertStyle(
        style: TextStyle,
        size: Int,
        line: Int,
        weight: FontWeight,
        letterSpacing: TextUnit,
    ) {
        assertEquals(size.sp, style.fontSize)
        assertEquals(line.sp, style.lineHeight)
        assertEquals(weight, style.fontWeight)
        assertEquals(letterSpacing, style.letterSpacing)
    }

    @Test
    fun `display styles match Figma`() {
        assertStyle(typography.displayLarge, 48, 56, FontWeight.Bold, (-1).sp)
        assertStyle(typography.displayMedium, 40, 48, FontWeight.Bold, (-0.5).sp)
        assertStyle(typography.displaySmall, 32, 40, FontWeight.Bold, (-0.5).sp)
    }

    @Test
    fun `headline and title styles match Figma`() {
        assertStyle(typography.headlineLarge, 28, 36, FontWeight.Bold, (-0.5).sp)
        assertStyle(typography.headlineMedium, 26, 34, FontWeight.Bold, (-0.5).sp)
        assertStyle(typography.headlineSmall, 24, 32, FontWeight.Bold, (-0.5).sp)
        assertStyle(typography.titleLarge, 20, 28, FontWeight.Bold, (-0.3).sp)
        assertStyle(typography.titleMedium, 18, 26, FontWeight.SemiBold, 0.sp)
        assertStyle(typography.titleSmall, 16, 24, FontWeight.SemiBold, 0.sp)
    }

    @Test
    fun `body and label styles match Figma`() {
        assertStyle(typography.bodyLarge, 16, 24, FontWeight.Normal, 0.sp)
        assertStyle(typography.bodyMedium, 14, 22, FontWeight.Normal, 0.sp)
        assertStyle(typography.bodySmall, 12, 18, FontWeight.Normal, 0.sp)
        assertStyle(typography.labelLarge, 14, 20, FontWeight.SemiBold, 0.sp)
        assertStyle(typography.labelMedium, 12, 16, FontWeight.SemiBold, 0.2.sp)
        assertStyle(typography.labelSmall, 12, 16, FontWeight.SemiBold, 0.3.sp)
    }

    @Test
    fun `mono styles match Figma`() {
        assertStyle(mono.meta, 12, 16, FontWeight.Bold, 0.sp)
        assertStyle(mono.overline, 12, 16, FontWeight.Bold, 0.5.sp)
        assertStyle(mono.code, 13, 20, FontWeight.Medium, 0.sp)
    }

    @Test
    fun `no style is smaller than 11sp`() {
        val sizes =
            listOf(
                typography.displayLarge,
                typography.displayMedium,
                typography.displaySmall,
                typography.headlineLarge,
                typography.headlineMedium,
                typography.headlineSmall,
                typography.titleLarge,
                typography.titleMedium,
                typography.titleSmall,
                typography.bodyLarge,
                typography.bodyMedium,
                typography.bodySmall,
                typography.labelLarge,
                typography.labelMedium,
                typography.labelSmall,
                mono.meta,
                mono.overline,
                mono.code,
            ).map { it.fontSize }
        assertTrue(sizes.all { it >= 11.sp }, "smaller than 11sp: $sizes")
    }
}
