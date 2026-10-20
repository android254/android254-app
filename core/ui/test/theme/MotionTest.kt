package ke.kotlinke.android254.core.ui.theme

import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import kotlin.test.Test
import kotlin.test.assertEquals

class MotionTest {

    private val tokens = Android254MotionTokens

    @Test
    fun spatialSpecReturnsTheSpringForEachSpeed() {
        assertEquals(spring<Float>(dampingRatio = 0.6f, stiffness = 800f), tokens.spatialSpec<Float>(MotionSpeed.Fast, reduceMotion = false))
        assertEquals(spring<Float>(dampingRatio = 0.8f, stiffness = 380f), tokens.spatialSpec<Float>(MotionSpeed.Default, reduceMotion = false))
        assertEquals(spring<Float>(dampingRatio = 0.8f, stiffness = 200f), tokens.spatialSpec<Float>(MotionSpeed.Slow, reduceMotion = false))
    }

    @Test
    fun effectsSpecReturnsTheSpringForEachSpeed() {
        assertEquals(spring<Float>(dampingRatio = 1.0f, stiffness = 3800f), tokens.effectsSpec<Float>(MotionSpeed.Fast, reduceMotion = false))
        assertEquals(spring<Float>(dampingRatio = 1.0f, stiffness = 1600f), tokens.effectsSpec<Float>(MotionSpeed.Default, reduceMotion = false))
        assertEquals(spring<Float>(dampingRatio = 1.0f, stiffness = 800f), tokens.effectsSpec<Float>(MotionSpeed.Slow, reduceMotion = false))
    }

    @Test
    fun reduceMotionSnapsForEverySpeedInBothFamilies() {
        MotionSpeed.entries.forEach { speed ->
            assertEquals(snap<Float>(), tokens.spatialSpec<Float>(speed, reduceMotion = true))
            assertEquals(snap<Float>(), tokens.effectsSpec<Float>(speed, reduceMotion = true))
        }
    }

    @Test
    fun toastSpringIsUnchanged() {
        assertEquals(spring<Float>(dampingRatio = 0.6f, stiffness = 438.6f), tokens.toastSpring<Float>())
    }
}
