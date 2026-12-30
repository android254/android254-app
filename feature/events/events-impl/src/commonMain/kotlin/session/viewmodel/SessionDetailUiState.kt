package ke.kotlinke.android254.feature.events.impl.session.viewmodel

import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.rules.Phase

sealed interface SessionDetailUiState {
    data object Loading : SessionDetailUiState

    data class Error(
        val offline: Boolean,
    ) : SessionDetailUiState

    data class Content(
        val session: Session,
        val phase: Phase,
        val number: Int? = null,
        val eventCancelled: Boolean = false,
        val saved: Boolean = false,
        val saveCount: Int = 0,
    ) : SessionDetailUiState
}

sealed interface SessionDetailEvent {
    data object Retry : SessionDetailEvent

    data object Shown : SessionDetailEvent

    data object Hidden : SessionDetailEvent

    data object SaveToggled : SessionDetailEvent

    data object ShareClicked : SessionDetailEvent

    data class SpeakerClicked(
        val memberId: MemberId,
    ) : SessionDetailEvent

    data class ResourceClicked(
        val url: String,
    ) : SessionDetailEvent
}

sealed interface SessionDetailEffect {
    data class OpenMember(
        val memberId: MemberId,
    ) : SessionDetailEffect

    data class OpenLink(
        val url: String,
    ) : SessionDetailEffect

    data object SaveFailed : SessionDetailEffect
}
