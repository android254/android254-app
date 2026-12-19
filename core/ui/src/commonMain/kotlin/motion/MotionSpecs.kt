package ke.kotlinke.android254.core.ui.motion

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import ke.kotlinke.android254.core.ui.theme.Android254MotionTokens

/**
 * Whether springs run. Under reduce motion they're off: a spring-driven move (a drop-in, a pop, a snap back)
 * is replaced by a fade or an instant change. Pass `Android254Theme.reduceMotion`.
 */
fun motionSpringsOn(reduceMotion: Boolean): Boolean = !reduceMotion

/** The short fade (duration/short) for an exit, or for an enter under reduce motion. */
fun <T> toastFadeSpec(): FiniteAnimationSpec<T> = tween(durationMillis = Android254MotionTokens.DURATION_SHORT_MILLIS)

/** A toast's enter: the drop-in spring, or the short fade under reduce motion. */
fun <T> toastEnterSpec(reduceMotion: Boolean): FiniteAnimationSpec<T> =
    if (motionSpringsOn(reduceMotion)) {
        Android254MotionTokens.toastSpring()
    } else {
        toastFadeSpec()
    }
