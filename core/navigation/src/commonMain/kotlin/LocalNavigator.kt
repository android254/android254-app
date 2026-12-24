package ke.kotlinke.android254.core.navigation

import androidx.compose.runtime.staticCompositionLocalOf

/** The [Navigator] for the composition. Routes read it; Content composables take callbacks only. */
val LocalNavigator =
    staticCompositionLocalOf<Navigator> {
        error("No Navigator provided; wrap the content in AppNavigation")
    }
