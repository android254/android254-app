package ke.kotlinke.android254.core.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape

/** State-layer and disabled opacities from Figma Actions (node 72:241). */
object Android254StateLayer {
    /** Pressed overlay drawn over a control's content colour. */
    const val PRESSED_OPACITY = 0.10f

    /** Disabled container for Filled, Tonal and Inverse, drawn in onSurface. */
    const val DISABLED_CONTAINER_OPACITY = 0.12f

    /** Disabled content for every style, drawn in onSurface. */
    const val DISABLED_CONTENT_OPACITY = 0.38f

    /** Disabled TextField field, drawn as a whole at 60% (Figma: TextField / Disabled, opacity 60). */
    const val DISABLED_FIELD_OPACITY = 0.60f

    const val SCANNER_SURROUND_OPACITY = 0.60f
}

/** [this] with its alpha scaled by [progress] (0 to 1). Used to fade a state layer or a focus ring in and out. */
internal fun Color.withStateProgress(progress: Float): Color = copy(alpha = alpha * progress.coerceIn(0f, 1f))

/**
 * The shared pressed state layer. [overlay] is the control's state-layer colour, already at [Android254StateLayer.PRESSED_OPACITY].
 * It fades in while [active] is true and out when it isn't, on the effects fast spring. Under reduce motion it snaps.
 */
@Composable
internal fun Modifier.stateLayer(
    overlay: Color,
    active: Boolean,
    shape: Shape = RectangleShape,
): Modifier {
    val progress by animateFloatAsState(
        targetValue =
            if (active) {
                1f
            } else {
                0f
            },
        animationSpec = Android254Theme.motion.effects<Float>(MotionSpeed.Fast),
        label = "stateLayer",
    )
    return if (progress == 0f) {
        this
    } else {
        background(overlay.withStateProgress(progress), shape)
    }
}
