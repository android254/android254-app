package ke.kotlinke.android254.feature.onboarding.impl.welcome

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ke.kotlinke.android254.core.ui.components.ToastTone
import ke.kotlinke.android254.core.ui.effects.CollectEffects
import ke.kotlinke.android254.core.ui.effects.ToastMessage
import ke.kotlinke.android254.core.ui.effects.rememberToastController
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.onboarding.impl.welcome.viewmodel.WelcomeEffect
import ke.kotlinke.android254.feature.onboarding.impl.welcome.viewmodel.WelcomeEvent
import ke.kotlinke.android254.feature.onboarding.impl.welcome.viewmodel.WelcomeMessage
import ke.kotlinke.android254.feature.onboarding.impl.welcome.viewmodel.WelcomeViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun WelcomeRoute() {
    val viewModel: WelcomeViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    val toasts = rememberToastController()
    val githubUnreachable = stringResource(Android254Strings.OnboardingWelcomeGithubFailed)
    val signInFailed = stringResource(Android254Strings.ProfileSignInFailed)
    val guestUnreachable = stringResource(Android254Strings.OnboardingWelcomeGuestFailed)
    val serverError = stringResource(Android254Strings.ServerError)
    val retry = stringResource(Android254Strings.OnboardingWelcomeRetry)
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is WelcomeEffect.OpenSignIn -> {
                uriHandler.openUri(effect.url)
            }

            is WelcomeEffect.ShowError -> {
                val (message, retryEvent) =
                    when (effect.message) {
                        WelcomeMessage.GithubUnreachable -> githubUnreachable to WelcomeEvent.ContinueWithGithub
                        WelcomeMessage.SignInFailed -> signInFailed to WelcomeEvent.ContinueWithGithub
                        WelcomeMessage.GuestUnreachable -> guestUnreachable to WelcomeEvent.ExploreAsGuest
                        WelcomeMessage.GuestFailed -> serverError to WelcomeEvent.ExploreAsGuest
                    }
                toasts.show(
                    ToastMessage(
                        message = message,
                        tone = ToastTone.Error,
                        actionLabel = retry,
                        onAction = { viewModel.onEvent(retryEvent) },
                    ),
                )
            }
        }
    }
    WelcomeContent(
        busy = state.busy,
        legalLinks = state.legalLinks,
        onEvent = viewModel::onEvent,
    )
}
