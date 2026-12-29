package ke.kotlinke.android254.feature.people.impl.connectionrequests.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.connectionrequests.ConnectionRequestRepository
import ke.kotlinke.android254.core.domain.connectionrequests.models.ConnectionRequestDomain
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.result.onFailure
import ke.kotlinke.android254.core.domain.result.onSuccess
import ke.kotlinke.android254.core.domain.safety.BlockRepository
import ke.kotlinke.android254.core.domain.safety.ReportRepository
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import ke.kotlinke.android254.feature.people.impl.profile.toAge
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.time.Clock

internal class ConnectionRequestsViewModel(
    private val requests: ConnectionRequestRepository,
    private val blocks: BlockRepository,
    private val reports: ReportRepository,
    private val clock: Clock,
) : Android254ViewModel<ConnectionRequestsUiState, ConnectionRequestsEvent, ConnectionRequestsEffect>(ConnectionRequestsUiState.Loading) {
    private var observing: Job? = null
    private var received: List<ConnectionRequestDomain> = emptyList()
    private var sentCount = 0
    private val busyIds = mutableSetOf<MemberId>()
    private val hiddenIds = mutableSetOf<MemberId>()

    init {
        observe()
    }

    override fun onEvent(event: ConnectionRequestsEvent) {
        when (event) {
            is ConnectionRequestsEvent.Accept -> accept(event.memberId)
            is ConnectionRequestsEvent.Ignore -> ignore(event.memberId)
            is ConnectionRequestsEvent.UndoIgnore -> undoIgnore(event.memberId)
            is ConnectionRequestsEvent.Report -> startReport(event.memberId)
            is ConnectionRequestsEvent.ReasonPicked -> updateLoaded { copy(reporting = reporting?.copy(reason = event.reason)) }
            ConnectionRequestsEvent.SendReport -> sendReport()
            ConnectionRequestsEvent.CancelReport -> updateLoaded { copy(reporting = null) }
            is ConnectionRequestsEvent.Block -> startBlock(event.memberId)
            ConnectionRequestsEvent.ConfirmBlock -> confirmBlock()
            ConnectionRequestsEvent.CancelBlock -> updateLoaded { copy(confirmingBlock = null) }
            ConnectionRequestsEvent.Retry -> retry()
            is ConnectionRequestsEvent.View -> sendEffect(ConnectionRequestsEffect.OpenProfile(event.memberId))
        }
    }

    private fun retry() {
        setState { ConnectionRequestsUiState.Loading }
        observe()
    }

    private fun observe() {
        observing?.cancel()
        observing =
            viewModelScope.launch {
                requests.observeRequests().collect { result ->
                    when (result) {
                        is DomainResult.Success -> {
                            received = result.value.received
                            sentCount = result.value.sentCount
                            render()
                        }

                        is DomainResult.Failure -> {
                            setState { ConnectionRequestsUiState.Error(offline = result.error == DomainError.Network) }
                        }
                    }
                }
            }
    }

    private fun render() {
        val now = clock.now()
        val models =
            received
                .filterNot { it.member.id in hiddenIds }
                .map { request ->
                    RequestModel(
                        memberId = request.member.id,
                        name = request.member.displayName,
                        avatarUrl = request.member.avatarUrl,
                        headline = request.member.headline,
                        age = (now - request.sentAt).toAge(),
                        sharedTopics = request.sharedTopics,
                        note = request.note,
                        busy = request.member.id in busyIds,
                    )
                }
        setState {
            val current = this as? ConnectionRequestsUiState.Loaded
            ConnectionRequestsUiState.Loaded(
                requests = models,
                sentCount = sentCount,
                reporting = current?.reporting,
                confirmingBlock = current?.confirmingBlock?.let { open -> models.firstOrNull { it.memberId == open.memberId } },
            )
        }
    }

    private fun updateLoaded(transform: ConnectionRequestsUiState.Loaded.() -> ConnectionRequestsUiState.Loaded) {
        setState {
            if (this is ConnectionRequestsUiState.Loaded) {
                transform()
            } else {
                this
            }
        }
    }

    private fun requestOf(memberId: MemberId): RequestModel? = (state.value as? ConnectionRequestsUiState.Loaded)?.requests?.firstOrNull { it.memberId == memberId }

    private fun accept(memberId: MemberId) {
        val request = requestOf(memberId) ?: return
        act(memberId) {
            requests
                .accept(memberId)
                .onSuccess { sendEffect(ConnectionRequestsEffect.NowConnected(request.firstName, memberId)) }
                .onFailure { sendEffect(ConnectionRequestsEffect.ActionFailed) }
        }
    }

    private fun ignore(memberId: MemberId) {
        val request = requestOf(memberId) ?: return
        act(memberId) {
            requests
                .ignore(memberId)
                .onSuccess { sendEffect(ConnectionRequestsEffect.Ignored(request.firstName, memberId)) }
                .onFailure { sendEffect(ConnectionRequestsEffect.ActionFailed) }
        }
    }

    private fun undoIgnore(memberId: MemberId) {
        viewModelScope.launch {
            requests.restore(memberId).onFailure { sendEffect(ConnectionRequestsEffect.ActionFailed) }
        }
    }

    private fun act(
        memberId: MemberId,
        action: suspend () -> Unit,
    ) {
        if (!busyIds.add(memberId)) {
            return
        }
        render()
        viewModelScope.launch {
            action()
            busyIds.remove(memberId)
            render()
        }
    }

    private fun startReport(memberId: MemberId) {
        val request = requestOf(memberId) ?: return
        updateLoaded { copy(reporting = ReportModel(memberId, request.firstName)) }
    }

    private fun sendReport() {
        val loaded = state.value as? ConnectionRequestsUiState.Loaded ?: return
        val reporting = loaded.reporting ?: return
        val reason = reporting.reason ?: return
        if (reporting.sending) {
            return
        }
        updateLoaded { copy(reporting = reporting.copy(sending = true)) }
        viewModelScope.launch {
            reports
                .report(reporting.memberId, reason)
                .onSuccess {
                    updateLoaded { copy(reporting = null) }
                    sendEffect(ConnectionRequestsEffect.ReportSent)
                }.onFailure {
                    updateLoaded { copy(reporting = reporting.copy(sending = false)) }
                    sendEffect(ConnectionRequestsEffect.ActionFailed)
                }
        }
    }

    private fun startBlock(memberId: MemberId) {
        val request = requestOf(memberId) ?: return
        updateLoaded { copy(confirmingBlock = request) }
    }

    private fun confirmBlock() {
        val loaded = state.value as? ConnectionRequestsUiState.Loaded ?: return
        val request = loaded.confirmingBlock ?: return
        updateLoaded { copy(confirmingBlock = null) }
        act(request.memberId) {
            blocks
                .block(request.memberId)
                .onSuccess {
                    hiddenIds += request.memberId
                    sendEffect(ConnectionRequestsEffect.Blocked(request.firstName))
                }.onFailure { sendEffect(ConnectionRequestsEffect.ActionFailed) }
        }
    }
}
