package ke.kotlinke.android254.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo

/** The navigation component the app shell shows at a window width. */
enum class NavigationLayout { Bar, Rail }

/** Windows narrower than this show the bottom bar. Wider windows show the rail. */
private const val RAIL_MIN_WIDTH_DP = 600

/** The bottom bar below 600dp, and the rail from 600dp up. */
fun navigationLayoutFor(widthDp: Int): NavigationLayout =
    if (widthDp < RAIL_MIN_WIDTH_DP) {
        NavigationLayout.Bar
    } else {
        NavigationLayout.Rail
    }

/** The layout for the window's current width. [AppShell] and [AppNavigation] both read it, so they always agree. */
@Composable
fun currentNavigationLayout(): NavigationLayout {
    val widthDp =
        with(LocalDensity.current) {
            LocalWindowInfo.current.containerSize.width
                .toDp()
                .value
                .toInt()
        }
    return navigationLayoutFor(widthDp)
}
