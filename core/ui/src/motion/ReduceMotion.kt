package ke.kotlinke.android254.core.ui.motion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Whether the platform asks for reduced motion. Components swap springs, pulses and slides for static
 * or instant alternatives when it's true. Android254Theme provides this value to its subtree.
 */
@Composable
expect fun rememberReduceMotion(): Boolean

/** The reduce-motion flag for a subtree. Read it through `Android254Theme.reduceMotion`. */
val LocalReduceMotion = staticCompositionLocalOf { false }
