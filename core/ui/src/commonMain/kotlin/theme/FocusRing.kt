package ke.kotlinke.android254.core.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalInspectionMode

/**
 * The shared focus indicator for every focusable control. Outside [shape]'s edge it draws a [Android254Sizes.focusGap]
 * surface gap, then a [Android254Sizes.focusRing] onSurface ring beyond the gap, so the ring's outer edge sits about
 * 5dp out. Nothing is drawn when [focused] is false, or when the user isn't navigating by keyboard or D-pad (touch
 * mode). Compose can hand focus to the first focusable on its own, and that must not paint a ring nobody asked for.
 * Previews and screenshot tests (inspection mode) always draw it, so forced Focused samples still render.
 *
 * The ring fades in and out on the effects fast spring when [focused] changes, and snaps under reduce motion.
 *
 * Only the area outside the shape is painted, so the control's own fill, border and content are untouched. The
 * indicator never changes layout size or touch targets. It draws past the bounds, and a parent that clips cuts it off.
 */
@Composable
internal fun Modifier.focusRing(
    focused: Boolean,
    shape: Shape,
): Modifier {
    val visible =
        focused && (LocalInspectionMode.current || LocalInputModeManager.current.inputMode == InputMode.Keyboard)
    val progress by animateFloatAsState(
        targetValue =
            if (visible) {
                1f
            } else {
                0f
            },
        animationSpec = Android254Theme.motion.effects<Float>(MotionSpeed.Fast),
        label = "focusRing",
    )
    if (progress == 0f) {
        return this
    }
    val sizes = Android254Theme.sizes
    val ringColor = MaterialTheme.colorScheme.onSurface.withStateProgress(progress)
    val gapColor = MaterialTheme.colorScheme.surface.withStateProgress(progress)
    return drawWithContent {
        drawContent()
        val path = shape.createOutline(size, layoutDirection, this).toPath()
        val gapWidth = sizes.focusGap.toPx()
        val outerWidth = gapWidth + sizes.focusRing.toPx()
        // A stroke centred on the edge, clipped to outside the shape, paints the band outside it. The ring band goes
        // out to gap + ring. The gap band, drawn over it, covers the part nearest the shape, so the ring starts past the gap.
        clipPath(path, ClipOp.Difference) {
            drawPath(path, ringColor, style = Stroke(width = outerWidth * 2))
            drawPath(path, gapColor, style = Stroke(width = gapWidth * 2))
        }
    }
}

private fun Outline.toPath(): Path =
    when (this) {
        is Outline.Rectangle -> Path().apply { addRect(rect) }
        is Outline.Rounded -> Path().apply { addRoundRect(roundRect) }
        is Outline.Generic -> path
    }
