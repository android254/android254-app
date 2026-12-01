package ke.kotlinke.android254.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldLayout
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldValue
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.material3.adaptive.navigationsuite.rememberNavigationSuiteScaffoldState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.navigation.LocalOpenAppMenu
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
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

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
    AppShellContent(
        selectedTab = state.currentTab,
        onTabClick = navigator::selectTab,
        showsNavigation = state.showsNavigation(multiPane = layout == NavigationLayout.Rail),
        layout = layout,
        onOpenNotifications = { navigator.push(NotificationsKey) },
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
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()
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
    Box(modifier.fillMaxSize()) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = false,
            drawerContent = {
                ModalDrawerSheet {
                    tabs.forEach { tab ->
                        val label =
                            when (tab) {
                                TopLevelDestination.Home -> stringResource(Android254Strings.TabHome)
                                TopLevelDestination.Events -> stringResource(Android254Strings.TabEvents)
                                TopLevelDestination.Community -> stringResource(Android254Strings.TabCommunity)
                                TopLevelDestination.Profile -> stringResource(Android254Strings.TabProfile)
                            }
                        val icon =
                            when (tab) {
                                TopLevelDestination.Home -> Android254Icons.Home
                                TopLevelDestination.Events -> Android254Icons.CalendarMonth
                                TopLevelDestination.Community -> Android254Icons.Groups
                                TopLevelDestination.Profile -> Android254Icons.Person
                            }
                        NavigationDrawerItem(
                            label = { Text(label) },
                            selected = selectedTab == tab,
                            onClick = {
                                onTabClick(tab)
                                coroutineScope.launch { drawerState.close() }
                            },
                            icon = { androidx.compose.material3.Icon(painterResource(icon), contentDescription = null) },
                        )
                    }
                }
            },
        ) {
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
                    Box(Modifier.fillMaxSize().clipToBounds()) {
                        CompositionLocalProvider(
                            LocalOpenAppMenu provides { coroutineScope.launch { drawerState.open() } },
                            LocalOpenNotifications provides onOpenNotifications,
                        ) {
                            content()
                        }
                    }
                },
            )
        }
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
