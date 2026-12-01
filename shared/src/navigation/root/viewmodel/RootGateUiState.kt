package ke.kotlinke.android254.navigation.root.viewmodel

import ke.kotlinke.android254.core.domain.auth.models.AuthDomain

data class RootGateUiState(
    val destination: RootDestination = RootDestination.Loading,
)

enum class RootDestination { Loading, Welcome, Onboarding, App }

sealed interface RootGateEvent

sealed interface RootGateEffect

fun rootDestination(
    auth: AuthDomain,
    onboardingDone: Boolean,
): RootDestination =
    when (auth) {
        AuthDomain.SignedOut -> {
            RootDestination.Welcome
        }

        AuthDomain.Guest -> {
            RootDestination.App
        }

        is AuthDomain.SignedIn -> {
            when (onboardingDone) {
                true -> RootDestination.App
                false -> RootDestination.Onboarding
            }
        }
    }
