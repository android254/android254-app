package ke.kotlinke.android254.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.savedstate.serialization.SavedStateConfiguration

/**
 * Remembers the selected tab and one back stack per [TopLevelDestination], and survives
 * configuration changes and process death on Android.
 *
 * This is the supported way to create a [NavigationState]. [rootKeys] must have a key for every
 * tab, and [configuration] must register every [NavKey] that can appear on a stack.
 */
@Composable
fun rememberNavigationState(
    rootKeys: Map<TopLevelDestination, NavKey>,
    configuration: SavedStateConfiguration,
): NavigationState {
    val currentTabState =
        rememberSerializable(
            stateSerializer = TopLevelDestination.serializer(),
            configuration = configuration,
        ) {
            mutableStateOf(TopLevelDestination.Home)
        }
    val backStacks =
        TopLevelDestination.entries.associateWith { tab ->
            rememberNavBackStack(configuration, rootKeys.getValue(tab))
        }
    // Each back stack is remembered above, so the instances captured here stay the same.
    return remember(currentTabState) { NavigationState(currentTabState, backStacks) }
}

/**
 * The entries to show for the visible keys, in order: Home's stack, then the current tab's stack
 * when the current tab isn't Home.
 *
 * Each tab's stack gets its own decorators. [entryDecorators] is called once per tab stack. Its
 * default gives each stack a saveable state holder and a ViewModelStore. Pass a different list to
 * add decorators or replace these.
 */
@Composable
fun NavigationState.toDecoratedEntries(
    entryDecorators: @Composable () -> List<NavEntryDecorator<NavKey>> = {
        listOf(
            rememberSaveableStateHolderNavEntryDecorator<NavKey>(),
            rememberViewModelStoreNavEntryDecorator<NavKey>(),
        )
    },
    entryProvider: (NavKey) -> NavEntry<NavKey>,
): List<NavEntry<NavKey>> {
    val decoratedByTab =
        backStacks.mapValues { (_, stack) ->
            rememberDecoratedNavEntries(stack.toList(), entryDecorators(), entryProvider)
        }
    val visibleTabs =
        if (currentTab == TopLevelDestination.Home) {
            listOf(TopLevelDestination.Home)
        } else {
            listOf(TopLevelDestination.Home, currentTab)
        }
    return visibleTabs.flatMap { decoratedByTab.getValue(it) }
}
