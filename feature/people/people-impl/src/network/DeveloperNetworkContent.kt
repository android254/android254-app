package ke.kotlinke.android254.feature.people.impl.network

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.ui.components.SearchField
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import kotlinx.coroutines.flow.flowOf
import org.jetbrains.compose.resources.stringResource

/**
 * The Developer network body: the search field and chips, then either a message (loading, no results, error, offline,
 * guest) or the network slot, People you should meet and the member list. It's one list with no scaffold, because it
 * sits in the Community scaffold.
 *
 * @param state the screen state.
 * @param members the member list.
 * @param message what replaces the lists, or null when they show.
 * @param onEvent receives what the viewer does.
 */
@Composable
internal fun DeveloperNetworkContent(
    state: DeveloperNetworkUiState,
    members: LazyPagingItems<MemberRowModel>,
    message: NetworkMessage?,
    onEvent: (DeveloperNetworkEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = spacing.space16),
        verticalArrangement = Arrangement.spacedBy(spacing.stackGap),
    ) {
        item(key = "search") {
            SearchField(
                query = state.query,
                onQueryChange = { onEvent(DeveloperNetworkEvent.QueryChanged(it)) },
                placeholder = stringResource(Android254Strings.PeopleSearchPlaceholder),
                modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.screenMargin),
            )
        }
        item(key = "chips") {
            PeopleFilterRow(selected = state.filter, onSelect = { onEvent(DeveloperNetworkEvent.FilterSelected(it)) })
        }
        if (message != null) {
            networkMessageItems(
                message = message,
                onClear = { onEvent(DeveloperNetworkEvent.ClearSearch) },
                onRetry = { onEvent(DeveloperNetworkEvent.Retry) },
            )
        } else {
            if (state.showDefaultSections && state.network != NetworkSection.Hidden) {
                item(key = "network") {
                    val network = state.network
                    val cardModifier = Modifier.padding(horizontal = spacing.screenMargin)
                    when (network) {
                        is NetworkSection.Card -> {
                            NetworkCard(
                                connectionCount = network.connectionCount,
                                sharedTopicCount = network.sharedTopicCount,
                                avatars = network.avatars,
                                map = network.map,
                                expanded = network.expanded,
                                onToggle = { onEvent(DeveloperNetworkEvent.ToggleMap) },
                                modifier = cardModifier,
                            )
                        }

                        NetworkSection.NewMember -> {
                            NetworkNewMemberNote(cardModifier)
                        }

                        else -> {}
                    }
                }
            }
            if (state.showDefaultSections) {
                suggestionItems(
                    suggestions = state.suggestions,
                    newMember = state.isNewMember,
                    onConnect = { onEvent(DeveloperNetworkEvent.Connect(it.id)) },
                )
            }
            item(key = "members-header") { MembersHeader() }
            items(count = members.itemCount, key = members.itemKey { it.id.value }) { index ->
                val member = members[index]
                if (member != null) {
                    MemberRow(
                        member = member,
                        selected = member.id.value == state.selectedMemberId,
                        onOpen = { onEvent(DeveloperNetworkEvent.OpenMember(member.id)) },
                    )
                }
            }
            appendFooterItem(members.loadState.append, onRetry = { members.retry() })
        }
    }
}

private data class DeveloperNetworkSample(
    val state: DeveloperNetworkUiState,
    val members: List<MemberRowModel>,
    val message: NetworkMessage?,
)

private fun member(
    id: String,
    name: String,
    overline: String?,
    headline: String,
) = MemberRowModel(MemberId(id), name, null, overline, headline)

private fun suggestion(
    id: String,
    name: String,
    overline: String,
    shared: String,
    connected: Boolean = false,
) = SuggestionModel(MemberId(id), name, null, overline, shared, connected, false)

private val previewMembers =
    listOf(
        member("amani", "Amani Kimani", "GDE · MENTOR · 6 SHARED", "Staff mobile engineer, M-KOPA"),
        member("wanjiku", "Wanjiku Njeri", "KMP SPECIALIST · 4 SHARED", "Senior engineer, Safaricom"),
        member("faith", "Faith Jepchirchir", "SPEAKER · MENTOR · 4 SHARED", "KMP lead, Kasha Health"),
        member("brian", "Brian Kiptoo", "OPEN TO WORK · SPEAKER · 3 SHARED", "Android lead, Twiga Tech"),
    )

private val previewSuggestions =
    listOf(
        suggestion("achieng", "Achieng Odhiambo", "MENTOR", "4 shared topics · Compose, KMP"),
        suggestion("kevin", "Kevin Mutua", "SPEAKER", "3 shared topics · KMP, Ktor"),
        suggestion("mercy", "Mercy Chelangat", "WRITER", "2 shared topics · Compose, Ktor", connected = true),
    )

private val defaultState = DeveloperNetworkUiState(network = NetworkSection.Hidden, suggestions = previewSuggestions)

private fun previewCard(expanded: Boolean) =
    NetworkSection.Card(
        connectionCount = 6,
        sharedTopicCount = 18,
        avatars = List(6) { null },
        map = previewMap(6, listOf(0 to 5, 2 to 5)),
        expanded = expanded,
    )

private class DeveloperNetworkPreviewProvider : PreviewParameterProvider<DeveloperNetworkSample> {
    override val values =
        sequenceOf(
            DeveloperNetworkSample(defaultState.copy(network = previewCard(expanded = false)), previewMembers, null),
            DeveloperNetworkSample(defaultState.copy(network = previewCard(expanded = true)), previewMembers, null),
            DeveloperNetworkSample(defaultState, previewMembers, null),
            DeveloperNetworkSample(defaultState.copy(network = NetworkSection.NewMember), previewMembers, null),
            DeveloperNetworkSample(defaultState.copy(selectedMemberId = "amani"), previewMembers, null),
            DeveloperNetworkSample(DeveloperNetworkUiState(), emptyList(), NetworkMessage.Loading),
            DeveloperNetworkSample(
                DeveloperNetworkUiState(query = "Flutter"),
                emptyList(),
                NetworkMessage.NoResults("Flutter"),
            ),
            DeveloperNetworkSample(
                DeveloperNetworkUiState(filter = PeopleFilter.OpenToWork),
                emptyList(),
                NetworkMessage.NoResultsForFilter,
            ),
            DeveloperNetworkSample(DeveloperNetworkUiState(), emptyList(), NetworkMessage.Error),
            DeveloperNetworkSample(DeveloperNetworkUiState(offline = true), emptyList(), NetworkMessage.Offline),
            DeveloperNetworkSample(DeveloperNetworkUiState(guest = true), emptyList(), NetworkMessage.Guest),
        )
}

@Android254ScreenPreviews
@Composable
private fun DeveloperNetworkContentPreview(
    @PreviewParameter(DeveloperNetworkPreviewProvider::class) sample: DeveloperNetworkSample,
) {
    ScreenPreviewWrapper {
        DeveloperNetworkContent(
            state = sample.state,
            members = flowOf(PagingData.from(sample.members)).collectAsLazyPagingItems(),
            message = sample.message,
            onEvent = {},
        )
    }
}
