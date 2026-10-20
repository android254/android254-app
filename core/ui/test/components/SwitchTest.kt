package ke.kotlinke.android254.core.ui.components

import androidx.compose.ui.graphics.Color
import ke.kotlinke.android254.core.ui.theme.LightColorScheme
import kotlin.test.Test
import kotlin.test.assertEquals

class SwitchTest {

    private val scheme = LightColorScheme

    @Test
    fun `checked enabled uses a primary track with an onPrimary thumb and a primary check`() {
        assertEquals(
            SwitchColorsSpec(
                track = scheme.primary,
                trackBorder = Color.Transparent,
                thumb = scheme.onPrimary,
                check = scheme.primary,
            ),
            switchColors(checked = true, colorScheme = scheme),
        )
    }

    @Test
    fun `unchecked enabled uses a surfaceContainerHighest track with an outline border and thumb`() {
        assertEquals(
            SwitchColorsSpec(
                track = scheme.surfaceContainerHighest,
                trackBorder = scheme.outline,
                thumb = scheme.outline,
                check = Color.Transparent,
            ),
            switchColors(checked = false, colorScheme = scheme),
        )
    }

    @Test
    fun `enabled switch is fully opaque`() {
        assertEquals(1f, switchAlpha(enabled = true))
    }

    @Test
    fun `disabled switch fades to the disabled content opacity`() {
        assertEquals(0.38f, switchAlpha(enabled = false))
    }
}
