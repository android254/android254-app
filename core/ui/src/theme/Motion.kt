package ke.kotlinke.android254.core.ui.theme

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Motion tokens from Figma's Motion collection and the Toast motion notes (Toast, node 289:1199).
 * Read them through `Android254Theme.motion`.
 */
@Immutable
object Android254MotionTokens {
    /** duration/short (150ms): the toast's exit, and the fade that replaces motion under reduce motion. */
    const val durationShortMillis = 150

    /** duration/medium (300ms): the visible length of the toast's spring drop-in. */
    const val durationMediumMillis = 300

    /** stagger/step (40ms): the badge pops this long after the toast starts dropping in. */
    const val staggerStepMillis = 40

    /** A toast drops in from this far above its resting place, and leaves this far up. */
    val toastTravel: Dp = 24.dp

    /** The badge starts its pop at this scale and grows to 1. */
    const val badgePopFromScale = 0.6f

    /** A toast dragged this far (up or sideways) is dismissed on release. Figma gives no distance; this is ours. */
    val swipeDismissDistance: Dp = 48.dp

    /** Auto-dismiss for Success, Info and Celebrate. */
    const val toastTimeoutMillis = 4000L

    /** Auto-dismiss for Warning and Error. */
    const val longToastTimeoutMillis = 6000L

    /** spring/bounce-expressive (0.4), as a damping ratio: 1 - bounce. */
    private const val springDampingRatio = 0.6f

    /** Stiffness of a spring with a 300ms period: (2π / 0.3s)². */
    private const val springStiffness = 438.6f

    /** The spring for the toast drop-in, the badge pop and the snap back after a drag. */
    fun <T> toastSpring(): SpringSpec<T> = spring(dampingRatio = springDampingRatio, stiffness = springStiffness)
}
