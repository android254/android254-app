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

private const val CODE_OF_CONDUCT_URL = "https://github.com/android254/.github/blob/main/CODE_OF_CONDUCT.md"
private const val TERMS_URL = "https://github.com/android254/.github/blob/main/TERMS.md"

@Composable
fun WelcomeRoute() {
    val viewModel: WelcomeViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    val toasts = rememberToastController()
    val githubFailed = stringResource(Android254Strings.OnboardingWelcomeGithubFailed)
    val guestFailed = stringResource(Android254Strings.OnboardingWelcomeGuestFailed)
    val retry = stringResource(Android254Strings.OnboardingWelcomeRetry)
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is WelcomeEffect.OpenSignIn -> {
                uriHandler.openUri(effect.url)
            }

            is WelcomeEffect.ShowError -> {
                val (message, retryEvent) =
                    when (effect.message) {
                        WelcomeMessage.GithubFailed -> githubFailed to WelcomeEvent.ContinueWithGithub
                        WelcomeMessage.GuestFailed -> guestFailed to WelcomeEvent.ExploreAsGuest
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
        codeOfConductUrl = CODE_OF_CONDUCT_URL,
        termsUrl = TERMS_URL,
        onEvent = viewModel::onEvent,
    )
}
