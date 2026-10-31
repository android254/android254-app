package ke.kotlinke.android254.core.navigation

import androidx.compose.runtime.MutableState
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey

/**
 * The selected tab and every tab's back stack. Home is the start tab, and a tab's root is the
 * first key of its stack.
 *
 * Don't construct this directly. Use [rememberNavigationState], the safe, supported way to get a
 * state that survives recreation.
 */
class NavigationState(
    private val currentTabState: MutableState<TopLevelDestination>,
    val backStacks: Map<TopLevelDestination, NavBackStack<NavKey>>,
) {
    var currentTab: TopLevelDestination
        get() = currentTabState.value
        set(value) {
            currentTabState.value = value
        }

    /** Home's stack, followed by the current tab's stack when the current tab isn't Home. */
    val visibleKeys: List<NavKey>
        get() {
            val home = backStacks.getValue(TopLevelDestination.Home)
            if (currentTab == TopLevelDestination.Home) {
                return home.toList()
            }
            return home + backStacks.getValue(currentTab)
        }

    /**
     * True when the current tab's stack holds only its root, when every key above the root is a
     * [SheetKey], or when [multiPane] and every key above the root is a [DetailPaneKey],
     * [SupportingPaneKey] or [SheetKey]. Multi-pane windows show a rail and panes beside each
     * other, so they keep navigation visible for panes.
     */
    fun showsNavigation(multiPane: Boolean): Boolean =
        backStacks.getValue(currentTab).drop(1).all { key ->
            key is SheetKey || (multiPane && (key is DetailPaneKey || key is SupportingPaneKey))
        }
}
