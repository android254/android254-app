package ke.kotlinke.android254.navigation

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import ke.kotlinke.android254.core.ui.motion.LocalSharedTransitionScope
import ke.kotlinke.android254.core.ui.motion.LocalSharedVisibilityScope

/**
 * Wraps the navigation display in a [SharedTransitionLayout] so a screen can mark an element with `sharedMorph` and
 * have it morph into the next screen. [content] gets the layout's scope to pass to `NavDisplay`.
 *
 * While [enabled] is false, which is when two panes are visible and both ends of a morph are already on screen, the
 * scope isn't provided, so `sharedMorph` does nothing. The layout stays either way so the tree doesn't change when the
 * window resizes.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun SharedElementHost(
    enabled: Boolean,
    content: @Composable (scope: SharedTransitionScope) -> Unit,
) {
    SharedTransitionLayout {
        val scope = this
        CompositionLocalProvider(LocalSharedTransitionScope provides scope.takeIf { enabled }) {
            content(scope)
        }
    }
}

/**
 * A decorator that gives each entry's content the entry's own animated-content scope as `LocalSharedVisibilityScope`,
 * which `sharedMorph` needs to know when its entry is entering or leaving.
 */
@Composable
internal fun rememberSharedVisibilityEntryDecorator(): NavEntryDecorator<NavKey> =
    remember {
        NavEntryDecorator<NavKey>(
            decorate = { entry ->
                CompositionLocalProvider(LocalSharedVisibilityScope provides LocalNavAnimatedContentScope.current) {
                    entry.Content()
                }
            },
        )
    }
