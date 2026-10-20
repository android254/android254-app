package ke.kotlinke.android254.core.ui.components

import androidx.compose.ui.graphics.Color
import ke.kotlinke.android254.core.ui.theme.LightColorScheme
import kotlin.test.Test
import kotlin.test.assertEquals

class ButtonTest {

    private val scheme = LightColorScheme

    @Test
    fun `filled uses primary with onPrimary and a 10 percent overlay`() {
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
            ButtonStyle.Filled.colors(scheme),
        )
    }

    @Test
    fun `tonal uses primaryContainer with onPrimaryContainer`() {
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
            ButtonStyle.Tonal.colors(scheme),
        )
    }

    @Test
    fun `outlined has an outline border and an outlineVariant border when disabled`() {
        assertEquals(
            ButtonColorsSpec(
                container = Color.Transparent,
                content = scheme.primary,
                border = scheme.outline,
                pressedOverlay = scheme.primary.copy(alpha = 0.10f),
                disabledContainer = Color.Transparent,
                disabledContent = scheme.onSurface.copy(alpha = 0.38f),
                disabledBorder = scheme.outlineVariant,
            ),
            ButtonStyle.Outlined.colors(scheme),
        )
    }

    @Test
    fun `text has no container and no border`() {
        assertEquals(
            ButtonColorsSpec(
                container = Color.Transparent,
                content = scheme.primary,
                border = Color.Transparent,
                pressedOverlay = scheme.primary.copy(alpha = 0.10f),
                disabledContainer = Color.Transparent,
                disabledContent = scheme.onSurface.copy(alpha = 0.38f),
                disabledBorder = Color.Transparent,
            ),
            ButtonStyle.Text.colors(scheme),
        )
    }

    @Test
    fun `inverse uses inverseSurface with inverseOnSurface`() {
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
            ButtonStyle.Inverse.colors(scheme),
        )
    }

    @Test
    fun `only filled allows glow`() {
        assertEquals(listOf(ButtonStyle.Filled), ButtonStyle.entries.filter { it.allowsGlow() })
    }
}
