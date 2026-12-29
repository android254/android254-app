package ke.kotlinke.android254.feature.people.impl.blockedmembers.viewmodel

import ke.kotlinke.android254.core.domain.ids.MemberId

sealed interface BlockedMembersUiState {
    data object Loading : BlockedMembersUiState

    data class Error(
        val offline: Boolean,
    ) : BlockedMembersUiState

    data class Loaded(
        val members: List<BlockedMemberModel>,
        val confirming: BlockedMemberModel? = null,
        val unblockingIds: Set<MemberId> = emptySet(),
    ) : BlockedMembersUiState
}

data class BlockedMemberModel(
    val id: MemberId,
    val name: String,
    val githubHandle: String,
    val avatarUrl: String?,
) {
    val firstName: String get() = name.trim().substringBefore(' ')
}

sealed interface BlockedMembersEvent {
    data class UnblockClicked(
        val memberId: MemberId,
    ) : BlockedMembersEvent

    data object UnblockConfirmed : BlockedMembersEvent

    data object UnblockDismissed : BlockedMembersEvent

    data object Retry : BlockedMembersEvent
}

sealed interface BlockedMembersEffect {
    data class Unblocked(
        val firstName: String,
    ) : BlockedMembersEffect

    data object UnblockFailed : BlockedMembersEffect
}
