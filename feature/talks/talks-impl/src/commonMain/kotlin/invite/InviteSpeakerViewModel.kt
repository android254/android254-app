package ke.kotlinke.android254.feature.talks.impl.invite

import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import ke.kotlinke.android254.core.domain.analytics.Analytics
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.repository.MemberRepository
import ke.kotlinke.android254.core.domain.repository.TalkSubmissionRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.talks.PanelInvite
import ke.kotlinke.android254.core.domain.talks.PanelInviteStatus
import ke.kotlinke.android254.core.domain.talks.PanelRole
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Drives the Invite a speaker sheet: searches members as the author types, and invites the one they pick to the panel.
 *
 * @param submissionId the panel submission the invites go to.
 * @param members searches the members the author can invite.
 * @param talks reads the panel's invites and sends new ones.
 * @param analytics records each invite and whether it worked.
 */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class InviteSpeakerViewModel(
    private val submissionId: TalkSubmissionId,
    private val members: MemberRepository,
    private val talks: TalkSubmissionRepository,
    private val analytics: Analytics,
) : Android254ViewModel<InviteSpeakerUiState, InviteSpeakerEvent, InviteSpeakerEffect>(InviteSpeakerUiState()) {
    /**
     * The members matching the query, one page at a time. Typing is debounced, and a blank query shows nothing. Collect
     * it with the paging items of the screen.
     */
    val results: Flow<PagingData<Member>> =
        state
            .map { it.query.trim() }
            .distinctUntilChanged()
            .debounce { query ->
                if (query.isEmpty()) {
                    0L
                } else {
                    SEARCH_DEBOUNCE_MILLIS
                }
            }.flatMapLatest { query ->
                if (query.isEmpty()) {
                    flowOf(PagingData.empty())
                } else {
                    members.searchMembers(query)
                }
            }.cachedIn(viewModelScope)

    init {
        viewModelScope.launch {
            talks.observeSubmission(submissionId).collect { result ->
                if (result is DomainResult.Success) {
                    setState { copy(panel = result.value.panelists) }
                }
            }
        }
    }

    override fun onEvent(event: InviteSpeakerEvent) {
        when (event) {
            is InviteSpeakerEvent.QueryChanged -> {
                setState { copy(query = event.query, inviteFailed = false) }
            }

            is InviteSpeakerEvent.Invite -> {
                invite(event.memberId, event.role)
            }

            InviteSpeakerEvent.Closed -> {
                setState { copy(query = "", inviteFailed = false) }
            }
        }
    }

    private fun invite(
        memberId: MemberId,
        role: PanelRole,
    ) {
        val snapshot = state.value
        if (!snapshot.canInvite || memberId in snapshot.invitedMemberIds || memberId in snapshot.inviting) {
            return
        }
        viewModelScope.launch {
            setState { copy(inviting = inviting + memberId, inviteFailed = false) }
            val result = talks.invitePanelist(submissionId, memberId, role)
            analytics.track(
                PANELIST_INVITED,
                mapOf(
                    "role" to role.name,
                    "result" to
                        if (result is DomainResult.Success) {
                            "success"
                        } else {
                            "failure"
                        },
                ),
            )
            when (result) {
                is DomainResult.Success -> {
                    setState { copy(inviting = inviting - memberId, panel = panel.withInvite(result.value)) }
                }

                is DomainResult.Failure -> {
                    setState { copy(inviting = inviting - memberId, inviteFailed = true, inviteOffline = result.error == DomainError.Network) }
                }
            }
        }
    }

    private companion object {
        const val SEARCH_DEBOUNCE_MILLIS = 300L
        const val PANELIST_INVITED = "panelist_invited"
    }
}

/** This list with [invite] added, or replacing the invite to the same member. */
private fun List<PanelInvite>.withInvite(invite: PanelInvite): List<PanelInvite> = filter { it.member.id != invite.member.id } + invite

/**
 * What the Invite a speaker sheet shows. The matching members are in [InviteSpeakerViewModel.results].
 *
 * @property query the text in the search field. Cleared when the sheet closes, since the ViewModel outlives the sheet.
 * @property panel the invites already on the panel. Their members show as added.
 * @property inviting the members whose invite is being sent.
 * @property inviteFailed true when the last invite could not be sent. Cleared by the next search or invite, or when the sheet closes.
 * @property inviteOffline true when that invite failed because the server couldn't be reached.
 */
data class InviteSpeakerUiState(
    val query: String = "",
    val panel: List<PanelInvite> = emptyList(),
    val inviting: Set<MemberId> = emptySet(),
    val inviteFailed: Boolean = false,
    val inviteOffline: Boolean = false,
) {
    /** The members already on the panel, whatever their answer. They can't be invited again. */
    val invitedMemberIds: Set<MemberId>
        get() = panel.map { it.member.id }.toSet()

    /** How many invites are Pending or Accepted. A panel takes at most four. */
    val activeCount: Int
        get() = panel.count { it.status == PanelInviteStatus.Pending || it.status == PanelInviteStatus.Accepted }

    /** False once the panel has four active invites, so no member can be invited. */
    val canInvite: Boolean
        get() = activeCount < MAX_ACTIVE_INVITES

    private companion object {
        const val MAX_ACTIVE_INVITES = 4
    }
}

/** What the Invite a speaker sheet sends in. */
sealed interface InviteSpeakerEvent {
    /** The search field was edited. */
    data class QueryChanged(
        val query: String,
    ) : InviteSpeakerEvent

    /** The sheet closed. The search starts empty the next time it opens. */
    data object Closed : InviteSpeakerEvent

    /** Invite was tapped on a result, with the role chosen for that member. */
    data class Invite(
        val memberId: MemberId,
        val role: PanelRole,
    ) : InviteSpeakerEvent
}

/** What the Invite a speaker sheet does once. It has none yet; the sheet closes itself. */
sealed interface InviteSpeakerEffect
