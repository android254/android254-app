package ke.kotlinke.android254.feature.quickconnect.impl.scan.viewmodel

import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.Topic

data class ScanUiState(
    val guest: Boolean = false,
    val sheet: ScanSheet = ScanSheet.None,
)

sealed interface ScanSheet {
    data object None : ScanSheet

    data class MemberFound(
        val member: Member,
        val sharedTopics: List<Topic>,
        val alreadyConnected: Boolean,
        val connecting: Boolean = false,
    ) : ScanSheet

    data class FirstConnection(
        val member: Member,
    ) : ScanSheet
}

sealed interface ScanEvent {
    data class Scanned(
        val payload: String,
    ) : ScanEvent

    data object ConnectTapped : ScanEvent

    data object DismissSheet : ScanEvent

    data object ScanAnother : ScanEvent

    data object ViewProfile : ScanEvent

    data object FindByName : ScanEvent
}

enum class ScanToast { NotAMemberCode, OwnCode, NetworkError, Connected }

sealed interface ScanEffect {
    data class ShowToast(
        val kind: ScanToast,
        val name: String? = null,
        val memberId: MemberId? = null,
    ) : ScanEffect

    data class OpenProfile(
        val memberId: MemberId,
    ) : ScanEffect

    data object OpenPeople : ScanEffect
}
