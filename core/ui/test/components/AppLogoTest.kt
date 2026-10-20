package ke.kotlinke.android254.core.ui.components

import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppLogoTest {
    @Test
    fun `36dp gives the Figma tile corner and mark`() {
        val metrics = appLogoMetrics(36.dp)
        assertEquals(36.dp, metrics.tile)
        assertEquals(8.dp, metrics.corner)
        assertEquals(20.dp, metrics.mark)
    }

    @Test
    fun `120dp scales the corner and mark proportionally`() {
        val metrics = appLogoMetrics(120.dp)
        assertEquals(120.dp, metrics.tile)
        assertTrue(abs(metrics.corner.value - 26.67f) < 0.01f)
        assertTrue(abs(metrics.mark.value - 66.67f) < 0.01f)
    }

    @Test
    fun `sizes below 24dp draw the tile at 24dp`() {
        assertEquals(24.dp, appLogoMetrics(12.dp).tile)
        assertEquals(24.dp, appLogoMetrics(24.dp).tile)
    }
}
