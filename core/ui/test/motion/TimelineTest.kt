package ke.kotlinke.android254.core.ui.motion

import androidx.compose.animation.core.LinearEasing
import ke.kotlinke.android254.core.ui.theme.SpringToken
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TimelineTest {
    private val window = TimelineWindow(startMillis = 100, durationMillis = 200, easing = LinearEasing)

    @Test
    fun `a window is 0 before it starts and 1 once it ends`() {
        assertEquals(0f, window.fractionAt(0f))
        assertEquals(0f, window.fractionAt(100f))
        assertEquals(1f, window.fractionAt(300f))
        assertEquals(1f, window.fractionAt(2000f))
    }

    @Test
    fun `a window is eased in between`() {
        assertEquals(0.5f, window.fractionAt(200f))
        assertEquals(300, window.endMillis)
    }

    @Test
    fun `a spring easing starts at 0 and lands exactly on 1`() {
        val easing = springEasing(SpringToken(dampingRatio = 0.6f, stiffness = 800f), durationMillis = 500)
        assertEquals(0f, easing.transform(0f), absoluteTolerance = 1e-6f)
        assertEquals(1f, easing.transform(1f))
    }

    @Test
    fun `a spring easing overshoots as far as its damping says`() {
        val damping = 0.6f
        val easing = springEasing(SpringToken(dampingRatio = damping, stiffness = 800f), durationMillis = 500)
        val peak = (0..1000).maxOf { easing.transform(it / 1000f) }
        // An underdamped spring's first overshoot is exp(-ζπ / sqrt(1 - ζ²)): about 9.5% at ζ = 0.6.
        val expected = 1f + exp(-damping * PI.toFloat() / sqrt(1f - damping * damping))
        assertEquals(expected, peak, absoluteTolerance = 0.002f)
        assertTrue(peak > 1f)
    }

    @Test
    fun `playback time is progress scaled to the timeline`() {
        val playback = TimelinePlayback(progress = { 0.25f })
        assertEquals(500f, playback.timeMillis(2000))
        assertEquals(1f, playback.alpha())
    }
}
