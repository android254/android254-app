package ke.kotlinke.android254.core.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TokensTest {
    @Test
    fun spacingScaleMatchesFigma() {
        val s = Android254Spacing
        assertEquals(
            listOf(2, 4, 8, 12, 16, 20, 24, 32, 40, 48, 64).map { it.dp },
            listOf(
                s.space2,
                s.space4,
                s.space8,
                s.space12,
                s.space16,
                s.space20,
                s.space24,
                s.space32,
                s.space40,
                s.space48,
                s.space64,
            ),
        )
    }

    @Test
    fun spacingAliasesMatchFigma() {
        val s = Android254Spacing
        assertEquals(16.dp, s.screenMargin)
        assertEquals(16.dp, s.cardPadding)
        assertEquals(12.dp, s.stackGap)
        assertEquals(8.dp, s.inlineGap)
        assertEquals(32.dp, s.sectionGap)
    }

    @Test
    fun darkElevationHasNoShadows() {
        val dark = elevationFor(darkTheme = true)
        assertTrue(dark.level1.isEmpty())
        assertTrue(dark.level2.isEmpty())
        assertTrue(dark.level3.isEmpty())
        assertTrue(dark.primaryGlow.isEmpty())
    }

    @Test
    fun lightLevel3IsOneUpwardShadow() {
        val level3 = elevationFor(darkTheme = false).level3
        assertEquals(1, level3.size)
        assertEquals(DpOffset(0.dp, (-4).dp), level3.single().offset)
        assertEquals(24.dp, level3.single().radius)
    }

    @Test
    fun lightLevels1And2HaveTwoLayers() {
        val light = elevationFor(darkTheme = false)
        assertEquals(2, light.level1.size)
        assertEquals(2, light.level2.size)
    }

    @Test
    fun shapeCornersMatchFigma() {
        assertEquals(RoundedCornerShape(4.dp), Android254Shapes.extraSmall)
        assertEquals(RoundedCornerShape(8.dp), Android254Shapes.small)
        assertEquals(RoundedCornerShape(12.dp), Android254Shapes.medium)
        assertEquals(RoundedCornerShape(16.dp), Android254Shapes.large)
        assertEquals(RoundedCornerShape(24.dp), Android254Shapes.extraLarge)
    }

    @Test
    fun touchMinIs48dp() {
        assertEquals(48.dp, Android254Sizes.touchMin)
    }
}
