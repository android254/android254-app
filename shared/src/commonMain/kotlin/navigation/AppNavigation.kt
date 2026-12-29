package ke.kotlinke.android254.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.PaneScaffoldDirective
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberSupportingPaneSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.NavDisplay
import ke.kotlinke.android254.analytics.ScreenTracker
import ke.kotlinke.android254.core.domain.analytics.Analytics
import ke.kotlinke.android254.core.navigation.AppNavigator
import ke.kotlinke.android254.core.navigation.BottomSheetSceneStrategy
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.navigation.navigationEntryProvider
import ke.kotlinke.android254.core.navigation.navigationMotionFor
import ke.kotlinke.android254.core.navigation.navigationSavedStateConfiguration
import ke.kotlinke.android254.core.navigation.rememberNavigationState
import ke.kotlinke.android254.core.navigation.tab
import ke.kotlinke.android254.core.navigation.toDecoratedEntries
import ke.kotlinke.android254.core.ui.effects.CollectEffects
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.monitoring.NavigationBreadcrumbs
import ke.kotlinke.android254.monitoring.SentryBreadcrumbRecorder
import ke.kotlinke.android254.navigation.push.viewmodel.TappedPushEffect
import ke.kotlinke.android254.navigation.push.viewmodel.TappedPushViewModel
import org.koin.compose.getKoin
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/**
 * The app's navigation: the adaptive shell with each tab's stack shown in a [NavDisplay]. Entries and saved-state
 * keys come from every module registered in Koin. Back is handled by [NavDisplay] only while the visible keys are more
 * than one, so back at Home's root leaves the app.
 *
 * The scene strategies are tried in order: a bottom sheet for a [ke.kotlinke.android254.core.navigation.SheetKey], then
 * list-detail, then supporting pane, and a single pane otherwise. Both pane strategies use one directive, which has two
 * horizontal partitions on the rail's width and one below it.
 *
 * The display sits in a `SharedElementHost`, so a single-pane detail can morph from the tapped card (`sharedMorph`). With
 * two panes visible there's nothing to morph, and the host switches it off.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun AppNavigation() {
    val koin = getKoin()
    val entryProvider = remember(koin) { koin.navigationEntryProvider() }
    val configuration = remember(koin) { koin.navigationSavedStateConfiguration() }
    val state = rememberNavigationState(appRootKeys, configuration)
    val navigator = remember(state) { AppNavigator(state) }
    val inbox = koinInject<DeepLinkInbox>()
    CollectEffects(inbox.effects) { uri -> parseDeepLink(uri)?.let(navigator::open) }
    val tappedPushViewModel: TappedPushViewModel = koinViewModel()
    CollectEffects(tappedPushViewModel.effects) { effect ->
        when (effect) {
            is TappedPushEffect.Navigate -> navigator.push(effect.key)
        }
    }

    val analytics = koinInject<Analytics>()
    val screenTracker = remember(analytics) { ScreenTracker(analytics) }
    val breadcrumbs = remember { NavigationBreadcrumbs(SentryBreadcrumbRecorder()) }
    val topKey = state.visibleKeys.lastOrNull()
    LaunchedEffect(topKey) {
        topKey?.let {
            screenTracker.onVisible(it)
            breadcrumbs.onVisible(it)
        }
    }

    val reduceMotion = Android254Theme.reduceMotion
    val layout = currentNavigationLayout()
    val paneDirective = remember(layout) { paneScaffoldDirectiveFor(layout) }
    val sheetStrategy =
        remember(navigator) {
            BottomSheetSceneStrategy<NavKey>(
                onBack = { navigator.goBack() },
                container = { onDismissRequest, content -> AppSheet(onDismissRequest, content) },
            )
        }
    val listDetailStrategy = rememberListDetailSceneStrategy<NavKey>(directive = paneDirective)
    val supportingPaneStrategy = rememberSupportingPaneSceneStrategy<NavKey>(directive = paneDirective)
    val sceneStrategies =
        remember(sheetStrategy, listDetailStrategy, supportingPaneStrategy) {
            listOf(sheetStrategy, listDetailStrategy, supportingPaneStrategy)
        }

    CompositionLocalProvider(LocalNavigator provides navigator) {
        AppShell(navigator = navigator, state = state) {
            val sharedVisibilityDecorator = rememberSharedVisibilityEntryDecorator()
            SharedElementHost(enabled = layout != NavigationLayout.Rail) { sharedTransitionScope ->
                NavDisplay(
                    entries =
                        state.toDecoratedEntries(
                            entryDecorators = {
                                listOf(
                                    rememberSaveableStateHolderNavEntryDecorator<NavKey>(),
                                    rememberViewModelStoreNavEntryDecorator<NavKey>(),
                                    sharedVisibilityDecorator,
                                )
                            },
                            entryProvider = entryProvider,
                        ),
                    onBack = { navigator.goBack() },
                    sceneStrategies = sceneStrategies,
                    sharedTransitionScope = sharedTransitionScope,
                    transitionSpec = {
                        navigationTransition(
                            navigationMotionFor(initialState.tab(), targetState.tab(), isPop = false),
                            reduceMotion,
                        )
                    },
                    popTransitionSpec = { popTransition(reduceMotion) },
                    predictivePopTransitionSpec = { _ -> popTransition(reduceMotion) },
                )
            }
        }
    }
}

/** The pop transition for the tabs on each side, shared by the pop and the predictive back preview. */
private fun AnimatedContentTransitionScope<Scene<NavKey>>.popTransition(reduceMotion: Boolean): ContentTransform = navigationTransition(navigationMotionFor(initialState.tab(), targetState.tab(), isPop = true), reduceMotion)

/** Two horizontal partitions when [layout] is the rail, one otherwise. */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
private fun paneScaffoldDirectiveFor(layout: NavigationLayout): PaneScaffoldDirective =
    PaneScaffoldDirective.Default.copy(
        maxHorizontalPartitions =
            if (layout == NavigationLayout.Rail) {
                2
            } else {
                1
            },
    )
