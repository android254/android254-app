package ke.kotlinke.android254.feature.people.impl.profile

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.analytics.Analytics
import ke.kotlinke.android254.core.domain.auth.AuthRepository
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.community.ConnectionState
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
import ke.kotlinke.android254.core.platform.share.ShareService
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import ke.kotlinke.android254.feature.people.impl.PeopleLabels
import ke.kotlinke.android254.feature.people.impl.tagBadge
import ke.kotlinke.android254.feature.people.impl.talkMeta
import ke.kotlinke.android254.feature.people.impl.talkOverline
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlinx.coroutines.Job as CoroutineJob

private const val MEMBER_ID = "member_id"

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
    private var observeJob: CoroutineJob? = null
    private var openedLogged = false

    init {
        observe()
    }

    override fun onEvent(event: MemberProfileEvent) {
        when (event) {
            MemberProfileEvent.Connect -> {
                connect()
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
                        connections.observeConnectionState(memberId),
                        members.observeTalks(memberId),
                        topics.observeMyTopics(),
                        auth.auth,
                    ) { member, connection, talks, mine, authState -> Sources(member, connection, talks, mine, authState) }
                labels
                    .filterNotNull()
                    .flatMapLatest { labels ->
                        combine(sources, busy, confirmingRemove, requestingMentorship) { sources, busy, confirming, requesting ->
                            sources.toState(labels, busy, confirming, requesting)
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
    ): MemberProfileUiState {
        val member = (member as? DomainResult.Success)?.value ?: return MemberProfileUiState.Error
        val isMe = (authState as? AuthDomain.SignedIn)?.memberId == member.id
        val status =
            when {
                busy -> ConnectionStatus.Busy
                (connection as? DomainResult.Success)?.value is ConnectionState.Connected -> ConnectionStatus.Connected
                else -> ConnectionStatus.NotConnected
            }
        val now = clock.now()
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
        )
    }

    private fun connect() {
        if (busy.value) {
            return
        }
        viewModelScope.launch {
            busy.value = true
            when (val result = connections.connect(memberId)) {
                is DomainResult.Success -> {
                    analytics.track("member_connected", mapOf(MEMBER_ID to memberId.value, "source" to "profile"))
                }

                is DomainResult.Failure -> {
                    sendEffect(
                        if (result.error == DomainError.Unauthorized) {
                            MemberProfileEffect.SignInToConnect
                        } else {
                            MemberProfileEffect.ConnectFailed
                        },
                    )
                }
            }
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
