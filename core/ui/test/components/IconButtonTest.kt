package ke.kotlinke.android254.core.ui.components

import androidx.compose.ui.graphics.Color
import ke.kotlinke.android254.core.ui.theme.LightColorScheme
import kotlin.test.Test
import kotlin.test.assertEquals

class IconButtonTest {
    private val scheme = LightColorScheme

    @Test
    fun `standard plain and unselected toggle both use onSurfaceVariant with no container`() {
        val expected =
            ButtonColorsSpec(
                container = Color.Transparent,
                content = scheme.onSurfaceVariant,
                border = Color.Transparent,
                pressedOverlay = scheme.onSurfaceVariant.copy(alpha = 0.10f),
                disabledContainer = Color.Transparent,
                disabledContent = scheme.onSurface.copy(alpha = 0.38f),
                disabledBorder = Color.Transparent,
            )
        assertEquals(expected, IconButtonStyle.Standard.colors(selected = null, scheme))
        assertEquals(expected, IconButtonStyle.Standard.colors(selected = false, scheme))
    }

    @Test
    fun `standard selected tints the icon primary`() {
        assertEquals(
            ButtonColorsSpec(
                container = Color.Transparent,
                content = scheme.primary,
                border = Color.Transparent,
                pressedOverlay = scheme.onSurfaceVariant.copy(alpha = 0.10f),
                disabledContainer = Color.Transparent,
                disabledContent = scheme.onSurface.copy(alpha = 0.38f),
                disabledBorder = Color.Transparent,
            ),
            IconButtonStyle.Standard.colors(selected = true, scheme),
        )
    }

    @Test
    fun `tonal plain button uses primaryContainer as Figma draws it`() {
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
            IconButtonStyle.Tonal.colors(selected = null, scheme),
        )
    }

    @Test
    fun `tonal unselected toggle uses the M3 secondaryContainer`() {
        assertEquals(
            ButtonColorsSpec(
                container = scheme.secondaryContainer,
                content = scheme.onSecondaryContainer,
                border = Color.Transparent,
                pressedOverlay = scheme.onSecondaryContainer.copy(alpha = 0.10f),
                disabledContainer = scheme.onSurface.copy(alpha = 0.12f),
                disabledContent = scheme.onSurface.copy(alpha = 0.38f),
                disabledBorder = Color.Transparent,
            ),
            IconButtonStyle.Tonal.colors(selected = false, scheme),
        )
    }

    @Test
    fun `tonal selected toggle uses the M3 secondary`() {
        assertEquals(
            ButtonColorsSpec(
                container = scheme.secondary,
                content = scheme.onSecondary,
                border = Color.Transparent,
                pressedOverlay = scheme.onSecondary.copy(alpha = 0.10f),
                disabledContainer = scheme.onSurface.copy(alpha = 0.12f),
                disabledContent = scheme.onSurface.copy(alpha = 0.38f),
                disabledBorder = Color.Transparent,
            ),
            IconButtonStyle.Tonal.colors(selected = true, scheme),
        )
    }

    @Test
    fun `filled plain button uses primary with onPrimary as Figma draws it`() {
        assertEquals(
            ButtonColorsSpec(
                container = scheme.primary,
                content = scheme.onPrimary,
                border = Color.Transparent,
                pressedOverlay = scheme.onPrimary.copy(alpha = 0.10f),
                disabledContainer = scheme.onSurface.copy(alpha = 0.12f),
                disabledContent = scheme.onSurface.copy(alpha = 0.38f),
                disabledBorder = Color.Transparent,
            ),
            IconButtonStyle.Filled.colors(selected = null, scheme),
        )
    }

    @Test
    fun `filled unselected toggle uses the M3 surfaceContainer with onSurfaceVariant`() {
        assertEquals(
            ButtonColorsSpec(
                container = scheme.surfaceContainer,
                content = scheme.onSurfaceVariant,
                border = Color.Transparent,
                pressedOverlay = scheme.onSurfaceVariant.copy(alpha = 0.10f),
                disabledContainer = scheme.onSurface.copy(alpha = 0.12f),
                disabledContent = scheme.onSurface.copy(alpha = 0.38f),
                disabledBorder = Color.Transparent,
            ),
            IconButtonStyle.Filled.colors(selected = false, scheme),
        )
    }

    @Test
    fun `filled selected toggle uses primary with onPrimary`() {
        assertEquals(
            ButtonColorsSpec(
                container = scheme.primary,
                content = scheme.onPrimary,
                border = Color.Transparent,
                pressedOverlay = scheme.onPrimary.copy(alpha = 0.10f),
                disabledContainer = scheme.onSurface.copy(alpha = 0.12f),
                disabledContent = scheme.onSurface.copy(alpha = 0.38f),
                disabledBorder = Color.Transparent,
            ),
            IconButtonStyle.Filled.colors(selected = true, scheme),
        )
    }

    @Test
    fun `outlined plain button has an outline border`() {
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
            IconButtonStyle.Outlined.colors(selected = null, scheme),
        )
    }

    @Test
    fun `outlined unselected toggle uses the M3 outlineVariant border`() {
        assertEquals(
            ButtonColorsSpec(
                container = Color.Transparent,
                content = scheme.onSurfaceVariant,
                border = scheme.outlineVariant,
                pressedOverlay = scheme.onSurfaceVariant.copy(alpha = 0.10f),
                disabledContainer = Color.Transparent,
                disabledContent = scheme.onSurface.copy(alpha = 0.38f),
                disabledBorder = scheme.outlineVariant,
            ),
            IconButtonStyle.Outlined.colors(selected = false, scheme),
        )
    }

    @Test
    fun `outlined selected toggle uses the M3 inverse colours with no border`() {
        assertEquals(
            ButtonColorsSpec(
                container = scheme.inverseSurface,
                content = scheme.inverseOnSurface,
                border = Color.Transparent,
                pressedOverlay = scheme.inverseOnSurface.copy(alpha = 0.10f),
                disabledContainer = scheme.onSurface.copy(alpha = 0.12f),
                disabledContent = scheme.onSurface.copy(alpha = 0.38f),
                disabledBorder = Color.Transparent,
            ),
            IconButtonStyle.Outlined.colors(selected = true, scheme),
        )
    }
}
