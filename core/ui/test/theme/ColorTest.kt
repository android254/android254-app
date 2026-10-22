package ke.kotlinke.android254.core.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class ColorTest {
    @Test
    fun `light scheme matches Figma Theme Light`() {
        val s = LightColorScheme
        assertEquals(Color(0xFF6633E5), s.primary)
        assertEquals(Color(0xFFFFFFFF), s.onPrimary)
        assertEquals(Color(0xFFE8DEFF), s.primaryContainer)
        assertEquals(Color(0xFF20005F), s.onPrimaryContainer)
        assertEquals(Color(0xFFCDBDFF), s.inversePrimary)
        assertEquals(Color(0xFF615B71), s.secondary)
        assertEquals(Color(0xFFFFFFFF), s.onSecondary)
        assertEquals(Color(0xFFE7DEF8), s.secondaryContainer)
        assertEquals(Color(0xFF1D192B), s.onSecondaryContainer)
        assertEquals(Color(0xFF006C47), s.tertiary)
        assertEquals(Color(0xFFFFFFFF), s.onTertiary)
        assertEquals(Color(0xFF8EF7C1), s.tertiaryContainer)
        assertEquals(Color(0xFF002113), s.onTertiaryContainer)
        assertEquals(Color(0xFFBA1B1A), s.error)
        assertEquals(Color(0xFFFFFFFF), s.onError)
        assertEquals(Color(0xFFFFDAD5), s.errorContainer)
        assertEquals(Color(0xFF410002), s.onErrorContainer)
        assertEquals(Color(0xFFFBF8FF), s.surface)
        assertEquals(Color(0xFFDAD9E3), s.surfaceDim)
        assertEquals(Color(0xFFFBF8FF), s.surfaceBright)
        assertEquals(Color(0xFFFBF8FF), s.background)
        assertEquals(Color(0xFFFFFFFF), s.surfaceContainerLowest)
        assertEquals(Color(0xFFF4F2FD), s.surfaceContainerLow)
        assertEquals(Color(0xFFEEEDF7), s.surfaceContainer)
        assertEquals(Color(0xFFE9E7F1), s.surfaceContainerHigh)
        assertEquals(Color(0xFFE3E1EB), s.surfaceContainerHighest)
        assertEquals(Color(0xFF1A1B22), s.onSurface)
        assertEquals(Color(0xFF494455), s.onSurfaceVariant)
        assertEquals(Color(0xFF2F3037), s.inverseSurface)
        assertEquals(Color(0xFFF1EFFA), s.inverseOnSurface)
        assertEquals(Color(0xFF7A7487), s.outline)
        assertEquals(Color(0xFFCBC3D8), s.outlineVariant)
    }

    @Test
    fun `dark scheme matches Figma Theme Dark`() {
        val s = DarkColorScheme
        assertEquals(Color(0xFFCDBDFF), s.primary)
        assertEquals(Color(0xFF370095), s.onPrimary)
        assertEquals(Color(0xFF54348A), s.primaryContainer)
        assertEquals(Color(0xFFE8DEFF), s.onPrimaryContainer)
        assertEquals(Color(0xFFCBC3DC), s.secondary)
        assertEquals(Color(0xFF322E41), s.onSecondary)
        assertEquals(Color(0xFF494458), s.secondaryContainer)
        assertEquals(Color(0xFFE7DEF8), s.onSecondaryContainer)
        assertEquals(Color(0xFF71DAA6), s.tertiary)
        assertEquals(Color(0xFF003823), s.onTertiary)
        assertEquals(Color(0xFF224F3F), s.tertiaryContainer)
        assertEquals(Color(0xFF8EF7C1), s.onTertiaryContainer)
        assertEquals(Color(0xFFFFB4AB), s.error)
        assertEquals(Color(0xFF690004), s.onError)
        assertEquals(Color(0xFF782E33), s.errorContainer)
        assertEquals(Color(0xFFFFDAD5), s.onErrorContainer)
        assertEquals(Color(0xFF12131A), s.surface)
        assertEquals(Color(0xFF12131A), s.surfaceDim)
        assertEquals(Color(0xFF383940), s.surfaceBright)
        assertEquals(Color(0xFF12131A), s.background)
        assertEquals(Color(0xFF0D0E14), s.surfaceContainerLowest)
        assertEquals(Color(0xFF1A1B22), s.surfaceContainerLow)
        assertEquals(Color(0xFF1E1F26), s.surfaceContainer)
        assertEquals(Color(0xFF292931), s.surfaceContainerHigh)
        assertEquals(Color(0xFF34343C), s.surfaceContainerHighest)
        assertEquals(Color(0xFFE3E1EB), s.onSurface)
        assertEquals(Color(0xFFCBC3D8), s.onSurfaceVariant)
        assertEquals(Color(0xFFE3E1EB), s.inverseSurface)
        assertEquals(Color(0xFF2F3037), s.inverseOnSurface)
        assertEquals(Color(0xFF948EA1), s.outline)
        assertEquals(Color(0xFF494455), s.outlineVariant)
    }

    @Test
    fun `light extended colours match Figma`() {
        val e = LightExtendedColors
        assertEquals(Color(0xFF006C47), e.success)
        assertEquals(Color(0xFFFFFFFF), e.onSuccess)
        assertEquals(Color(0xFF8EF7C1), e.successContainer)
        assertEquals(Color(0xFF002113), e.onSuccessContainer)
        assertEquals(Color(0xFF904D03), e.warning)
        assertEquals(Color(0xFFFFFFFF), e.onWarning)
        assertEquals(Color(0xFFFFDCC3), e.warningContainer)
        assertEquals(Color(0xFF2F1500), e.onWarningContainer)
        assertEquals(Color(0xFFFFFFFF), e.surfaceCard)
    }

    @Test
    fun `dark extended colours match Figma`() {
        val e = DarkExtendedColors
        assertEquals(Color(0xFF71DAA6), e.success)
        assertEquals(Color(0xFF003823), e.onSuccess)
        assertEquals(Color(0xFF224F3F), e.successContainer)
        assertEquals(Color(0xFF8EF7C1), e.onSuccessContainer)
        assertEquals(Color(0xFFFFB77D), e.warning)
        assertEquals(Color(0xFF4D2600), e.onWarning)
        assertEquals(Color(0xFF5E4121), e.warningContainer)
        assertEquals(Color(0xFFFFDCC3), e.onWarningContainer)
        assertEquals(Color(0xFF1A1B22), e.surfaceCard)
    }

    @Test
    fun `derived roles follow their source`() {
        assertDerived(LightColorScheme)
        assertDerived(DarkColorScheme)
    }

    @Test
    fun `surface card follows the card recipe`() {
        assertEquals(LightColorScheme.surfaceContainerLowest, LightExtendedColors.surfaceCard)
        assertEquals(DarkColorScheme.surfaceContainerLow, DarkExtendedColors.surfaceCard)
    }

    @Test
    fun `kotlin mark centre sits on the top right corner`() {
        assertEquals(Offset(100f, 0f), kotlinMarkCenter(Size(100f, 40f)))
    }

    @Test
    fun `kotlin mark radius equals the fill width`() {
        assertEquals(100f, kotlinMarkRadius(Size(100f, 40f)))
    }

    @Test
    fun `default kotlin mark brand is a shader brush`() {
        assertIs<ShaderBrush>(BrandColorsDefault.kotlinMark)
    }

    @Test
    fun `brand on-gradient content is white`() {
        assertEquals(Color(0xFFFFFFFF), BrandColorsDefault.onGradient)
    }

    private fun assertDerived(s: ColorScheme) {
        assertEquals(s.onSurface, s.onBackground)
        assertEquals(s.surfaceContainerHighest, s.surfaceVariant)
        assertEquals(s.primary, s.surfaceTint)
        assertEquals(Color(0xFF000000), s.scrim)
    }
}
