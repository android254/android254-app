package ke.kotlinke.android254.feature.people.impl.blockedmembers.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.people.MemberSummary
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
            is BlockedMembersEvent.Unblock -> unblock(event.memberId)
            BlockedMembersEvent.Retry -> load()
        }
    }

    private fun load() {
        setState { BlockedMembersUiState.Loading }
        viewModelScope.launch {
            blocks
                .blockedMembers()
                .onSuccess { members -> setState { BlockedMembersUiState.Loaded(members.map { it.toModel() }) } }
                .onFailure { setState { BlockedMembersUiState.Error } }
        }
    }

    private fun unblock(memberId: MemberId) {
        val loaded = state.value as? BlockedMembersUiState.Loaded ?: return
        val member = loaded.members.firstOrNull { it.id == memberId } ?: return
        if (memberId in loaded.unblockingIds) {
            return
        }
        updateLoaded { copy(unblockingIds = unblockingIds + memberId) }
        viewModelScope.launch {
            blocks
                .unblock(memberId)
                .onSuccess {
                    updateLoaded { copy(members = members - member, unblockingIds = unblockingIds - memberId) }
                    sendEffect(BlockedMembersEffect.Unblocked(member.name.trim().substringBefore(' ')))
                }.onFailure {
                    updateLoaded { copy(unblockingIds = unblockingIds - memberId) }
                    sendEffect(BlockedMembersEffect.UnblockFailed)
                }
        }
    }

    private fun updateLoaded(change: BlockedMembersUiState.Loaded.() -> BlockedMembersUiState.Loaded) {
        setState { (this as? BlockedMembersUiState.Loaded)?.change() ?: this }
    }
}

private fun MemberSummary.toModel(): BlockedMemberModel = BlockedMemberModel(id, displayName, githubHandle, avatarUrl)
