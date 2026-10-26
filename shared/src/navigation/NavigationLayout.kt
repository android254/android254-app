package ke.kotlinke.android254.navigation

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
