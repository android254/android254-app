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
import androidx.navigation3.scene.Scene
import androidx.savedstate.serialization.SavedStateConfiguration

/** The metadata key that records the tab an entry's stack belongs to. */
internal const val TAB_METADATA_KEY: String = "ke.kotlinke.android254.core.navigation.tab"

/** The tab this scene's top entry belongs to, or null when the entry has no tab. */
fun Scene<NavKey>.tab(): TopLevelDestination? = entries.last().metadata[TAB_METADATA_KEY] as? TopLevelDestination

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
        backStacks.mapValues { (tab, stack) ->
            val tabbedProvider = remember(tab, entryProvider) { entryProvider.withTab(tab) }
            rememberDecoratedNavEntries(stack.toList(), entryDecorators(), tabbedProvider)
        }
    val visibleTabs =
        if (currentTab == TopLevelDestination.Home) {
            listOf(TopLevelDestination.Home)
        } else {
            listOf(TopLevelDestination.Home, currentTab)
        }
    return visibleTabs.flatMap { decoratedByTab.getValue(it) }
}

/**
 * Wraps [entryProvider] so each entry records [tab] in its metadata. The entry keeps its key,
 * content key and existing metadata, so the scene roles still reach the scene strategies.
 */
internal fun ((NavKey) -> NavEntry<NavKey>).withTab(tab: TopLevelDestination): (NavKey) -> NavEntry<NavKey> =
    { key ->
        val entry = this(key)
        NavEntry(
            key = key,
            // A String, because Android's saveable state can only store Bundle-compatible keys.
            contentKey = "${tab.name}:${entry.contentKey}",
            metadata = entry.metadata + (TAB_METADATA_KEY to tab),
        ) { entry.Content() }
    }
