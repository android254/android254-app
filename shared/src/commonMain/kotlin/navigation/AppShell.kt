package ke.kotlinke.android254.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldLayout
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldValue
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.material3.adaptive.navigationsuite.rememberNavigationSuiteScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ke.kotlinke.android254.core.navigation.LocalHasUnreadNotifications
import ke.kotlinke.android254.core.navigation.LocalOpenNotifications
import ke.kotlinke.android254.core.navigation.NavigationState
import ke.kotlinke.android254.core.navigation.Navigator
import ke.kotlinke.android254.core.navigation.TopLevelDestination
import ke.kotlinke.android254.core.ui.components.Android254NavigationBar
import ke.kotlinke.android254.core.ui.components.Android254NavigationRail
import ke.kotlinke.android254.core.ui.components.NavigationItem
import ke.kotlinke.android254.core.ui.motion.LocalReduceMotion
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.notifications.api.NotificationsKey
import ke.kotlinke.android254.navigation.notifications.viewmodel.UnreadNotificationsEvent
import ke.kotlinke.android254.navigation.notifications.viewmodel.UnreadNotificationsViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * The app's adaptive frame: the navigation bar or rail for [state]'s tabs, with [content] beside it. [navigator] handles
 * tab taps, and the navigation hides while [NavigationState.showsNavigation] is false.
 */
@Composable
fun AppShell(
    navigator: Navigator,
    state: NavigationState,
    content: @Composable () -> Unit,
) {
    val layout = currentNavigationLayout()
    val unreadViewModel: UnreadNotificationsViewModel = koinViewModel()
    val unreadState by unreadViewModel.state.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        unreadViewModel.onEvent(UnreadNotificationsEvent.AppForegrounded)
    }
    AppShellContent(
        selectedTab = state.currentTab,
        onTabClick = navigator::selectTab,
        showsNavigation = state.showsNavigation(multiPane = layout == NavigationLayout.Rail),
        layout = layout,
        onOpenNotifications = { navigator.push(NotificationsKey) },
        hasUnreadNotifications = unreadState.hasUnread,
        content = content,
    )
}

/**
 * The stateless shell. [selectedTab] is shown as selected, and a tap on another tab calls [onTabClick]. [layout] picks
 * the bottom bar or the rail, and [showsNavigation] shows or hides it, animated unless reduce motion is on. The content is
 * clipped to its own bounds, so tab slides don't draw over the navigation.
 */
@Composable
fun AppShellContent(
    selectedTab: TopLevelDestination,
    onTabClick: (TopLevelDestination) -> Unit,
    showsNavigation: Boolean,
    layout: NavigationLayout,
    onOpenNotifications: () -> Unit = {},
    hasUnreadNotifications: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    // Items follow TopLevelDestination's order, so an index maps back to its tab.
    val tabs = TopLevelDestination.entries
    val items =
        listOf(
            NavigationItem(
                label = stringResource(Android254Strings.TabHome),
                icon = Android254Icons.Home,
                selectedIcon = Android254Icons.HomeFilled,
            ),
            NavigationItem(
                label = stringResource(Android254Strings.TabEvents),
                icon = Android254Icons.CalendarMonth,
                selectedIcon = Android254Icons.CalendarMonthFilled,
            ),
            NavigationItem(
                label = stringResource(Android254Strings.TabCommunity),
                icon = Android254Icons.Groups,
                selectedIcon = Android254Icons.GroupsFilled,
            ),
            NavigationItem(
                label = stringResource(Android254Strings.TabProfile),
                icon = Android254Icons.Person,
                selectedIcon = Android254Icons.PersonFilled,
            ),
        )
    val selectedIndex = tabs.indexOf(selectedTab)
    val onItemClick: (Int) -> Unit = { onTabClick(tabs[it]) }

    val navigationSuiteState = rememberNavigationSuiteScaffoldState()
    val reduceMotion = LocalReduceMotion.current
    LaunchedEffect(showsNavigation, reduceMotion) {
        val target =
            if (showsNavigation) {
                NavigationSuiteScaffoldValue.Visible
            } else {
                NavigationSuiteScaffoldValue.Hidden
            }
        when {
            reduceMotion -> navigationSuiteState.snapTo(target)
            showsNavigation -> navigationSuiteState.show()
            else -> navigationSuiteState.hide()
        }
    }

    val navigationSuiteType =
        when (layout) {
            NavigationLayout.Bar -> NavigationSuiteType.ShortNavigationBarCompact
            NavigationLayout.Rail -> NavigationSuiteType.WideNavigationRailCollapsed
        }
    val navigationInsets =
        when (layout) {
            NavigationLayout.Bar -> {
                WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)
            }

            NavigationLayout.Rail -> {
                WindowInsets.systemBars
                    .union(WindowInsets.displayCutout)
                    .only(WindowInsetsSides.Start)
            }
        }
    val consumeModifier =
        if (showsNavigation) {
            Modifier.consumeWindowInsets(navigationInsets)
        } else {
            Modifier
        }
    Box(modifier.fillMaxSize()) {
        NavigationSuiteScaffoldLayout(
            navigationSuite = {
                when (layout) {
                    NavigationLayout.Bar -> Android254NavigationBar(items = items, selectedIndex = selectedIndex, onItemClick = onItemClick)
                    NavigationLayout.Rail -> Android254NavigationRail(items = items, selectedIndex = selectedIndex, onItemClick = onItemClick)
                }
            },
            navigationSuiteType = navigationSuiteType,
            state = navigationSuiteState,
            // Clip so tab slides don't draw over the rail.
            content = {
                Box(Modifier.fillMaxSize().clipToBounds().then(consumeModifier)) {
                    CompositionLocalProvider(
                        LocalOpenNotifications provides onOpenNotifications,
                        LocalHasUnreadNotifications provides hasUnreadNotifications,
                    ) {
                        content()
                    }
                }
            },
        )
    }
}

/** Each layout, with its navigation shown and hidden. */
data class AppShellPreviewState(
    val layout: NavigationLayout,
    val showsNavigation: Boolean,
)

class AppShellPreviewProvider : PreviewParameterProvider<AppShellPreviewState> {
    override val values: Sequence<AppShellPreviewState> =
        NavigationLayout.entries.asSequence().flatMap { layout ->
            sequenceOf(true, false).map { AppShellPreviewState(layout, it) }
        }
}

@Android254ScreenPreviews
@Composable
private fun AppShellContentPreview(
    @PreviewParameter(AppShellPreviewProvider::class) preview: AppShellPreviewState,
) {
    ScreenPreviewWrapper {
        AppShellContent(
            selectedTab = TopLevelDestination.Home,
            onTabClick = {},
            showsNavigation = preview.showsNavigation,
            layout = preview.layout,
            onOpenNotifications = {},
        ) {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant))
        }
    }
}
