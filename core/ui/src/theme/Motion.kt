package ke.kotlinke.android254.core.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** How fast a spring settles within its family. Fast suits small or quick changes, slow suits large moves. */
enum class MotionSpeed { Fast, Default, Slow }

/** A spring as Compose takes it: a damping ratio and a stiffness. */
@Immutable
data class SpringToken(
    val dampingRatio: Float,
    val stiffness: Float,
)

/**
 * Motion tokens from Figma's Motion collection and the Toast motion notes (Toast, node 289:1199).
 * Read them through `Android254Theme.motion`.
 */
@Immutable
object Android254MotionTokens {
    /** duration/short (150ms): the toast's exit, and the fade that replaces motion under reduce motion. */
    const val DURATION_SHORT_MILLIS = 150

    /** duration/medium (300ms): the visible length of the toast's spring drop-in. */
    const val DURATION_MEDIUM_MILLIS = 300

    /** stagger/step (40ms): the badge pops this long after the toast starts dropping in. */
    const val STAGGER_STEP_MILLIS = 40

    /** A toast drops in from this far above its resting place, and leaves this far up. */
    val toastTravel: Dp = 24.dp

    /** The badge starts its pop at this scale and grows to 1. */
    const val BADGE_POP_FROM_SCALE = 0.6f

    /** A toast dragged this far (up or sideways) is dismissed on release. Figma gives no distance; this is ours. */
    val swipeDismissDistance: Dp = 48.dp

    /** Auto-dismiss for Success, Info and Celebrate. */
    const val TOAST_TIMEOUT_MILLIS = 4000L

    /** Auto-dismiss for Warning and Error. */
    const val LONG_TOAST_TIMEOUT_MILLIS = 6000L

    /** spring/bounce-expressive (0.4), as a damping ratio: 1 - bounce. */
    private const val SPRING_DAMPING_RATIO = 0.6f

    /** Stiffness of a spring with a 300ms period: (2π / 0.3s)². */
    private const val SPRING_STIFFNESS = 438.6f

    /** M3 emphasized decelerate: leaves fast and glides to rest. The celebration confetti flies out on it. */
    val emphasizedDecelerate: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

    /** The spring for the toast drop-in, the badge pop and the snap back after a drag. */
    fun <T> toastSpring(): SpringSpec<T> = spring(dampingRatio = SPRING_DAMPING_RATIO, stiffness = SPRING_STIFFNESS)

    /*
     * Spatial springs move things: position, size and scale. Damping below 1 lets them overshoot and settle.
     * Effects springs change things that aren't position or size: colour, alpha. Damping of 1 never overshoots.
     * Values are M3 Expressive's MotionScheme springs (material3 1.4.0, ExpressiveMotionTokens).
     */

    /** Spatial, fast: small position, size and scale changes that should land quickly. */
    val spatialFast = SpringToken(dampingRatio = 0.6f, stiffness = 800f)

    /** Spatial, default: most movement and resizing. */
    val spatialDefault = SpringToken(dampingRatio = 0.8f, stiffness = 380f)

    /** Spatial, slow: large moves across the screen. */
    val spatialSlow = SpringToken(dampingRatio = 0.8f, stiffness = 200f)

    /**
     * Spatial, bouncy: the selection indicator sliding between tabs. Not from Figma. It overshoots a little, which
     * the other spatial springs don't do at this stiffness.
     */
    val spatialBouncy = SpringToken(dampingRatio = 0.6f, stiffness = 400f)

    /** Effects, fast: quick colour and alpha changes, such as a press overlay. */
    val effectsFast = SpringToken(dampingRatio = 1.0f, stiffness = 3800f)

    /** Effects, default: colour and alpha changes on selection or enabled state. */
    val effectsDefault = SpringToken(dampingRatio = 1.0f, stiffness = 1600f)

    /** Effects, slow: slow colour and alpha changes, such as a background fade. */
    val effectsSlow = SpringToken(dampingRatio = 1.0f, stiffness = 800f)

    /** The spatial spring for [speed], or `snap()` when [reduceMotion] is on. */
    fun <T> spatialSpec(
        speed: MotionSpeed,
        reduceMotion: Boolean,
    ): FiniteAnimationSpec<T> {
        val token =
            when (speed) {
                MotionSpeed.Fast -> spatialFast
                MotionSpeed.Default -> spatialDefault
                MotionSpeed.Slow -> spatialSlow
            }
        return springOrSnap(token, reduceMotion)
    }

    /** The effects spring for [speed], or `snap()` when [reduceMotion] is on. */
    fun <T> effectsSpec(
        speed: MotionSpeed,
        reduceMotion: Boolean,
    ): FiniteAnimationSpec<T> {
        val token =
            when (speed) {
                MotionSpeed.Fast -> effectsFast
                MotionSpeed.Default -> effectsDefault
                MotionSpeed.Slow -> effectsSlow
            }
        return springOrSnap(token, reduceMotion)
    }

    /** The bouncy spatial spring, or `snap()` when [reduceMotion] is on. */
    fun <T> spatialBouncySpec(reduceMotion: Boolean): FiniteAnimationSpec<T> = springOrSnap(spatialBouncy, reduceMotion)

    /** The spatial spring for [speed], snapping when the platform asks for reduced motion. */
    @Composable
    fun <T> spatial(speed: MotionSpeed = MotionSpeed.Default): FiniteAnimationSpec<T> = spatialSpec(speed, Android254Theme.reduceMotion)

    /** The effects spring for [speed], snapping when the platform asks for reduced motion. */
    @Composable
    fun <T> effects(speed: MotionSpeed = MotionSpeed.Default): FiniteAnimationSpec<T> = effectsSpec(speed, Android254Theme.reduceMotion)

    private fun <T> springOrSnap(
        token: SpringToken,
        reduceMotion: Boolean,
    ): FiniteAnimationSpec<T> =
        if (reduceMotion) {
            snap()
        } else {
            spring(dampingRatio = token.dampingRatio, stiffness = token.stiffness)
        }
}
