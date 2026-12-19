package ke.kotlinke.android254.core.navigation

import androidx.navigation3.runtime.NavKey

/** Changes the navigation state in response to user actions. */
interface Navigator {
    /** Adds [key] to the current tab's back stack. */
    fun push(key: NavKey)

    /**
     * Switches to [tab], keeping its stack as it was left. Selecting the current tab pops its
     * stack to the root.
     */
    fun selectTab(tab: TopLevelDestination)

    /**
     * Pops the current tab's stack when it is above its root, or switches to Home from another
     * tab's root. Returns `false` at Home's root, where nothing changes.
     */
    fun goBack(): Boolean

    /**
     * Selects [link]'s tab and replaces that tab's stack with [link]'s stack. Other tabs' stacks
     * are unchanged.
     */
    fun open(link: DeepLink)
}

/** [Navigator] over a [NavigationState]. */
class AppNavigator(
    private val state: NavigationState,
) : Navigator {
    override fun push(key: NavKey) {
        val stack = currentStack()
        if (key is DetailPaneKey) {
            // A tab keeps one open detail, so a new detail replaces the detail and sheets above the root.
            while (stack.size > 1 && stack.last().let { it is DetailPaneKey || it is SheetKey }) {
                stack.removeAt(stack.lastIndex)
            }
        }
        stack.add(key)
    }

    override fun selectTab(tab: TopLevelDestination) {
        if (tab != state.currentTab) {
            state.currentTab = tab
            return
        }
        val stack = currentStack()
        while (stack.size > 1) {
            stack.removeAt(stack.lastIndex)
        }
    }

    override fun goBack(): Boolean {
        val stack = currentStack()
        if (stack.size > 1) {
            stack.removeAt(stack.lastIndex)
            return true
        }
        if (state.currentTab != TopLevelDestination.Home) {
            state.currentTab = TopLevelDestination.Home
            return true
        }
        return false
    }

    override fun open(link: DeepLink) {
        val stack = state.backStacks.getValue(link.tab)
        state.currentTab = link.tab
        stack.clear()
        stack.addAll(link.stack)
    }

    private fun currentStack() = state.backStacks.getValue(state.currentTab)
}
