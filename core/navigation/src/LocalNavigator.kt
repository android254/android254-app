package ke.kotlinke.android254.core.navigation

import androidx.compose.runtime.staticCompositionLocalOf

/** The [Navigator] for the composition. Routes read it; Content composables take callbacks only. */
val LocalNavigator =
    staticCompositionLocalOf<Navigator> {
        error("No Navigator provided; wrap the content in AppNavigation")
    }

/**
 * True while the window shows panes beside each other, so a detail pane sits next to its list and needs no back arrow.
 * `AppNavigation` provides it; it's false anywhere else, such as in previews.
 */
val LocalMultiPane = staticCompositionLocalOf { false }
