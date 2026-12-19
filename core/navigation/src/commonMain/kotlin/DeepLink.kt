package ke.kotlinke.android254.core.navigation

import androidx.navigation3.runtime.NavKey

/**
 * A resolved deep link: the tab to select and the keys that replace that tab's back stack. The
 * first key of [stack] is the tab's root.
 */
data class DeepLink(
    val tab: TopLevelDestination,
    val stack: List<NavKey>,
)
