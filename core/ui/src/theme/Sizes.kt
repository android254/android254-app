package ke.kotlinke.android254.core.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

/** Component sizes shared across the app. */
@Immutable
object Android254Sizes {
    /** Minimum touch target for any interactive element. */
    val touchMin = 48.dp
    val iconContainer = 40.dp
    val iconSm = 16.dp
    val iconMd = 20.dp
    val iconLg = 24.dp
}

internal val LocalSizes = staticCompositionLocalOf { Android254Sizes }
