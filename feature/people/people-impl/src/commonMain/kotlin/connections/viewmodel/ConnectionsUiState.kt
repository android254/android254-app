package ke.kotlinke.android254.feature.people.impl.connections.viewmodel

import ke.kotlinke.android254.core.domain.ids.MemberId

data class ConnectionsUiState(
    val offline: Boolean = false,
)

data class ConnectionModel(
    val id: MemberId,
    val name: String,
    val githubHandle: String,
    val avatarUrl: String?,
    val overline: String?,
)

sealed interface ConnectionsEvent {
    data class OpenMember(
        val memberId: MemberId,
    ) : ConnectionsEvent
}

sealed interface ConnectionsEffect {
    data class NavigateToMember(
        val memberId: MemberId,
    ) : ConnectionsEffect
}
