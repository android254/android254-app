package ke.kotlinke.android254.core.ui.motion

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.ContentScale
import ke.kotlinke.android254.core.ui.theme.Android254Theme

/**
 * The [SharedTransitionScope] the screens share, or null where there is none (previews, tests, a window that shows
 * panes side by side). The navigation host provides it. A screen never reads it directly: use [sharedMorph].
 */
@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

/**
 * The [AnimatedVisibilityScope] of the destination that is composing, or null outside one. The navigation host provides
 * it for each entry, from the entry's own animated content scope.
 */
val LocalSharedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/** How [sharedMorph] carries an element across screens. */
enum class SharedMorphKind {
    /** The same content on both screens, such as a photo. The content is drawn once and moves between the bounds. */
    Element,

    /** An element whose content differs: both fade, scaled into the shared bounds. For a logo tile that becomes an avatar. */
    Bounds,

    /** Text in two styles: the bounds move and the text scales to fit, anchored at its start edge. */
    Text,
}

/**
 * Marks an element so it morphs between two screens that both use the same [key]: from the tapped card into the
 * detail header, and back when the viewer goes back. The bounds move on `Android254Theme.motion.spatial()`.
 *
 * It does nothing, and returns the modifier unchanged, when there is no [LocalSharedTransitionScope] or
 * [LocalSharedVisibilityScope] (previews, tests), when the host has turned shared elements off because two panes are
 * visible, and under reduce motion. A key must match on exactly one source on screen at a time, so a screen that shows
 * the same item twice keys only the one that was opened.
 *
 * @param key identifies the pair. Use the same value on both screens. Null marks nothing, for an element that only
 *   sometimes takes part.
 * @param kind how the content is carried, see [SharedMorphKind].
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedMorph(
    key: Any?,
    kind: SharedMorphKind = SharedMorphKind.Element,
): Modifier {
    val scope = LocalSharedTransitionScope.current
    val visibility = LocalSharedVisibilityScope.current
    if (key == null || scope == null || visibility == null || Android254Theme.reduceMotion) {
        return this
    }
    val spec = Android254Theme.motion.spatial<Rect>()
    val boundsTransform = BoundsTransform { _, _ -> spec }
    return with(scope) {
        val state = rememberSharedContentState(key)
        when (kind) {
            SharedMorphKind.Element -> {
                sharedElement(state, visibility, boundsTransform = boundsTransform)
            }

            SharedMorphKind.Bounds -> {
                sharedBounds(state, visibility, boundsTransform = boundsTransform)
            }

            SharedMorphKind.Text -> {
                sharedBounds(
                    state,
                    visibility,
                    boundsTransform = boundsTransform,
                    resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.FillWidth, Alignment.CenterStart),
                )
            }
        }
    }
}
