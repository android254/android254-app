package ke.kotlinke.android254.navigation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import ke.kotlinke.android254.core.navigation.NavigationMotion
import ke.kotlinke.android254.core.ui.theme.Android254MotionTokens
import ke.kotlinke.android254.core.ui.theme.MotionSpeed

/** The scale a zooming screen starts from or ends at when it is the smaller of the two. */
private const val SMALLER_SCALE = 0.92f

/** The scale a zooming screen starts from or ends at when it is the larger of the two. */
private const val LARGER_SCALE = 1.08f

/**
 * The transition for a scene change with [motion]. Slides move both screens by the full width. Zooms scale and fade
 * both screens. Movement and scale use the spatial spring and fades the effects spring, both at the default speed.
 * Under [reduceMotion] every motion is a short crossfade.
 */
fun navigationTransition(
    motion: NavigationMotion,
    reduceMotion: Boolean,
): ContentTransform {
    if (reduceMotion) {
        return crossfade()
    }
    return when (motion) {
        NavigationMotion.SlideLeft -> slide(fromRight = true)
        NavigationMotion.SlideRight -> slide(fromRight = false)
        NavigationMotion.ZoomIn -> zoom(enterFrom = SMALLER_SCALE, exitTo = LARGER_SCALE)
        NavigationMotion.ZoomOut -> zoom(enterFrom = LARGER_SCALE, exitTo = SMALLER_SCALE)
    }
}

private fun crossfade(): ContentTransform =
    fadeIn(animationSpec = tween(Android254MotionTokens.DURATION_SHORT_MILLIS)) togetherWith
        fadeOut(animationSpec = tween(Android254MotionTokens.DURATION_SHORT_MILLIS))

/** The new screen enters from the right when [fromRight], and the old one leaves the other way. */
private fun slide(fromRight: Boolean): ContentTransform {
    val enter: EnterTransition =
        if (fromRight) {
            slideInHorizontally(animationSpec = Android254MotionTokens.spatialSpec(MotionSpeed.Default, false)) { fullWidth ->
                fullWidth
            }
        } else {
            slideInHorizontally(animationSpec = Android254MotionTokens.spatialSpec(MotionSpeed.Default, false)) { fullWidth ->
                -fullWidth
            }
        }
    val exit: ExitTransition =
        if (fromRight) {
            slideOutHorizontally(animationSpec = Android254MotionTokens.spatialSpec(MotionSpeed.Default, false)) { fullWidth ->
                -fullWidth
            }
        } else {
            slideOutHorizontally(animationSpec = Android254MotionTokens.spatialSpec(MotionSpeed.Default, false)) { fullWidth ->
                fullWidth
            }
        }
    return enter togetherWith exit
}

/** The new screen grows from [enterFrom] to full size as the old one grows or shrinks to [exitTo], both fading. */
private fun zoom(
    enterFrom: Float,
    exitTo: Float,
): ContentTransform {
    val enter: EnterTransition =
        fadeIn(animationSpec = Android254MotionTokens.effectsSpec(MotionSpeed.Default, false)) +
            scaleIn(
                animationSpec = Android254MotionTokens.spatialSpec(MotionSpeed.Default, false),
                initialScale = enterFrom,
            )
    val exit: ExitTransition =
        fadeOut(animationSpec = Android254MotionTokens.effectsSpec(MotionSpeed.Default, false)) +
            scaleOut(
                animationSpec = Android254MotionTokens.spatialSpec(MotionSpeed.Default, false),
                targetScale = exitTo,
            )
    return enter togetherWith exit
}
