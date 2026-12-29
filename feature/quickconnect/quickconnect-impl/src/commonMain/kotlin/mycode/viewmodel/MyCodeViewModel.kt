package ke.kotlinke.android254.feature.quickconnect.impl.mycode.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.analytics.Analytics
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.repository.ConnectionRepository
import ke.kotlinke.android254.core.domain.repository.MemberRepository
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.result.onFailure
import ke.kotlinke.android254.core.domain.result.onSuccess
import ke.kotlinke.android254.core.platform.share.ShareService
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

private const val EVENT_SHARED = "quick_connect_code_shared"
private const val EVENT_RESET = "quick_connect_code_reset"

internal class MyCodeViewModel(
    private val connections: ConnectionRepository,
    private val members: MemberRepository,
    private val shareService: ShareService,
    private val analytics: Analytics,
) : Android254ViewModel<MyCodeUiState, MyCodeEvent, MyCodeEffect>(MyCodeUiState()) {
    private var observing: Job? = null

    init {
        observe()
    }

    override fun onEvent(event: MyCodeEvent) {
        when (event) {
            MyCodeEvent.Retry -> {
                setState { copy(code = MyCode.Loading) }
                observe()
            }

            MyCodeEvent.ShareTapped -> {
                share()
            }

            MyCodeEvent.ResetTapped -> {
                setState { copy(confirmingReset = true) }
            }

            MyCodeEvent.CancelReset -> {
                setState { copy(confirmingReset = false) }
            }

            MyCodeEvent.ConfirmReset -> {
                reset()
            }
        }
    }

    private fun observe() {
        observing?.cancel()
        observing =
            viewModelScope.launch {
                combine(connections.observeMyCode(), members.observeMe()) { code, me -> toCode(code, me) }
                    .collect { code -> setState { copy(code = code) } }
            }
    }

    private fun toCode(
        code: DomainResult<String>,
        me: DomainResult<Member>,
    ): MyCode {
        val payload = (code as? DomainResult.Success)?.value
        val member = (me as? DomainResult.Success)?.value
        return if (payload == null || member == null) {
            MyCode.Error
        } else {
            MyCode.Ready(
                payload = payload,
                name = member.displayName,
                handle = member.githubHandle,
                location = member.location,
            )
        }
    }

    private fun share() {
        val ready = state.value.code as? MyCode.Ready ?: return
        shareService.shareText("Connect with me on Android254: @${ready.handle}")
        analytics.track(EVENT_SHARED)
    }

    private fun reset() {
        if (state.value.resetting) {
            return
        }
        setState { copy(confirmingReset = false, resetting = true) }
        viewModelScope.launch {
            connections
                .resetMyCode()
                .onSuccess { payload ->
                    setState { copy(code = (code as? MyCode.Ready)?.copy(payload = payload) ?: code, resetting = false) }
                    analytics.track(EVENT_RESET)
                    sendEffect(MyCodeEffect.ShowToast(MyCodeToast.Reset))
                }.onFailure {
                    setState { copy(resetting = false) }
                    sendEffect(MyCodeEffect.ShowToast(MyCodeToast.ResetFailed))
                }
        }
    }
}
