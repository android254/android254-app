package ke.kotlinke.android254.navigation.root.viewmodel

data class RootGateUiState(
    val destination: RootDestination = RootDestination.Loading,
)

enum class RootDestination { Loading, Welcome, App }

sealed interface RootGateEvent

sealed interface RootGateEffect
