package ke.kotlinke.android254.navigation.root

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ke.kotlinke.android254.feature.onboarding.impl.steps.OnboardingStepsRoute
import ke.kotlinke.android254.feature.onboarding.impl.welcome.WelcomeRoute
import ke.kotlinke.android254.navigation.AppNavigation
import ke.kotlinke.android254.navigation.root.viewmodel.RootDestination
import ke.kotlinke.android254.navigation.root.viewmodel.RootGateViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun RootGate() {
    val viewModel: RootGateViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    when (state.destination) {
        RootDestination.Loading -> Unit
        RootDestination.Welcome -> WelcomeRoute()
        RootDestination.Onboarding -> OnboardingStepsRoute()
        RootDestination.App -> AppNavigation()
    }
}
