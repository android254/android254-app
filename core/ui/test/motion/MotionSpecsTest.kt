package ke.kotlinke.android254.core.ui.motion

import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import ke.kotlinke.android254.core.ui.theme.Android254MotionTokens
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MotionSpecsTest {

    @Test
    fun springsAreOffUnderReduceMotion() {
        assertTrue(motionSpringsOn(reduceMotion = false))
        assertFalse(motionSpringsOn(reduceMotion = true))
    }

    @Test
    fun fadeIsTheShortDuration() {
        assertEquals(tween<Float>(durationMillis = 150), toastFadeSpec<Float>())
    }

    @Test
    fun toastEnterIsTheDropInSpringWithoutReduceMotion() {
        assertEquals(Android254MotionTokens.toastSpring<Float>(), toastEnterSpec<Float>(reduceMotion = false))
    }

    @Test
    fun toastEnterIsTheShortFadeUnderReduceMotion() {
        assertEquals(tween<Float>(durationMillis = 150), toastEnterSpec<Float>(reduceMotion = true))
        assertEquals(spring<Float>(dampingRatio = 0.6f, stiffness = 438.6f), toastEnterSpec<Float>(reduceMotion = false))
    }
}
