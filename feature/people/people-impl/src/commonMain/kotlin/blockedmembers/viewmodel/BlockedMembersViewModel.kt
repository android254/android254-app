package ke.kotlinke.android254.feature.people.impl.blockedmembers.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.people.MemberSummary
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.onFailure
import ke.kotlinke.android254.core.domain.result.onSuccess
import ke.kotlinke.android254.core.domain.safety.BlockRepository
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import kotlinx.coroutines.launch

internal class BlockedMembersViewModel(
    private val blocks: BlockRepository,
) : Android254ViewModel<BlockedMembersUiState, BlockedMembersEvent, BlockedMembersEffect>(BlockedMembersUiState.Loading) {
    init {
        load()
    }

    override fun onEvent(event: BlockedMembersEvent) {
        when (event) {
            is BlockedMembersEvent.UnblockClicked -> askToUnblock(event.memberId)
            BlockedMembersEvent.UnblockConfirmed -> unblock()
            BlockedMembersEvent.UnblockDismissed -> updateLoaded { copy(confirming = null) }
            BlockedMembersEvent.Retry -> load()
        }
    }

    private fun load() {
        setState { BlockedMembersUiState.Loading }
        viewModelScope.launch {
            blocks
                .blockedMembers()
                .onSuccess { members -> setState { BlockedMembersUiState.Loaded(members.map { it.toModel() }) } }
                .onFailure { error -> setState { BlockedMembersUiState.Error(offline = error == DomainError.Network) } }
        }
    }

    private fun askToUnblock(memberId: MemberId) {
        updateLoaded {
            when (memberId) {
                in unblockingIds -> this
                else -> copy(confirming = members.firstOrNull { it.id == memberId })
            }
        }
    }

    private fun unblock() {
        val member = (state.value as? BlockedMembersUiState.Loaded)?.confirming ?: return
        updateLoaded { copy(confirming = null, unblockingIds = unblockingIds + member.id) }
        viewModelScope.launch {
            blocks
                .unblock(member.id)
                .onSuccess {
                    updateLoaded { copy(members = members - member, unblockingIds = unblockingIds - member.id) }
                    sendEffect(BlockedMembersEffect.Unblocked(member.firstName))
                }.onFailure {
                    updateLoaded { copy(unblockingIds = unblockingIds - member.id) }
                    sendEffect(BlockedMembersEffect.UnblockFailed)
                }
        }
    }

    private fun updateLoaded(change: BlockedMembersUiState.Loaded.() -> BlockedMembersUiState.Loaded) {
        setState { (this as? BlockedMembersUiState.Loaded)?.change() ?: this }
    }
}

private fun MemberSummary.toModel(): BlockedMemberModel = BlockedMemberModel(id, displayName, githubHandle, avatarUrl)
