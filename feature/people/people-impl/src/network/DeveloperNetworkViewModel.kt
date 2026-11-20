package ke.kotlinke.android254.feature.people.impl.network

import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.map
import ke.kotlinke.android254.core.domain.analytics.Analytics
import ke.kotlinke.android254.core.domain.community.Network
import ke.kotlinke.android254.core.domain.connectivity.ConnectivityMonitor
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.domain.people.sharedTopics
import ke.kotlinke.android254.core.domain.repository.AuthRepository
import ke.kotlinke.android254.core.domain.repository.AuthState
import ke.kotlinke.android254.core.domain.repository.ConnectionRepository
import ke.kotlinke.android254.core.domain.repository.MemberRepository
import ke.kotlinke.android254.core.domain.repository.TopicRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import ke.kotlinke.android254.feature.people.impl.PeopleLabels
import ke.kotlinke.android254.feature.people.impl.cardOverline
import ke.kotlinke.android254.feature.people.impl.memberOverline
import ke.kotlinke.android254.feature.people.impl.sharedTopicsLine
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val SEARCH_DEBOUNCE_MILLIS = 300L
private const val MAX_AVATARS = 6
private val WHITESPACE = Regex("\\s+")

/**
 * Drives the Developer network: the search and chips, the "Your network" card, People you should meet, the member
 * list, connecting from a card and opening a profile.
 *
 * The Route resolves the people strings and sends them in with [DeveloperNetworkEvent.LabelsResolved]. The member list
 * and the suggestions stay empty until it does.
 *
 * @param memberRepository reads the directory and the suggestions.
 * @param connections reads the network and connects.
 * @param topics reads the viewer's topics.
 * @param auth tells whether the viewer is a guest.
 * @param analytics records filter choices and connects.
 * @param connectivity tells whether the device is offline.
 */
@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class DeveloperNetworkViewModel(
    private val memberRepository: MemberRepository,
    private val connections: ConnectionRepository,
    private val topics: TopicRepository,
    auth: AuthRepository,
    private val analytics: Analytics,
    connectivity: ConnectivityMonitor,
) : Android254ViewModel<DeveloperNetworkUiState, DeveloperNetworkEvent, DeveloperNetworkEffect>(DeveloperNetworkUiState()) {
    /** The query the directory uses, which follows the typed query after a pause. */
    private val searchQuery = MutableStateFlow("")
    private val labels = MutableStateFlow<PeopleLabels?>(null)
    private val retries = MutableStateFlow(0)
    private val mapExpanded = MutableStateFlow(false)
    private val viewerAvatarUrl = MutableStateFlow<String?>(null)
    private val appliedFilter = state.map { it.filter }.distinctUntilChanged()

    /** The suggestions as the repository sent them, and the ones connected from here, which stay on screen. */
    private val suggested = MutableStateFlow<List<Member>>(emptyList())
    private val connectedHere = MutableStateFlow<List<Member>>(emptyList())
    private val connecting = MutableStateFlow<Set<MemberId>>(emptySet())
    private var shownOrder = emptyList<MemberId>()

    /** The directory, narrowed by the query and the chip. */
    val members: Flow<PagingData<MemberRowModel>> =
        combine(searchQuery, appliedFilter, labels.filterNotNull(), topics.observeMyTopics(), retries) { query, filter, labels, mine, _ ->
            Directory(query, filter, labels, mine)
        }.flatMapLatest { directory ->
            val tag = (directory.filter as? PeopleFilter.Tag)?.id
            val openToWork = directory.filter == PeopleFilter.OpenToWork
            memberRepository.observeDirectory(directory.query, tag, openToWork).map { page ->
                page.map { it.toRow(directory.mine, directory.labels) }
            }
        }.cachedIn(viewModelScope)

    init {
        viewModelScope.launch {
            state
                .map { it.query }
                .distinctUntilChanged()
                .debounce(SEARCH_DEBOUNCE_MILLIS)
                .collect { searchQuery.value = it }
        }
        viewModelScope.launch {
            connectivity.isOnline.collect { online -> setState { copy(offline = !online) } }
        }
        viewModelScope.launch {
            auth.authState.collect { auth -> setState { copy(guest = auth !is AuthState.SignedIn) } }
        }
        viewModelScope.launch {
            retries
                .flatMapLatest { connections.observeNetwork().map<DomainResult<Network>, NetworkSection> { it.toSection() }.onStart { emit(NetworkSection.Loading) } }
                .combine(mapExpanded) { network, expanded -> network.withExpanded(expanded) }
                .combine(viewerAvatarUrl) { network, avatar -> network.withViewerAvatar(avatar) }
                .collect { network -> setState { copy(network = network) } }
        }
        viewModelScope.launch {
            memberRepository.observeMe().collect { me -> viewerAvatarUrl.value = (me as? DomainResult.Success)?.value?.avatarUrl }
        }
        viewModelScope.launch {
            retries.flatMapLatest { memberRepository.observeSuggestions() }.collect { suggested.value = it }
        }
        viewModelScope.launch {
            combine(suggested, connectedHere, connecting, topics.observeMyTopics(), labels.filterNotNull()) { raw, connected, busy, mine, labels ->
                val ordered = raw.toMutableList()
                connected.filter { member -> raw.none { it.id == member.id } }.forEach { member ->
                    ordered.add(shownOrder.indexOf(member.id).coerceIn(0, ordered.size), member)
                }
                shownOrder = ordered.map { it.id }
                val connectedIds = connected.mapTo(HashSet()) { it.id }
                ordered.map { it.toSuggestion(mine, labels, it.id in connectedIds, it.id in busy) }
            }.collect { cards -> setState { copy(suggestions = cards) } }
        }
    }

    override fun onEvent(event: DeveloperNetworkEvent) {
        when (event) {
            is DeveloperNetworkEvent.QueryChanged -> {
                setState { copy(query = event.query) }
            }

            is DeveloperNetworkEvent.FilterSelected -> {
                setState { copy(filter = event.filter) }
                analytics.track(EVENT_FILTER_SELECTED, mapOf("filter" to event.filter.analyticsName()))
            }

            DeveloperNetworkEvent.ClearSearch -> {
                searchQuery.value = ""
                setState { copy(query = "", filter = PeopleFilter.Everyone) }
            }

            DeveloperNetworkEvent.ToggleMap -> {
                mapExpanded.update { !it }
            }

            is DeveloperNetworkEvent.Connect -> {
                connect(event.memberId)
            }

            is DeveloperNetworkEvent.OpenMember -> {
                setState { copy(selectedMemberId = event.memberId.value) }
                sendEffect(DeveloperNetworkEffect.NavigateToMember(event.memberId))
            }

            DeveloperNetworkEvent.Retry -> {
                retries.update { it + 1 }
            }

            is DeveloperNetworkEvent.LabelsResolved -> {
                labels.value = event.labels
            }
        }
    }

    private fun connect(memberId: MemberId) {
        if (memberId in connecting.value || connectedHere.value.any { it.id == memberId }) {
            return
        }
        viewModelScope.launch {
            connecting.update { it + memberId }
            when (val result = connections.connect(memberId)) {
                is DomainResult.Success -> {
                    suggested.value.firstOrNull { it.id == memberId }?.let { member -> connectedHere.update { it + member } }
                    analytics.track(EVENT_MEMBER_CONNECTED, mapOf("member_id" to memberId.value, "source" to SOURCE_SUGGESTION))
                }

                is DomainResult.Failure -> {
                    val effect =
                        if (result.error == DomainError.Unauthorized) {
                            DeveloperNetworkEffect.SignInToConnect
                        } else {
                            DeveloperNetworkEffect.ConnectFailed
                        }
                    sendEffect(effect)
                }
            }
            connecting.update { it - memberId }
        }
    }

    private data class Directory(
        val query: String,
        val filter: PeopleFilter,
        val labels: PeopleLabels,
        val mine: List<Topic>,
    )

    private companion object {
        const val EVENT_FILTER_SELECTED = "people_filter_selected"
        const val EVENT_MEMBER_CONNECTED = "member_connected"
        const val SOURCE_SUGGESTION = "suggestion"
    }
}

private fun PeopleFilter.analyticsName(): String =
    when (this) {
        PeopleFilter.Everyone -> "everyone"
        PeopleFilter.OpenToWork -> "open_to_work"
        is PeopleFilter.Tag -> id.value
    }

private fun Member.toRow(
    mine: List<Topic>,
    labels: PeopleLabels,
): MemberRowModel =
    MemberRowModel(
        id = id,
        name = displayName,
        avatarUrl = avatarUrl,
        overline = memberOverline(tags, openToWork, sharedTopics(this, mine).size, labels),
        headline = headline,
    )

private fun Member.toSuggestion(
    mine: List<Topic>,
    labels: PeopleLabels,
    connected: Boolean,
    connecting: Boolean,
): SuggestionModel {
    val shared = sharedTopics(this, mine)
    return SuggestionModel(
        id = id,
        name = displayName,
        avatarUrl = avatarUrl,
        overline = cardOverline(tags),
        sharedTopicsLine = shared.takeIf { it.isNotEmpty() }?.let { sharedTopicsLine(it, labels) },
        connected = connected,
        connecting = connecting,
    )
}

/** The section for a read, collapsed. Null for a failure, which hides the card. */
private fun DomainResult<Network>.toSection(): NetworkSection =
    when (this) {
        is DomainResult.Failure -> {
            NetworkSection.Hidden
        }

        is DomainResult.Success -> {
            if (value.connectionCount == 0) {
                NetworkSection.NewMember
            } else {
                NetworkSection.Card(
                    connectionCount = value.connectionCount,
                    sharedTopicCount = value.sharedTopicCount,
                    avatars = value.members.take(MAX_AVATARS).map { it.member.avatarUrl },
                    map =
                        NetworkMapModel(
                            layout = layoutNetworkMap(value.members, value.links),
                            firstNames = value.members.associate { it.member.id to it.member.displayName.firstWord() },
                            avatarUrls = value.members.associate { it.member.id to it.member.avatarUrl },
                        ),
                    expanded = false,
                )
            }
        }
    }

private fun NetworkSection.withExpanded(expanded: Boolean): NetworkSection =
    if (this is NetworkSection.Card) {
        copy(expanded = expanded)
    } else {
        this
    }

private fun NetworkSection.withViewerAvatar(url: String?): NetworkSection =
    if (this is NetworkSection.Card) {
        copy(map = map.copy(viewerAvatarUrl = url))
    } else {
        this
    }

private fun String.firstWord(): String = trim().split(WHITESPACE).first()
