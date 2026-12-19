package ke.kotlinke.android254.core.ui.layout

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ke.kotlinke.android254.core.ui.theme.Android254Theme

/**
 * The width class a screen lays out for: Compact below 600dp, Medium from 600dp, Expanded from 840dp.
 * The Foldable book-portrait width (673dp) is Medium.
 */
enum class WideLayout {
    Compact,
    Medium,
    Expanded,
}

private val MEDIUM_MIN_WIDTH = 600.dp
private val EXPANDED_MIN_WIDTH = 840.dp

/** The width class for the window's current width. Reads the window container, as the app shell does. */
@Composable
fun rememberWideLayout(): WideLayout {
    val density = LocalDensity.current
    val widthDp =
        with(density) {
            LocalWindowInfo.current.containerSize.width
                .toDp()
        }
    return when {
        widthDp >= EXPANDED_MIN_WIDTH -> WideLayout.Expanded
        widthDp >= MEDIUM_MIN_WIDTH -> WideLayout.Medium
        else -> WideLayout.Compact
    }
}

/** The default side margin of a screen at this width: the screen margin when compact, wider from Medium up. */
@Composable
fun WideLayout.sideMargin(): Dp {
    val spacing = Android254Theme.spacing
    return when (this) {
        WideLayout.Compact -> spacing.screenMargin
        WideLayout.Medium -> spacing.space40
        WideLayout.Expanded -> spacing.space32
    }
}
