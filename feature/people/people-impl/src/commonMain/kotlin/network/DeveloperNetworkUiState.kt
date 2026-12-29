package ke.kotlinke.android254.feature.people.impl.network

import androidx.paging.LoadState
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.TagId
import ke.kotlinke.android254.core.domain.result.isNetworkFailure
import ke.kotlinke.android254.feature.people.impl.PeopleLabels
import ke.kotlinke.android254.feature.people.impl.profile.ConnectSheetModel

/** What the directory is narrowed to. The chip row shows [chips], one chip each. */
sealed interface PeopleFilter {
    /** Every member. */
    data object Everyone : PeopleFilter

    /** Members who are open to work. */
    data object OpenToWork : PeopleFilter

    /** Members who carry the tag [id]. The chip's text comes from the screen's strings. */
    data class Tag(
        val id: TagId,
    ) : PeopleFilter

    companion object {
        /** The chips in the order the screen shows them. Another tag's chip is one more entry here. */
        val chips: List<PeopleFilter> =
            listOf(
                Everyone,
                Tag(TagId("mentor")),
                Tag(TagId("speaker")),
                OpenToWork,
            )
    }
}

/** The map as the screen draws it: the node layout, with each connection's first name and avatar, and the viewer's own avatar for the centre. */
data class NetworkMapModel(
    val layout: NetworkMapLayout,
    val firstNames: Map<MemberId, String>,
    val avatarUrls: Map<MemberId, String?>,
    val viewerAvatarUrl: String? = null,
)

/** The "Your network" slot above the lists. */
sealed interface NetworkSection {
    /** Nothing shows: the viewer is a guest or the network couldn't be read. */
    data object Hidden : NetworkSection

    /** The network is loading. */
    data object Loading : NetworkSection

    /** The viewer has no connections yet. */
    data object NewMember : NetworkSection

    /**
     * The card.
     *
     * @property avatars the first six connections' avatars.
     * @property map the map shown when [expanded].
     */
    data class Card(
        val connectionCount: Int,
        val sharedTopicCount: Int,
        val avatars: List<String?>,
        val map: NetworkMapModel,
        val expanded: Boolean,
    ) : NetworkSection
}

/** A card in "People you should meet". */
data class SuggestionModel(
    val id: MemberId,
    val name: String,
    val avatarUrl: String?,
    val overline: String?,
    val sharedTopicsLine: String?,
    val requested: Boolean,
)

data class RequestsBannerModel(
    val count: Int,
    val firstName: String,
    val avatarUrl: String?,
)

/** A row in the members list. */
data class MemberRowModel(
    val id: MemberId,
    val name: String,
    val avatarUrl: String?,
    val overline: String?,
    val headline: String?,
)

/**
 * What the Developer network shows besides the member list, which is the ViewModel's `members` flow.
 *
 * @property query the text in the search field.
 * @property filter the selected chip.
 * @property network the "Your network" slot.
 * @property suggestions the "People you should meet" cards. Empty hides the section.
 * @property offline whether the device is offline.
 * @property guest whether the viewer has no account.
 * @property selectedMemberId the member whose profile is open, for the selected row style.
 */
data class DeveloperNetworkUiState(
    val query: String = "",
    val filter: PeopleFilter = PeopleFilter.Everyone,
    val network: NetworkSection = NetworkSection.Loading,
    val suggestions: List<SuggestionModel> = emptyList(),
    val offline: Boolean = false,
    val guest: Boolean = false,
    val selectedMemberId: String? = null,
    val requestsBanner: RequestsBannerModel? = null,
    val connectSheet: ConnectSheetModel? = null,
    val connectTarget: SuggestionModel? = null,
) {
    /** The network card and the suggestions show only with an empty query and Everyone. */
    val showDefaultSections: Boolean = query.isBlank() && filter == PeopleFilter.Everyone

    /** The viewer has no connections yet. */
    val isNewMember: Boolean = network == NetworkSection.NewMember
}

/** What the screen sends in. */
sealed interface DeveloperNetworkEvent {
    /** The search text changed. Results follow after a short pause in typing. */
    data class QueryChanged(
        val query: String,
    ) : DeveloperNetworkEvent

    data class FilterSelected(
        val filter: PeopleFilter,
    ) : DeveloperNetworkEvent

    /** Resets the query and the filter to Everyone. */
    data object ClearSearch : DeveloperNetworkEvent

    data object ToggleMap : DeveloperNetworkEvent

    data class Connect(
        val memberId: MemberId,
    ) : DeveloperNetworkEvent

    data class NoteChanged(
        val note: String,
    ) : DeveloperNetworkEvent

    data object SendRequest : DeveloperNetworkEvent

    data object CancelSheet : DeveloperNetworkEvent

    data object RequestsBannerTapped : DeveloperNetworkEvent

    data object SeeAllConnections : DeveloperNetworkEvent

    data class OpenMember(
        val memberId: MemberId,
    ) : DeveloperNetworkEvent

    data object Retry : DeveloperNetworkEvent

    /** The Route's resolved strings. The lists stay empty until they arrive. */
    data class LabelsResolved(
        val labels: PeopleLabels,
    ) : DeveloperNetworkEvent
}

/** What the Route does once. */
sealed interface DeveloperNetworkEffect {
    /** Open the profile of [memberId]. */
    data class NavigateToMember(
        val memberId: MemberId,
    ) : DeveloperNetworkEffect

    /** Toast: Sign in to connect. */
    data object SignInToConnect : DeveloperNetworkEffect

    data object OpenConnectionRequests : DeveloperNetworkEffect

    data object OpenConnections : DeveloperNetworkEffect

    data class RequestSent(
        val firstName: String,
    ) : DeveloperNetworkEffect

    data class NowConnected(
        val firstName: String,
    ) : DeveloperNetworkEffect
}

/** What takes the member list's place. */
sealed interface NetworkMessage {
    data object Loading : NetworkMessage

    /** Nothing matches the typed [query]. */
    data class NoResults(
        val query: String,
    ) : NetworkMessage

    /** Nothing matches the selected chip. */
    data object NoResultsForFilter : NetworkMessage

    data class Error(
        val unreachable: Boolean,
    ) : NetworkMessage

    data object Offline : NetworkMessage

    data object Guest : NetworkMessage
}

/**
 * The message that replaces the list, or null while the list has members.
 *
 * @param refresh the load state of the list's first page.
 * @param itemCount how many members the list holds. Any member means the list shows.
 * @param query the search text.
 * @param filter the selected chip.
 * @param offline whether the device is offline.
 * @param guest whether the viewer has no account.
 */
fun networkMessage(
    refresh: LoadState,
    itemCount: Int,
    query: String,
    filter: PeopleFilter,
    offline: Boolean,
    guest: Boolean,
): NetworkMessage? {
    if (itemCount > 0) {
        return null
    }
    return when (refresh) {
        is LoadState.Loading -> {
            NetworkMessage.Loading
        }

        is LoadState.Error -> {
            when {
                guest -> NetworkMessage.Guest
                offline -> NetworkMessage.Offline
                else -> NetworkMessage.Error(unreachable = refresh.error.isNetworkFailure())
            }
        }

        is LoadState.NotLoading -> {
            val typed = query.trim()
            when {
                typed.isNotEmpty() -> NetworkMessage.NoResults(typed)
                filter != PeopleFilter.Everyone -> NetworkMessage.NoResultsForFilter
                else -> null
            }
        }
    }
}
