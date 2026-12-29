package ke.kotlinke.android254.feature.quickconnect.impl.scan.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.analytics.Analytics
import ke.kotlinke.android254.core.domain.auth.AuthRepository
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.community.ConnectionState
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.sharedTopics
import ke.kotlinke.android254.core.domain.repository.ConnectionRepository
import ke.kotlinke.android254.core.domain.repository.MemberRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.result.getOrNull
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import ke.kotlinke.android254.feature.community.api.CommunityTabOrder
import ke.kotlinke.android254.feature.community.api.OpenCommunityTab
import ke.kotlinke.android254.feature.quickconnect.api.QuickConnectSource
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val MEMBER_CODE_PREFIX = "kke254:member:"
private const val FIRST_CONNECTION_COUNT = 1
private const val EVENT_OPENED = "quick_connect_opened"
private const val EVENT_SCANNED = "quick_connect_scanned"
private const val EVENT_CONNECTED = "quick_connect_connected"
private const val RESULT = "result"

internal class ScanViewModel(
    private val connections: ConnectionRepository,
    private val members: MemberRepository,
    private val auth: AuthRepository,
    private val openCommunityTab: OpenCommunityTab,
    private val analytics: Analytics,
    source: QuickConnectSource,
) : Android254ViewModel<ScanUiState, ScanEvent, ScanEffect>(ScanUiState()) {
    private var scannedPayload: String? = null
    private var working = false

    init {
        analytics.track(EVENT_OPENED, mapOf("source" to source.analyticsName()))
        viewModelScope.launch {
            auth.auth.collect { authState ->
                setState { copy(guest = authState !is AuthDomain.SignedIn) }
            }
        }
    }

    override fun onEvent(event: ScanEvent) {
        when (event) {
            is ScanEvent.Scanned -> {
                scanned(event.payload)
            }

            ScanEvent.ConnectTapped -> {
                connect()
            }

            ScanEvent.DismissSheet -> {
                dismiss()
            }

            ScanEvent.ScanAnother -> {
                setState { copy(sheet = ScanSheet.None) }
            }

            ScanEvent.ViewProfile -> {
                viewProfile()
            }

            ScanEvent.FindByName -> {
                openCommunityTab(CommunityTabOrder.PEOPLE)
                sendEffect(ScanEffect.OpenPeople)
            }
        }
    }

    private fun scanned(payload: String) {
        if (working || state.value.sheet != ScanSheet.None) {
            return
        }
        if (!payload.startsWith(MEMBER_CODE_PREFIX)) {
            trackScanned("not_member")
            sendEffect(ScanEffect.ShowToast(ScanToast.NotAMemberCode))
            return
        }
        working = true
        viewModelScope.launch {
            try {
                lookUp(payload)
            } finally {
                working = false
            }
        }
    }

    private suspend fun lookUp(payload: String) {
        when (val result = connections.lookUpCode(payload)) {
            is DomainResult.Success -> {
                val found = result.value
                val myTopics =
                    members
                        .observeMe()
                        .first()
                        .getOrNull()
                        ?.topics
                        ?.items
                        .orEmpty()
                scannedPayload = payload
                trackScanned("member")
                setState {
                    copy(
                        sheet =
                            ScanSheet.MemberFound(
                                member = found.member,
                                sharedTopics = sharedTopics(found.member, myTopics),
                                alreadyConnected = found.connection is ConnectionState.Connected,
                            ),
                    )
                }
            }

            is DomainResult.Failure -> {
                when (result.error) {
                    DomainError.NotFound -> {
                        trackScanned("not_member")
                        sendEffect(ScanEffect.ShowToast(ScanToast.NotAMemberCode))
                    }

                    is DomainError.Validation -> {
                        trackScanned("own_code")
                        sendEffect(ScanEffect.ShowToast(ScanToast.OwnCode))
                    }

                    else -> {
                        trackScanned("error")
                        sendEffect(ScanEffect.ShowToast(ScanToast.NetworkError))
                    }
                }
            }
        }
    }

    private fun connect() {
        val sheet = state.value.sheet as? ScanSheet.MemberFound ?: return
        val payload = scannedPayload ?: return
        if (sheet.connecting || sheet.alreadyConnected) {
            return
        }
        setState { copy(sheet = sheet.copy(connecting = true)) }
        viewModelScope.launch {
            when (val result = connections.connectByCode(payload)) {
                is DomainResult.Success -> {
                    connected(sheet.member, newlyConnected = true)
                }

                is DomainResult.Failure -> {
                    if (result.error is DomainError.Conflict) {
                        connected(sheet.member, newlyConnected = false)
                    } else {
                        setState { copy(sheet = sheet.copy(connecting = false)) }
                        sendEffect(ScanEffect.ShowToast(ScanToast.NetworkError))
                    }
                }
            }
        }
    }

    private suspend fun connected(
        member: Member,
        newlyConnected: Boolean,
    ) {
        val count =
            connections
                .observeNetwork()
                .first()
                .getOrNull()
                ?.connectionCount
        val first = count == FIRST_CONNECTION_COUNT
        if (newlyConnected) {
            analytics.track(EVENT_CONNECTED, mapOf("member_id" to member.id.value, "first" to first))
        }
        if (first) {
            setState { copy(sheet = ScanSheet.FirstConnection(member)) }
        } else {
            setState { copy(sheet = ScanSheet.None) }
            sendEffect(ScanEffect.ShowToast(ScanToast.Connected, member.displayName, member.id))
        }
    }

    private fun dismiss() {
        val sheet = state.value.sheet
        if (sheet is ScanSheet.MemberFound && sheet.connecting) {
            return
        }
        setState { copy(sheet = ScanSheet.None) }
    }

    private fun viewProfile() {
        val memberId: MemberId =
            when (val sheet = state.value.sheet) {
                is ScanSheet.MemberFound -> sheet.member.id
                is ScanSheet.FirstConnection -> sheet.member.id
                ScanSheet.None -> return
            }
        sendEffect(ScanEffect.OpenProfile(memberId))
    }

    private fun trackScanned(result: String) {
        analytics.track(EVENT_SCANNED, mapOf(RESULT to result))
    }

    private fun QuickConnectSource.analyticsName(): String =
        when (this) {
            QuickConnectSource.People -> "people"
            QuickConnectSource.Home -> "home"
        }
}
