package ke.kotlinke.android254.core.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals

class StateLayerTest {

    private val overlay = Color(0xFF112233).copy(alpha = Android254StateLayer.pressedOpacity)

    @Test
    fun withStateProgressScalesTheAlphaOnly() {
        val half = overlay.withStateProgress(0.5f)
        assertEquals(overlay.red, half.red)
        assertEquals(overlay.green, half.green)
        assertEquals(overlay.blue, half.blue)
        assertEquals(overlay.alpha * 0.5f, half.alpha, 0.0001f)
    }

    @Test
    fun withStateProgressIsTransparentAtZeroAndFullAtOne() {
        assertEquals(0f, overlay.withStateProgress(0f).alpha)
        assertEquals(overlay.alpha, overlay.withStateProgress(1f).alpha)
    }

    @Test
    fun withStateProgressClampsOutOfRangeProgress() {
        assertEquals(0f, overlay.withStateProgress(-0.3f).alpha)
        assertEquals(overlay.alpha, overlay.withStateProgress(1.4f).alpha)
    }
}
