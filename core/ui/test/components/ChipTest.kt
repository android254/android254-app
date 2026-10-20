package ke.kotlinke.android254.core.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import ke.kotlinke.android254.core.ui.theme.Android254Spacing
import ke.kotlinke.android254.core.ui.theme.LightColorScheme
import ke.kotlinke.android254.core.ui.theme.android254Typography
import ke.kotlinke.android254.core.ui.theme.monoTypography
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ChipTest {

    private val scheme = LightColorScheme

    @Test
    fun `assist selected colours match unselected colours`() {
        assertEquals(ChipStyle.Assist.colors(selected = false, scheme), ChipStyle.Assist.colors(selected = true, scheme))
    }

    @Test
    fun `assist colours follow Figma enabled and disabled`() {
        assertEquals(
            ButtonColorsSpec(
                container = Color.Transparent,
                content = scheme.onSurface,
                border = scheme.outline,
                pressedOverlay = scheme.onSurface.copy(alpha = 0.10f),
                disabledContainer = Color.Transparent,
                disabledContent = scheme.onSurface.copy(alpha = 0.38f),
                disabledBorder = scheme.outlineVariant,
            ),
            ChipStyle.Assist.colors(selected = false, scheme),
        )
    }

    @Test
    fun `filter unselected has no container and an outline border`() {
        assertEquals(
            ButtonColorsSpec(
                container = Color.Transparent,
                content = scheme.onSurfaceVariant,
                border = scheme.outline,
                pressedOverlay = scheme.onSurfaceVariant.copy(alpha = 0.10f),
                disabledContainer = Color.Transparent,
                disabledContent = scheme.onSurface.copy(alpha = 0.38f),
                disabledBorder = scheme.outlineVariant,
            ),
            ChipStyle.Filter.colors(selected = false, scheme),
        )
    }

    @Test
    fun `filter selected uses primaryContainer with no border`() {
        assertEquals(
            ButtonColorsSpec(
                container = scheme.primaryContainer,
                content = scheme.onPrimaryContainer,
                border = Color.Transparent,
                pressedOverlay = scheme.onPrimaryContainer.copy(alpha = 0.10f),
                disabledContainer = scheme.onSurface.copy(alpha = 0.12f),
                disabledContent = scheme.onSurface.copy(alpha = 0.38f),
                disabledBorder = Color.Transparent,
            ),
            ChipStyle.Filter.colors(selected = true, scheme),
        )
    }

    @Test
    fun `topic unselected uses Figma enabled colours and derived disabled colours`() {
        assertEquals(
            ButtonColorsSpec(
                container = Color.Transparent,
                content = scheme.onSurfaceVariant,
                border = scheme.outline,
                pressedOverlay = scheme.onSurfaceVariant.copy(alpha = 0.10f),
                disabledContainer = scheme.onSurface.copy(alpha = 0.12f),
                disabledContent = scheme.onSurface.copy(alpha = 0.38f),
                disabledBorder = Color.Transparent,
            ),
            ChipStyle.Topic.colors(selected = false, scheme),
        )
    }

    @Test
    fun `topic selected uses primaryContainer with derived selected pressed overlay`() {
        assertEquals(
            ButtonColorsSpec(
                container = scheme.primaryContainer,
                content = scheme.onPrimaryContainer,
                border = Color.Transparent,
                pressedOverlay = scheme.onPrimaryContainer.copy(alpha = 0.10f),
                disabledContainer = scheme.onSurface.copy(alpha = 0.12f),
                disabledContent = scheme.onSurface.copy(alpha = 0.38f),
                disabledBorder = Color.Transparent,
            ),
            ChipStyle.Topic.colors(selected = true, scheme),
        )
    }

    @Test
    fun `count colours exist only for topic`() {
        assertNull(ChipStyle.Assist.countColors(selected = false, scheme))
        assertNull(ChipStyle.Filter.countColors(selected = true, scheme))
        assertEquals(
            ChipCountColors(container = scheme.surfaceContainerHighest, content = scheme.onSurfaceVariant),
            ChipStyle.Topic.countColors(selected = false, scheme),
        )
        assertEquals(
            ChipCountColors(container = scheme.primary, content = scheme.onPrimary),
            ChipStyle.Topic.countColors(selected = true, scheme),
        )
    }

    @Test
    fun `only assist ignores selected`() {
        assertFalse(ChipStyle.Assist.allowsSelected())
        assertTrue(ChipStyle.Filter.allowsSelected())
        assertTrue(ChipStyle.Topic.allowsSelected())
    }

    @Test
    fun `only topic shows a count`() {
        assertFalse(ChipStyle.Assist.showsCount())
        assertFalse(ChipStyle.Filter.showsCount())
        assertTrue(ChipStyle.Topic.showsCount())
    }

    @Test
    fun `only a selected filter or topic shows a check`() {
        assertFalse(ChipStyle.Assist.showsCheck(selected = true))
        assertFalse(ChipStyle.Assist.showsCheck(selected = false))
        assertFalse(ChipStyle.Filter.showsCheck(selected = false))
        assertTrue(ChipStyle.Filter.showsCheck(selected = true))
        assertFalse(ChipStyle.Topic.showsCheck(selected = false))
        assertTrue(ChipStyle.Topic.showsCheck(selected = true))
    }

    @Test
    fun `insets follow Figma for each style and selection`() {
        val spacing = Android254Spacing
        assertEquals(ChipInsets(start = spacing.space8, end = spacing.space16), ChipStyle.Assist.insets(selected = true, spacing))
        assertEquals(ChipInsets(start = spacing.space16, end = spacing.space16), ChipStyle.Filter.insets(selected = false, spacing))
        assertEquals(ChipInsets(start = spacing.space8, end = spacing.space16), ChipStyle.Filter.insets(selected = true, spacing))
        assertEquals(ChipInsets(start = spacing.space12, end = spacing.space8), ChipStyle.Topic.insets(selected = false, spacing))
        assertEquals(ChipInsets(start = spacing.space12, end = spacing.space8), ChipStyle.Topic.insets(selected = true, spacing))
    }

    @Test
    fun `topic uses the mono label and the others use label large`() {
        val typography = android254Typography(FontFamily.Default, FontFamily.Default)
        val mono = monoTypography(FontFamily.Default)
        assertEquals(mono.meta, ChipStyle.Topic.labelStyle(typography, mono))
        assertEquals(typography.labelLarge, ChipStyle.Assist.labelStyle(typography, mono))
        assertEquals(typography.labelLarge, ChipStyle.Filter.labelStyle(typography, mono))
    }
}
