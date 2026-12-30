package ke.kotlinke.android254.feature.events.impl.list.viewmodel

import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.EventLocation
import ke.kotlinke.android254.core.domain.events.EventStatus
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.people.Chapter
import ke.kotlinke.android254.core.domain.ratings.models.RatingPromptDomain
import ke.kotlinke.android254.core.domain.rules.CheckInPhase
import ke.kotlinke.android254.core.domain.rules.checkInPhase
import ke.kotlinke.android254.core.domain.rules.hasEnded
import ke.kotlinke.android254.core.domain.time.toEatDate
import ke.kotlinke.android254.feature.events.impl.calendar.EventsCalendarMode
import ke.kotlinke.android254.feature.events.impl.calendar.EventsDaySummary
import ke.kotlinke.android254.feature.events.impl.calendar.EventsTimeFilter
import ke.kotlinke.android254.feature.events.impl.calendar.daySummaries
import ke.kotlinke.android254.feature.events.impl.calendar.filteredEvents
import ke.kotlinke.android254.feature.events.impl.calendar.nextEventDate
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlin.time.Instant

sealed interface DayLeadUp {
    data object Today : DayLeadUp

    data object Tomorrow : DayLeadUp

    data class InDays(
        val days: Int,
    ) : DayLeadUp

    data object NextUp : DayLeadUp
}

internal fun dayLeadUp(
    selected: LocalDate,
    today: LocalDate,
    isNextEventDate: Boolean,
): DayLeadUp? {
    val days = today.daysUntil(selected)
    return when {
        days < 0 -> null
        days == 0 -> DayLeadUp.Today
        days == 1 -> DayLeadUp.Tomorrow
        days <= 7 -> DayLeadUp.InDays(days)
        isNextEventDate -> DayLeadUp.NextUp
        else -> null
    }
}

enum class CompactEventBadge { Cancelled, Organising, Organised, Rsvpd, RsvpdPast }

internal fun compactEventBadge(
    event: Event,
    isOrganiser: Boolean,
    rsvped: Boolean,
    now: Instant,
): CompactEventBadge? {
    val ended = hasEnded(event, now)
    return when {
        event.status == EventStatus.Cancelled -> CompactEventBadge.Cancelled
        isOrganiser && ended -> CompactEventBadge.Organised
        isOrganiser -> CompactEventBadge.Organising
        !rsvped -> null
        ended -> CompactEventBadge.RsvpdPast
        else -> CompactEventBadge.Rsvpd
    }
}

enum class FeaturedDayEventKind { Meetup, Workshop }

data class FeaturedDayEvent(
    val eventId: EventId,
    val kind: FeaturedDayEventKind,
    val startsAt: Instant,
    val endsAt: Instant,
    val title: String,
    val venue: String?,
    val doorsOpenAt: Instant,
    val isOnline: Boolean,
    val going: Boolean,
    val organising: Boolean,
    val opensScanner: Boolean,
    val attendeeNames: List<String>,
    val extraAttendees: Int,
    val sessionCount: Int,
    val roleKnown: Boolean = true,
)

data class EventsUiState(
    val selectedDate: LocalDate,
    val calendarMode: EventsCalendarMode = EventsCalendarMode.Week,
    val timeFilter: EventsTimeFilter = EventsTimeFilter.Upcoming,
    val homeChapter: Chapter? = null,
    val homeChapterLoading: Boolean = true,
    val homeChapterError: Boolean = false,
    val windowEvents: List<Event> = emptyList(),
    val workshopEventIds: Set<EventId> = emptySet(),
    val rsvpedEventIds: Set<EventId> = emptySet(),
    val refreshing: Boolean = false,
    val refreshFailed: Boolean = false,
    val offline: Boolean = false,
    val dateChosen: Boolean = false,
    val now: Instant,
    val isOrganiser: Boolean = false,
    val roleKnown: Boolean = true,
    val ratePrompt: RatingPromptDomain? = null,
) {
    val daySummaries: Map<LocalDate, EventsDaySummary>
        get() = daySummaries(windowEvents, workshopEventIds, timeFilter, now)

    val selectedEvents: List<Event>
        get() = filteredEvents(windowEvents, selectedDate, timeFilter, now)

    val featuredEvent: FeaturedDayEvent?
        get() {
            if (selectedDate != now.toEatDate() || timeFilter != EventsTimeFilter.Upcoming) {
                return null
            }
            val event = selectedEvents.firstOrNull { it.status != EventStatus.Cancelled } ?: return null
            val location = event.location
            return FeaturedDayEvent(
                eventId = event.id,
                kind =
                    if (event.id in workshopEventIds) {
                        FeaturedDayEventKind.Workshop
                    } else {
                        FeaturedDayEventKind.Meetup
                    },
                startsAt = event.startsAt,
                endsAt = event.endsAt,
                title = event.title,
                venue = (location as? EventLocation.InPerson)?.venue?.name,
                doorsOpenAt = event.doorsOpenAt,
                isOnline = location is EventLocation.Online,
                going = roleKnown && !isOrganiser && event.id in rsvpedEventIds,
                organising = isOrganiser,
                opensScanner = isOrganiser && checkInPhase(event, now).let { it == CheckInPhase.BeforeDoors || it == CheckInPhase.Open },
                attendeeNames = event.attendees.items.map { it.displayName },
                extraAttendees = event.attendees.remaining,
                sessionCount = event.sessionCount,
                roleKnown = roleKnown,
            )
        }

    val nextEventDate: LocalDate?
        get() = nextEventDate(windowEvents, selectedDate, timeFilter, now)

    val dayLeadUp: DayLeadUp?
        get() {
            val today = now.toEatDate()
            val isNextEventDate = nextEventDate(windowEvents, today, timeFilter, now) == selectedDate
            return dayLeadUp(selectedDate, today, isNextEventDate)
        }

    val isLoading get() = homeChapterLoading || (windowEvents.isEmpty() && refreshing)
    val isStale get() = refreshFailed && windowEvents.isNotEmpty()
    val isError get() = homeChapterError || (refreshFailed && windowEvents.isEmpty())
    val isEmptyDay get() = !isLoading && !isError && selectedEvents.isEmpty()
}

sealed interface EventsEvent {
    data class SelectDate(
        val date: LocalDate,
    ) : EventsEvent

    data object Previous : EventsEvent

    data object Next : EventsEvent

    data class SetCalendarMode(
        val mode: EventsCalendarMode,
    ) : EventsEvent

    data class SetTimeFilter(
        val filter: EventsTimeFilter,
    ) : EventsEvent

    data class OpenEventClicked(
        val eventId: EventId,
    ) : EventsEvent

    data class ShowTicketClicked(
        val eventId: EventId,
    ) : EventsEvent

    data class OpenScannerClicked(
        val eventId: EventId,
    ) : EventsEvent

    data object RateClicked : EventsEvent

    data object Retry : EventsEvent

    data object Resumed : EventsEvent
}

sealed interface EventsEffect {
    data class OpenEvent(
        val eventId: EventId,
    ) : EventsEffect

    data class OpenCheckIn(
        val eventId: EventId,
    ) : EventsEffect

    data class OpenTicket(
        val eventId: EventId,
    ) : EventsEffect

    data class OpenRating(
        val eventId: EventId,
    ) : EventsEffect
}
