package ke.kotlinke.android254.feature.home.impl.home.viewmodel

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.domain.attendance.RsvpStatus
import ke.kotlinke.android254.core.domain.events.models.EventUpdateDomain
import ke.kotlinke.android254.core.domain.ratings.models.RatingPromptDomain
import ke.kotlinke.android254.core.navigation.TopLevelDestination
import kotlin.time.Instant

data class HomeUiState(
    val loading: Boolean = true,
    val failed: Boolean = false,
    val unreachable: Boolean = false,
    val chapterName: String? = null,
    val greeting: HomeGreeting = HomeGreeting(TimeOfDay.Morning, firstName = null),
    val nextMeetup: HomeMeetup? = null,
    val openingSession: HomeSession? = null,
    val openRoles: Int? = null,
    val trendingTopics: List<HomeTopic> = emptyList(),
    val chapterSheet: HomeChapterSheet? = null,
    val eventDay: HomeEventDay? = null,
    val offline: Boolean = false,
    val isOrganiser: Boolean = false,
    val roleKnown: Boolean = true,
    val ratePrompt: RatingPromptDomain? = null,
    val updates: List<EventUpdateDomain> = emptyList(),
)

data class HomeChapterSheet(
    val homeChapters: List<HomeChapterOption>,
    val followChapters: List<HomeFollowOption>,
    val single: Boolean,
)

data class HomeChapterOption(
    val id: String,
    val name: String,
    val memberCount: Int,
    val nextMeetupAt: Instant?,
    val selected: Boolean,
)

data class HomeFollowOption(
    val id: String,
    val name: String,
    val memberCount: Int,
    val following: Boolean,
)

enum class HomeMessage { ChaptersFailed, WifiCopied, WifiCopyFailed }

data class HomeGreeting(
    val timeOfDay: TimeOfDay,
    val firstName: String?,
    val newMember: Boolean = false,
)

enum class TimeOfDay { Morning, Afternoon, Evening }

data class HomeMeetup(
    val eventId: String,
    val title: String,
    val startsAt: Instant,
    val venueName: String?,
    val attendeeNames: List<String>,
    val extraAttendees: Int,
    val sessionCount: Int,
    val rsvp: RsvpStatus,
)

data class HomeSession(
    val eventId: String,
    val title: String,
    val startsAt: Instant,
    val endsAt: Instant,
    val speakerName: String?,
    val speakerHeadline: String?,
)

data class HomeTopic(
    val name: String,
    val count: Int,
)

sealed interface HomeEvent {
    data object MeetupClicked : HomeEvent

    data object AllEventsClicked : HomeEvent

    data object JobsClicked : HomeEvent

    data object PeopleClicked : HomeEvent

    data object QuickConnectClicked : HomeEvent

    data object SubmitTalkClicked : HomeEvent

    data object RetryClicked : HomeEvent

    data object ChapterSwitcherClicked : HomeEvent

    data object ChapterSheetDismissed : HomeEvent

    data class HomeChapterPicked(
        val chapterId: String,
    ) : HomeEvent

    data class FollowToggled(
        val chapterId: String,
    ) : HomeEvent

    data object StartChapterClicked : HomeEvent

    data object TicketClicked : HomeEvent

    data object OpenScannerClicked : HomeEvent

    data object AgendaSeeAllClicked : HomeEvent

    data class AgendaItemClicked(
        val sessionId: String,
    ) : HomeEvent

    data object DirectionsClicked : HomeEvent

    data object HostClicked : HomeEvent

    data object WifiCopyClicked : HomeEvent

    data object RateClicked : HomeEvent

    data object Resumed : HomeEvent

    data object Paused : HomeEvent
}

sealed interface HomeEffect {
    data class Navigate(
        val key: NavKey,
    ) : HomeEffect

    data class OpenTab(
        val tab: TopLevelDestination,
    ) : HomeEffect

    data class OpenUrl(
        val url: String,
    ) : HomeEffect

    data class ShowToast(
        val message: HomeMessage,
    ) : HomeEffect
}
