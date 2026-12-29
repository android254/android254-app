package ke.kotlinke.android254.feature.people.impl.connectionrequests.viewmodel

import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.safety.models.ReportReasonDomain

sealed interface ConnectionRequestsUiState {
    data object Loading : ConnectionRequestsUiState

    data class Error(
        val offline: Boolean,
    ) : ConnectionRequestsUiState

    data class Loaded(
        val requests: List<RequestModel>,
        val sentCount: Int,
        val reporting: ReportModel? = null,
        val confirmingBlock: RequestModel? = null,
    ) : ConnectionRequestsUiState
}

data class RequestModel(
    val memberId: MemberId,
    val name: String,
    val avatarUrl: String?,
    val headline: String?,
    val age: String,
    val sharedTopics: List<String>,
    val note: String?,
    val busy: Boolean = false,
) {
    val firstName: String get() = name.trim().substringBefore(' ')
}

data class ReportModel(
    val memberId: MemberId,
    val firstName: String,
    val reason: ReportReasonDomain? = null,
    val sending: Boolean = false,
)

sealed interface ConnectionRequestsEvent {
    data class Accept(
        val memberId: MemberId,
    ) : ConnectionRequestsEvent

    data class Ignore(
        val memberId: MemberId,
    ) : ConnectionRequestsEvent

    data class UndoIgnore(
        val memberId: MemberId,
    ) : ConnectionRequestsEvent

    data class Report(
        val memberId: MemberId,
    ) : ConnectionRequestsEvent

    data class ReasonPicked(
        val reason: ReportReasonDomain,
    ) : ConnectionRequestsEvent

    data object SendReport : ConnectionRequestsEvent

    data object CancelReport : ConnectionRequestsEvent

    data class Block(
        val memberId: MemberId,
    ) : ConnectionRequestsEvent

    data object ConfirmBlock : ConnectionRequestsEvent

    data object CancelBlock : ConnectionRequestsEvent

    data object Retry : ConnectionRequestsEvent

    data class View(
        val memberId: MemberId,
    ) : ConnectionRequestsEvent
}

sealed interface ConnectionRequestsEffect {
    data class NowConnected(
        val firstName: String,
        val memberId: MemberId,
    ) : ConnectionRequestsEffect

    data class Ignored(
        val firstName: String,
        val memberId: MemberId,
    ) : ConnectionRequestsEffect

    data object ReportSent : ConnectionRequestsEffect

    data class Blocked(
        val firstName: String,
    ) : ConnectionRequestsEffect

    data object ActionFailed : ConnectionRequestsEffect

    data class OpenProfile(
        val memberId: MemberId,
    ) : ConnectionRequestsEffect
}
