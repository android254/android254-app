package ke.kotlinke.android254.feature.events.impl.detail.viewmodel

data class RsvpSignInUiState(
    val asking: Boolean = false,
    val signingIn: Boolean = false,
)

sealed interface RsvpSignInEvent {
    data object Shown : RsvpSignInEvent

    data object Hidden : RsvpSignInEvent

    data object SignInNeeded : RsvpSignInEvent

    data object SignInClicked : RsvpSignInEvent

    data object Dismissed : RsvpSignInEvent
}

sealed interface RsvpSignInEffect {
    data class OpenSignIn(
        val url: String,
    ) : RsvpSignInEffect

    data object SignInFailed : RsvpSignInEffect
}
