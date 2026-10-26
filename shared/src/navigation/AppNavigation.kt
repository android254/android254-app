package ke.kotlinke.android254.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.navigation3.ui.NavDisplay
import ke.kotlinke.android254.core.navigation.AppNavigator
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.navigation.navigationEntryProvider
import ke.kotlinke.android254.core.navigation.navigationSavedStateConfiguration
import ke.kotlinke.android254.core.navigation.rememberNavigationState
import ke.kotlinke.android254.core.navigation.toDecoratedEntries
import ke.kotlinke.android254.core.ui.effects.CollectEvents
import org.koin.compose.getKoin
import org.koin.compose.koinInject

/**
 * The app's navigation: the adaptive shell with each tab's stack shown in a [NavDisplay]. Entries and saved-state
 * keys come from every module registered in Koin. Back is handled by [NavDisplay] only while the visible keys are more
 * than one, so back at Home's root leaves the app.
 */
@Composable
fun AppNavigation() {
    val koin = getKoin()
    val entryProvider = remember(koin) { koin.navigationEntryProvider() }
    val configuration = remember(koin) { koin.navigationSavedStateConfiguration() }
    val state = rememberNavigationState(appRootKeys, configuration)
    val navigator = remember(state) { AppNavigator(state) }
    val inbox = koinInject<DeepLinkInbox>()
    CollectEvents(inbox.events) { uri -> parseDeepLink(uri)?.let(navigator::open) }
    CompositionLocalProvider(LocalNavigator provides navigator) {
        AppShell(navigator = navigator, state = state) {
            NavDisplay(
                entries = state.toDecoratedEntries(entryProvider = entryProvider),
                onBack = { navigator.goBack() },
            )
        }
    }
}
