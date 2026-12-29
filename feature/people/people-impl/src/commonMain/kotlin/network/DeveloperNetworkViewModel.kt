package ke.kotlinke.android254.feature.people.impl.network

import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.filter
import androidx.paging.map
import ke.kotlinke.android254.core.domain.analytics.Analytics
import ke.kotlinke.android254.core.domain.auth.AuthRepository
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.community.ConnectionState
import ke.kotlinke.android254.core.domain.community.Network
import ke.kotlinke.android254.core.domain.connectionrequests.ConnectionRequestRepository
import ke.kotlinke.android254.core.domain.connectionrequests.models.ConnectionRequestsDomain
import ke.kotlinke.android254.core.domain.connectivity.ConnectivityMonitor
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.domain.people.sharedTopics
import ke.kotlinke.android254.core.domain.repository.ConnectionRepository
import ke.kotlinke.android254.core.domain.repository.MemberRepository
import ke.kotlinke.android254.core.domain.repository.TopicRepository
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.result.onFailure
import ke.kotlinke.android254.core.domain.result.onSuccess
import ke.kotlinke.android254.core.domain.safety.BlockRepository
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import ke.kotlinke.android254.feature.people.impl.PeopleLabels
import ke.kotlinke.android254.feature.people.impl.cardOverline
import ke.kotlinke.android254.feature.people.impl.memberOverline
import ke.kotlinke.android254.feature.people.impl.profile.ConnectSheetModel
import ke.kotlinke.android254.feature.people.impl.sharedTopicsLine
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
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
 * @param connections reads the network.
 * @param connectionRequests lists the requests the viewer received and sends requests from the suggestion cards.
 * @param blocks tells who the viewer blocked, so they leave the lists.
 * @param topics reads the viewer's topics.
 * @param auth tells whether the viewer is a guest.
 * @param analytics records filter choices and connects.
 * @param connectivity tells whether the device is offline.
 */
@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class DeveloperNetworkViewModel(
    private val memberRepository: MemberRepository,
    private val connections: ConnectionRepository,
    private val connectionRequests: ConnectionRequestRepository,
    private val blocks: BlockRepository,
    private val topics: TopicRepository,
    private val auth: AuthRepository,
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
    private val requestedHere = MutableStateFlow<List<Member>>(emptyList())
    private val sheet = MutableStateFlow<ConnectSheetModel?>(null)
    private val sheetMemberId = MutableStateFlow<MemberId?>(null)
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
            .combine(blocks.knownBlockedIds) { page, blocked -> page.filter { it.id !in blocked } }
            // Cached again after the filter, or the list is empty for a frame on return and loses its scroll position.
            .cachedIn(viewModelScope)

    init {
        viewModelScope.launch {
            blocks.knownBlockedIds.drop(1).collect { retries.update { it + 1 } }
        }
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
            auth.auth.collect { auth -> setState { copy(guest = auth !is AuthDomain.SignedIn) } }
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
            retries
                .flatMapLatest { connectionRequests.observeRequests() }
                .collect { result -> setState { copy(requestsBanner = result.toBanner()) } }
        }
        viewModelScope.launch {
            combine(
                suggested,
                requestedHere,
                topics.observeMyTopics(),
                labels.filterNotNull(),
                blocks.knownBlockedIds,
            ) { raw, requested, mine, labels, blocked ->
                val ordered = raw.filterNot { it.id in blocked }.toMutableList()
                requested.filterNot { it.id in blocked }.filter { member -> raw.none { it.id == member.id } }.forEach { member ->
                    ordered.add(shownOrder.indexOf(member.id).coerceIn(0, ordered.size), member)
                }
                shownOrder = ordered.map { it.id }
                val requestedIds = requested.mapTo(HashSet()) { it.id }
                ordered.map { it.toSuggestion(mine, labels, it.id in requestedIds) }
            }.collect { cards -> setState { copy(suggestions = cards) } }
        }
        viewModelScope.launch {
            combine(sheet, sheetMemberId, state.map { it.suggestions }.distinctUntilChanged()) { sheet, memberId, cards ->
                sheet?.let { memberId?.let { id -> cards.firstOrNull { it.id == id } } }
            }.collect { target -> setState { copy(connectTarget = target) } }
        }
        viewModelScope.launch {
            sheet.collect { sheet -> setState { copy(connectSheet = sheet) } }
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
                openConnectSheet(event.memberId)
            }

            is DeveloperNetworkEvent.NoteChanged -> {
                sheet.update { it?.copy(note = event.note, failed = false) }
            }

            DeveloperNetworkEvent.SendRequest -> {
                sendRequest()
            }

            DeveloperNetworkEvent.CancelSheet -> {
                sheet.value = null
                sheetMemberId.value = null
            }

            DeveloperNetworkEvent.RequestsBannerTapped -> {
                sendEffect(DeveloperNetworkEffect.OpenConnectionRequests)
            }

            DeveloperNetworkEvent.QuickConnectTapped -> {
                openQuickConnect()
            }

            DeveloperNetworkEvent.SeeAllConnections -> {
                sendEffect(DeveloperNetworkEffect.OpenConnections)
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

    private fun openConnectSheet(memberId: MemberId) {
        if (requestedHere.value.any { it.id == memberId }) {
            return
        }
        viewModelScope.launch {
            if (auth.auth.first() !is AuthDomain.SignedIn) {
                sendEffect(DeveloperNetworkEffect.SignInToConnect)
            } else {
                sheetMemberId.value = memberId
                sheet.value = ConnectSheetModel(note = "", sending = false, failed = false)
            }
        }
    }

    private fun openQuickConnect() {
        viewModelScope.launch {
            if (auth.auth.first() !is AuthDomain.SignedIn) {
                sendEffect(DeveloperNetworkEffect.SignInToConnect)
            } else {
                sendEffect(DeveloperNetworkEffect.OpenQuickConnect)
            }
        }
    }

    private fun sendRequest() {
        val current = sheet.value ?: return
        val memberId = sheetMemberId.value ?: return
        val targetName =
            suggested.value
                .firstOrNull { it.id == memberId }
                ?.displayName
                .orEmpty()
        if (current.sending) {
            return
        }
        viewModelScope.launch {
            sheet.value = current.copy(sending = true, failed = false)
            connectionRequests
                .send(memberId, current.note.trim().ifBlank { null })
                .onSuccess { state ->
                    suggested.value.firstOrNull { it.id == memberId }?.let { member -> requestedHere.update { it + member } }
                    sheet.value = null
                    sheetMemberId.value = null
                    analytics.track(EVENT_REQUEST_SENT, mapOf("member_id" to memberId.value, "source" to SOURCE_SUGGESTION))
                    val firstName = targetName.firstWord()
                    sendEffect(
                        if (state is ConnectionState.Connected) {
                            DeveloperNetworkEffect.NowConnected(firstName)
                        } else {
                            DeveloperNetworkEffect.RequestSent(firstName)
                        },
                    )
                }.onFailure {
                    sheet.value = current.copy(sending = false, failed = true)
                }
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
        const val EVENT_REQUEST_SENT = "connection_request_sent"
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
    requested: Boolean,
): SuggestionModel {
    val shared = sharedTopics(this, mine)
    return SuggestionModel(
        id = id,
        name = displayName,
        avatarUrl = avatarUrl,
        overline = cardOverline(tags),
        sharedTopicsLine = shared.takeIf { it.isNotEmpty() }?.let { sharedTopicsLine(it, labels) },
        requested = requested,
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

private fun DomainResult<ConnectionRequestsDomain>.toBanner(): RequestsBannerModel? {
    val received = (this as? DomainResult.Success)?.value?.received.orEmpty()
    val first = received.firstOrNull() ?: return null
    return RequestsBannerModel(
        count = received.size,
        firstName = first.member.displayName.firstWord(),
        avatarUrl = first.member.avatarUrl,
    )
}
