package ke.kotlinke.android254.feature.people.impl.profile

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.analytics.Analytics
import ke.kotlinke.android254.core.domain.auth.AuthRepository
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.community.ConnectionState
import ke.kotlinke.android254.core.domain.connectionrequests.ConnectionRequestRepository
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.MemberTalk
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.domain.people.sharedTopics
import ke.kotlinke.android254.core.domain.repository.ConnectionRepository
import ke.kotlinke.android254.core.domain.repository.MemberRepository
import ke.kotlinke.android254.core.domain.repository.TopicRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.result.onFailure
import ke.kotlinke.android254.core.domain.result.onSuccess
import ke.kotlinke.android254.core.domain.safety.BlockRepository
import ke.kotlinke.android254.core.domain.safety.ReportRepository
import ke.kotlinke.android254.core.platform.share.ShareService
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import ke.kotlinke.android254.feature.people.impl.PeopleLabels
import ke.kotlinke.android254.feature.people.impl.connectionrequests.viewmodel.ReportModel
import ke.kotlinke.android254.feature.people.impl.tagBadge
import ke.kotlinke.android254.feature.people.impl.talkMeta
import ke.kotlinke.android254.feature.people.impl.talkOverline
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Duration
import kotlinx.coroutines.Job as CoroutineJob

private const val MEMBER_ID = "member_id"
private const val SOURCE = "source"
private const val PROFILE_SOURCE = "profile"

/** A placeholder until a public profile page (and possibly deep links) exists. */
private const val PROFILE_BASE_URL = "https://android254.dev/members"

/**
 * Drives the Member profile: reads the member with the viewer's connection and topics, connects and removes, requests
 * mentorship and shares the profile.
 *
 * The Route resolves the people strings and sends them in with [MemberProfileEvent.LabelsResolved]. The screen stays
 * loading until it does.
 *
 * @param memberId the member to show.
 * @param members reads the member and their talks, and sends mentorship requests.
 * @param connections reads and changes the connection.
 * @param connectionRequests sends, withdraws, accepts and ignores connection requests.
 * @param blocks blocks the member.
 * @param reports reports the member to the organisers.
 * @param topics reads the viewer's topics, for what they have in common.
 * @param auth tells who the viewer is.
 * @param shareService opens the share sheet.
 * @param analytics records the open, connect, remove, mentorship and share events.
 * @param clock tells which talks are upcoming.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MemberProfileViewModel(
    private val memberId: MemberId,
    private val members: MemberRepository,
    private val connections: ConnectionRepository,
    private val connectionRequests: ConnectionRequestRepository,
    private val blocks: BlockRepository,
    private val reports: ReportRepository,
    private val topics: TopicRepository,
    private val auth: AuthRepository,
    private val shareService: ShareService,
    private val analytics: Analytics,
    private val clock: Clock = Clock.System,
) : Android254ViewModel<MemberProfileUiState, MemberProfileEvent, MemberProfileEffect>(MemberProfileUiState.Loading) {
    private val labels = MutableStateFlow<PeopleLabels?>(null)
    private val busy = MutableStateFlow(false)
    private val confirmingRemove = MutableStateFlow(false)
    private val requestingMentorship = MutableStateFlow(false)
    private val requestUi = MutableStateFlow(RequestUi())
    private var observeJob: CoroutineJob? = null
    private var openedLogged = false

    init {
        observe()
    }

    override fun onEvent(event: MemberProfileEvent) {
        when (event) {
            MemberProfileEvent.Connect -> {
                openConnectSheet()
            }

            is MemberProfileEvent.NoteChanged -> {
                requestUi.update { ui -> ui.copy(sheet = ui.sheet?.copy(note = event.note, failed = false)) }
            }

            MemberProfileEvent.SendRequest -> {
                sendRequest()
            }

            MemberProfileEvent.CancelSheet -> {
                requestUi.update { it.copy(sheet = null) }
            }

            MemberProfileEvent.RequestedTapped -> {
                requestUi.update { it.copy(confirmingWithdraw = true) }
            }

            MemberProfileEvent.KeepRequest -> {
                requestUi.update { it.copy(confirmingWithdraw = false) }
            }

            MemberProfileEvent.ConfirmWithdraw -> {
                requestUi.update { it.copy(confirmingWithdraw = false) }
                withdrawRequest()
            }

            MemberProfileEvent.UndoRequest -> {
                withdrawRequest()
            }

            MemberProfileEvent.AcceptRequest -> {
                acceptRequest()
            }

            MemberProfileEvent.IgnoreRequest -> {
                ignoreRequest()
            }

            MemberProfileEvent.UndoIgnore -> {
                restoreRequest()
            }

            MemberProfileEvent.ConnectedTapped -> {
                confirmingRemove.value = true
            }

            MemberProfileEvent.ConfirmRemove -> {
                remove()
            }

            MemberProfileEvent.CancelRemove -> {
                confirmingRemove.value = false
            }

            MemberProfileEvent.Report -> {
                startReport()
            }

            is MemberProfileEvent.ReasonPicked -> {
                requestUi.update { ui -> ui.copy(reporting = ui.reporting?.copy(reason = event.reason)) }
            }

            MemberProfileEvent.SendReport -> {
                sendReport()
            }

            MemberProfileEvent.CancelReport -> {
                requestUi.update { it.copy(reporting = null) }
            }

            MemberProfileEvent.Block -> {
                requestUi.update { it.copy(confirmingBlock = !it.blocking) }
            }

            MemberProfileEvent.ConfirmBlock -> {
                confirmBlock()
            }

            MemberProfileEvent.CancelBlock -> {
                requestUi.update { it.copy(confirmingBlock = false) }
            }

            MemberProfileEvent.RequestMentorship -> {
                requestMentorship()
            }

            MemberProfileEvent.Share -> {
                share()
            }

            is MemberProfileEvent.OpenLink -> {
                sendEffect(MemberProfileEffect.OpenUrl(event.url))
            }

            is MemberProfileEvent.TalkClicked -> {
                sendEffect(MemberProfileEffect.OpenSession(event.sessionId))
            }

            MemberProfileEvent.Retry -> {
                setState { MemberProfileUiState.Loading }
                observe()
            }

            is MemberProfileEvent.LabelsResolved -> {
                labels.value = event.labels
            }
        }
    }

    private fun observe() {
        observeJob?.cancel()
        observeJob =
            viewModelScope.launch {
                val sources =
                    combine(
                        members.observeMember(memberId),
                        connections.observeConnectionState(memberId).onEach { requestUi.update { it.copy(override = null) } },
                        members.observeTalks(memberId),
                        topics.observeMyTopics(),
                        auth.auth,
                    ) { member, connection, talks, mine, authState -> Sources(member, connection, talks, mine, authState) }
                labels
                    .filterNotNull()
                    .flatMapLatest { labels ->
                        combine(sources, busy, confirmingRemove, requestingMentorship, requestUi) { sources, busy, confirming, requesting, ui ->
                            sources.toState(labels, busy, confirming, requesting, ui)
                        }
                    }.collect { state ->
                        if (state is MemberProfileUiState.Loaded) {
                            logOpenedOnce()
                        }
                        setState { state }
                    }
            }
    }

    private fun Sources.toState(
        labels: PeopleLabels,
        busy: Boolean,
        confirming: Boolean,
        requesting: Boolean,
        ui: RequestUi,
    ): MemberProfileUiState {
        val member =
            when (member) {
                is DomainResult.Success -> member.value
                is DomainResult.Failure -> return MemberProfileUiState.Error(offline = member.error == DomainError.Network)
            }
        val isMe = (authState as? AuthDomain.SignedIn)?.memberId == member.id
        val now = clock.now()
        val connectionState = ui.override ?: (connection as? DomainResult.Success)?.value
        val status =
            when {
                busy -> ConnectionStatus.Busy
                connectionState is ConnectionState.Connected -> ConnectionStatus.Connected
                connectionState is ConnectionState.RequestSent -> ConnectionStatus.Requested
                connectionState is ConnectionState.RequestReceived -> ConnectionStatus.RequestReceived
                else -> ConnectionStatus.NotConnected
            }
        val received = (connectionState as? ConnectionState.RequestReceived)?.request
        return MemberProfileUiState.Loaded(
            name = member.displayName,
            avatarUrl = member.avatarUrl,
            headline = member.headline,
            tagBadge = tagBadge(member.tags),
            links = member.links.map { LinkModel(it.type, it.url.displayLink(), it.url) },
            isMe = isMe,
            connection = status,
            confirmingRemove = confirming,
            inCommon = sharedTopics(member, mine).map { it.name },
            talks = talks.map { TalkModel(it.sessionId, talkOverline(it, now, labels), it.title, talkMeta(it, labels)) },
            mentorshipVisible = member.acceptsMentees && !isMe,
            requestingMentorship = requesting,
            connectSheet = ui.sheet,
            confirmingWithdraw = ui.confirmingWithdraw,
            receivedRequest = received?.let { ReceivedRequestModel(it.note, (now - it.sentAt).toAge()) },
            canReportOrBlock = authState is AuthDomain.SignedIn && !isMe,
            reporting = ui.reporting,
            confirmingBlock = ui.confirmingBlock,
            blocking = ui.blocking,
        )
    }

    private fun openConnectSheet() {
        viewModelScope.launch {
            if (auth.auth.first() !is AuthDomain.SignedIn) {
                sendEffect(MemberProfileEffect.SignInToConnect)
            } else {
                requestUi.update { it.copy(sheet = ConnectSheetModel(note = "", sending = false, failed = false)) }
            }
        }
    }

    private fun sendRequest() {
        val sheet = requestUi.value.sheet ?: return
        if (sheet.sending) {
            return
        }
        val firstName = loaded()?.name?.firstWord().orEmpty()
        viewModelScope.launch {
            requestUi.update { it.copy(sheet = sheet.copy(sending = true, failed = false)) }
            connectionRequests
                .send(memberId, sheet.note.trim().ifBlank { null })
                .onSuccess { state ->
                    requestUi.update { it.copy(sheet = null, override = state) }
                    analytics.track("connection_request_sent", mapOf(MEMBER_ID to memberId.value, SOURCE to PROFILE_SOURCE))
                    sendEffect(
                        if (state is ConnectionState.Connected) {
                            MemberProfileEffect.NowConnected(firstName)
                        } else {
                            MemberProfileEffect.RequestSent(firstName)
                        },
                    )
                }.onFailure { error ->
                    requestUi.update { it.copy(sheet = sheet.copy(sending = false, failed = true, offline = error == DomainError.Network)) }
                }
        }
    }

    private fun withdrawRequest() {
        if (busy.value) {
            return
        }
        val firstName = loaded()?.name?.firstWord().orEmpty()
        viewModelScope.launch {
            busy.value = true
            connectionRequests
                .withdraw(memberId)
                .onSuccess {
                    requestUi.update { it.copy(override = ConnectionState.NotConnected) }
                    analytics.track("connection_request_withdrawn", mapOf(MEMBER_ID to memberId.value))
                    sendEffect(MemberProfileEffect.RequestWithdrawn(firstName))
                }.onFailure { sendEffect(MemberProfileEffect.RequestActionFailed) }
            busy.value = false
        }
    }

    private fun acceptRequest() {
        if (busy.value) {
            return
        }
        val firstName = loaded()?.name?.firstWord().orEmpty()
        viewModelScope.launch {
            busy.value = true
            connectionRequests
                .accept(memberId)
                .onSuccess { connection ->
                    requestUi.update { it.copy(override = ConnectionState.Connected(connection.connectedAt)) }
                    analytics.track("connection_request_accepted", mapOf(MEMBER_ID to memberId.value, SOURCE to PROFILE_SOURCE))
                    sendEffect(MemberProfileEffect.NowConnected(firstName))
                }.onFailure { sendEffect(MemberProfileEffect.RequestActionFailed) }
            busy.value = false
        }
    }

    private fun ignoreRequest() {
        if (busy.value) {
            return
        }
        val firstName = loaded()?.name?.firstWord().orEmpty()
        viewModelScope.launch {
            busy.value = true
            connectionRequests
                .ignore(memberId)
                .onSuccess {
                    requestUi.update { it.copy(override = ConnectionState.NotConnected) }
                    analytics.track("connection_request_ignored", mapOf(MEMBER_ID to memberId.value, SOURCE to PROFILE_SOURCE))
                    sendEffect(MemberProfileEffect.RequestIgnored(firstName))
                }.onFailure { sendEffect(MemberProfileEffect.RequestActionFailed) }
            busy.value = false
        }
    }

    private fun restoreRequest() {
        if (busy.value) {
            return
        }
        viewModelScope.launch {
            busy.value = true
            connectionRequests
                .restore(memberId)
                .onSuccess { requestUi.update { it.copy(override = null) } }
                .onFailure { sendEffect(MemberProfileEffect.RequestActionFailed) }
            busy.value = false
        }
    }

    private fun remove() {
        confirmingRemove.value = false
        if (busy.value) {
            return
        }
        viewModelScope.launch {
            busy.value = true
            when (connections.removeConnection(memberId)) {
                is DomainResult.Success -> analytics.track("connection_removed", mapOf(MEMBER_ID to memberId.value))
                is DomainResult.Failure -> sendEffect(MemberProfileEffect.RemoveFailed)
            }
            busy.value = false
        }
    }

    private fun requestMentorship() {
        val current = loaded() ?: return
        if (!current.mentorshipVisible || current.isMe || requestingMentorship.value) {
            return
        }
        viewModelScope.launch {
            requestingMentorship.value = true
            val (result, effect) =
                when (val outcome = members.requestMentorship(memberId)) {
                    is DomainResult.Success -> {
                        "sent" to MemberProfileEffect.MentorshipSent
                    }

                    is DomainResult.Failure -> {
                        if (outcome.error is DomainError.Conflict) {
                            "already" to MemberProfileEffect.MentorshipAlready(current.name.firstWord())
                        } else {
                            "failed" to MemberProfileEffect.MentorshipFailed
                        }
                    }
                }
            analytics.track("mentorship_requested", mapOf(MEMBER_ID to memberId.value, "result" to result))
            sendEffect(effect)
            requestingMentorship.value = false
        }
    }

    private fun startReport() {
        val firstName = loaded()?.name?.firstWord() ?: return
        requestUi.update { it.copy(reporting = ReportModel(memberId, firstName)) }
    }

    private fun sendReport() {
        val reporting = requestUi.value.reporting ?: return
        val reason = reporting.reason ?: return
        if (reporting.sending) {
            return
        }
        viewModelScope.launch {
            requestUi.update { it.copy(reporting = reporting.copy(sending = true)) }
            reports
                .report(memberId, reason)
                .onSuccess {
                    requestUi.update { it.copy(reporting = null) }
                    sendEffect(MemberProfileEffect.ReportSent)
                }.onFailure {
                    requestUi.update { it.copy(reporting = reporting.copy(sending = false)) }
                    sendEffect(MemberProfileEffect.RequestActionFailed)
                }
        }
    }

    private fun confirmBlock() {
        if (!requestUi.value.confirmingBlock) {
            return
        }
        val firstName = loaded()?.name?.firstWord().orEmpty()
        viewModelScope.launch {
            requestUi.update { it.copy(confirmingBlock = false, blocking = true) }
            blocks
                .block(memberId)
                .onSuccess { sendEffect(MemberProfileEffect.Blocked(firstName)) }
                .onFailure {
                    requestUi.update { it.copy(blocking = false) }
                    sendEffect(MemberProfileEffect.RequestActionFailed)
                }
        }
    }

    private fun share() {
        val current = loaded() ?: return
        shareService.shareText("${current.name} on Android254: $PROFILE_BASE_URL/${memberId.value}")
        analytics.track("member_profile_shared", mapOf(MEMBER_ID to memberId.value))
    }

    private fun logOpenedOnce() {
        if (openedLogged) {
            return
        }
        openedLogged = true
        analytics.track("member_profile_opened", mapOf(MEMBER_ID to memberId.value))
    }

    private fun loaded(): MemberProfileUiState.Loaded? = state.value as? MemberProfileUiState.Loaded

    private data class RequestUi(
        val sheet: ConnectSheetModel? = null,
        val confirmingWithdraw: Boolean = false,
        val override: ConnectionState? = null,
        val reporting: ReportModel? = null,
        val confirmingBlock: Boolean = false,
        val blocking: Boolean = false,
    )

    private class Sources(
        val member: DomainResult<Member>,
        val connection: DomainResult<ConnectionState>,
        val talks: List<MemberTalk>,
        val mine: List<Topic>,
        val authState: AuthDomain,
    )
}

private val WHITESPACE = Regex("\\s+")

private fun String.firstWord(): String = trim().split(WHITESPACE).first()

private fun String.displayLink(): String = removePrefix("https://").removePrefix("http://").removeSuffix("/")

private const val MINUTES_PER_HOUR = 60
private const val HOURS_PER_DAY = 24

internal fun Duration.toAge(): String {
    val minutes = inWholeMinutes.coerceAtLeast(1)
    return when {
        minutes < MINUTES_PER_HOUR -> "${minutes}m"
        inWholeHours < HOURS_PER_DAY -> "${inWholeHours}h"
        else -> "${inWholeDays}d"
    }
}
