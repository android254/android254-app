package ke.kotlinke.android254.feature.home.impl.home.viewmodel

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.domain.attendance.RsvpStatus
import ke.kotlinke.android254.core.navigation.TopLevelDestination
import kotlin.time.Instant

data class HomeUiState(
    val loading: Boolean = true,
    val failed: Boolean = false,
    val chapterName: String? = null,
    val greeting: HomeGreeting = HomeGreeting(TimeOfDay.Morning, firstName = null),
    val nextMeetup: HomeMeetup? = null,
    val openingSession: HomeSession? = null,
    val openRoles: Int? = null,
    val callForSpeakersClosesAt: Instant? = null,
    val trendingTopics: List<HomeTopic> = emptyList(),
)

data class HomeGreeting(
    val timeOfDay: TimeOfDay,
    val firstName: String?,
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
}

sealed interface HomeEffect {
    data class Navigate(
        val key: NavKey,
    ) : HomeEffect

    data class OpenTab(
        val tab: TopLevelDestination,
    ) : HomeEffect
}
