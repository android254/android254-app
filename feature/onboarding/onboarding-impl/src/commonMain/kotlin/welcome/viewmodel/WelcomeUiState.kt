package ke.kotlinke.android254.feature.onboarding.impl.welcome.viewmodel

import ke.kotlinke.android254.core.domain.legal.models.LegalLinksDomain

data class WelcomeUiState(
    val signingIn: Boolean = false,
    val continuingAsGuest: Boolean = false,
    val legalLinks: LegalLinksDomain? = null,
) {
    val busy: Boolean get() = signingIn || continuingAsGuest
}

sealed interface WelcomeEvent {
    data object ContinueWithGithub : WelcomeEvent

    data object ExploreAsGuest : WelcomeEvent
}

sealed interface WelcomeEffect {
    data class OpenSignIn(
        val url: String,
    ) : WelcomeEffect

    data class ShowError(
        val message: WelcomeMessage,
    ) : WelcomeEffect
}

enum class WelcomeMessage {
    GithubUnreachable,
    SignInFailed,
    GuestUnreachable,
    GuestFailed,
}
