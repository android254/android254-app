package ke.kotlinke.android254.core.ui.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ke.kotlinke.android254.core.ui.theme.Android254MotionTokens
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.core.ui.theme.SpringToken
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * One keyframe window on a timeline, like a Figma keyframe track: 0 before [startMillis], 1 once
 * [durationMillis] has passed, and [easing] in between. Drive several windows from one clock to choreograph a
 * sequence, and read them in the draw phase so a running timeline never recomposes.
 */
@Immutable
class TimelineWindow(
    val startMillis: Int,
    val durationMillis: Int,
    val easing: Easing = LinearEasing,
) {
    val endMillis: Int get() = startMillis + durationMillis

    /** How far through this window the timeline is at [timeMillis], eased. */
    fun fractionAt(timeMillis: Float): Float = easing.transform(((timeMillis - startMillis) / durationMillis).coerceIn(0f, 1f))
}

/**
 * The step response of [spring] as an [Easing] over [durationMillis], so a spring can sit in a [TimelineWindow]
 * (what Figma exports as `linear(...)`). Only for underdamped springs (damping below 1). It returns exactly 1 at
 * the end, so make [durationMillis] long enough for the spring to settle.
 */
fun springEasing(
    spring: SpringToken,
    durationMillis: Int,
): Easing {
    val damping = spring.dampingRatio
    val omega = sqrt(spring.stiffness)
    val dampedOmega = omega * sqrt(1f - damping * damping)
    return Easing { fraction ->
        if (fraction >= 1f) {
            1f
        } else {
            val seconds = fraction * durationMillis / 1000f
            val decay = exp(-damping * omega * seconds)
            1f - decay * (cos(dampedOmega * seconds) + damping * omega / dampedOmega * sin(dampedOmega * seconds))
        }
    }
}

/**
 * Where a timeline is: [progress] from 0 to 1, and [alpha], the crossfade that stands in for the timeline under
 * reduce motion. Both are lambdas so they can be read in the draw phase only.
 */
@Stable
class TimelinePlayback(
    val progress: () -> Float,
    val alpha: () -> Float = { 1f },
) {
    /** [progress] as milliseconds into a timeline [durationMillis] long. */
    fun timeMillis(durationMillis: Int): Float = progress() * durationMillis
}

/**
 * Plays a timeline [durationMillis] long once, at a constant rate; change [key] to replay. Under reduce motion it
 * skips to the resting frame, which crossfades in over duration/short.
 */
@Composable
fun rememberTimelinePlayback(
    durationMillis: Int,
    key: Any? = Unit,
): TimelinePlayback {
    val reduceMotion = Android254Theme.reduceMotion
    val progress = remember(key) { Animatable(0f) }
    val alpha = remember(key) { Animatable(1f) }
    LaunchedEffect(progress, alpha, reduceMotion) {
        if (reduceMotion) {
            progress.snapTo(1f)
            alpha.snapTo(0f)
            alpha.animateTo(1f, tween(Android254MotionTokens.DURATION_SHORT_MILLIS))
        } else {
            alpha.snapTo(1f)
            progress.animateTo(1f, tween(durationMillis, easing = LinearEasing))
        }
    }
    return remember(progress, alpha) { TimelinePlayback(progress = { progress.value }, alpha = { alpha.value }) }
}

/**
 * Fades this element in on [window] of [playback]'s timeline ([timelineMillis] long), rising [riseBy] into place,
 * and applies the reduce-motion crossfade. Everything is read in the draw phase, so nothing recomposes per frame.
 */
fun Modifier.timelineFadeIn(
    playback: TimelinePlayback,
    timelineMillis: Int,
    window: TimelineWindow,
    riseBy: Dp = 0.dp,
): Modifier =
    graphicsLayer {
        val fraction = window.fractionAt(playback.timeMillis(timelineMillis))
        alpha = fraction * playback.alpha()
        translationY = riseBy.toPx() * (1f - fraction)
    }
