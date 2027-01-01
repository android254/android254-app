package ke.kotlinke.android254.feature.events.impl.detail

import ke.kotlinke.android254.core.domain.attendance.RsvpStatus
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.EventLocation
import ke.kotlinke.android254.core.domain.events.EventSponsor
import ke.kotlinke.android254.core.domain.events.EventStatus
import ke.kotlinke.android254.core.domain.events.Speaker
import ke.kotlinke.android254.core.domain.events.SponsorRole
import ke.kotlinke.android254.core.domain.events.Venue
import ke.kotlinke.android254.core.domain.rules.CheckInPhase
import ke.kotlinke.android254.core.domain.rules.SeatStatus
import ke.kotlinke.android254.core.domain.time.formatEatClockTime
import ke.kotlinke.android254.core.domain.time.toEatDateTime
import ke.kotlinke.android254.core.ui.components.OrganiserCheckInCardState
import ke.kotlinke.android254.core.ui.components.StatTileTone
import ke.kotlinke.android254.feature.events.impl.detail.viewmodel.EventCheckIn
import ke.kotlinke.android254.feature.events.impl.detail.viewmodel.EventDetailUiState
import ke.kotlinke.android254.feature.events.impl.month
import ke.kotlinke.android254.feature.events.impl.weekday
import kotlinx.datetime.isoDayNumber
import kotlin.time.Instant

internal data class EventDetailStats(
    val capacity: Int?,
    val going: String,
    val seatsLeft: String,
    val sessions: String,
)

internal data class EventDetailVenue(
    val name: String,
    val address: String,
    val directions: String?,
    val wifiNetwork: String?,
    val wifiPassword: String?,
    val mapUrl: String?,
)

internal fun eventStats(event: Event): EventDetailStats =
    EventDetailStats(
        capacity = event.capacity,
        going = event.attendees.totalCount.toString(),
        seatsLeft = event.capacity?.let { (it - event.attendees.totalCount).coerceAtLeast(0).toString() } ?: "—",
        sessions = event.sessionCount.toString(),
    )

internal enum class EventDetailBadge { Cancelled, Organised, Attended, WasWaitlisted, Ended, Organising, Going, Waitlisted, Full, FewSeats, Open }

internal fun eventBadge(
    status: EventStatus,
    rsvp: RsvpStatus,
    seats: SeatStatus,
    isOrganiser: Boolean = false,
    hasEnded: Boolean = false,
): EventDetailBadge =
    when {
        status == EventStatus.Cancelled -> EventDetailBadge.Cancelled
        hasEnded && isOrganiser -> EventDetailBadge.Organised
        hasEnded && rsvp is RsvpStatus.Going -> EventDetailBadge.Attended
        hasEnded && rsvp is RsvpStatus.Waitlisted -> EventDetailBadge.WasWaitlisted
        hasEnded -> EventDetailBadge.Ended
        isOrganiser -> EventDetailBadge.Organising
        rsvp is RsvpStatus.Going -> EventDetailBadge.Going
        rsvp is RsvpStatus.Waitlisted -> EventDetailBadge.Waitlisted
        seats is SeatStatus.Full -> EventDetailBadge.Full
        seats is SeatStatus.FewLeft -> EventDetailBadge.FewSeats
        else -> EventDetailBadge.Open
    }

internal fun seatsLeftTone(seats: SeatStatus): StatTileTone =
    when (seats) {
        is SeatStatus.FewLeft -> StatTileTone.Warning
        is SeatStatus.Full -> StatTileTone.Error
        is SeatStatus.Available, is SeatStatus.Unlimited -> StatTileTone.Neutral
    }

internal fun inPersonVenue(location: EventLocation): EventDetailVenue? =
    when (location) {
        is EventLocation.InPerson -> location.venue.toDetailVenue()
        is EventLocation.Online -> null
    }

internal enum class OnlineHint { RsvpFirst, LinkMissing }

internal fun onlineHint(state: EventDetailUiState.Content): OnlineHint? =
    when {
        !state.isOnline || !state.roleKnown || state.hasEnded || state.event.status == EventStatus.Cancelled -> null
        state.isOrganiser || state.rsvp == RsvpStatus.Going -> OnlineHint.LinkMissing.takeIf { state.joinUrl == null }
        state.rsvp is RsvpStatus.Waitlisted -> null
        else -> OnlineHint.RsvpFirst
    }

private fun Venue.toDetailVenue() =
    EventDetailVenue(
        name = name,
        address = address,
        directions = directions?.takeIf(String::isNotBlank),
        wifiNetwork = wifi?.network?.takeIf(String::isNotBlank),
        wifiPassword = wifi?.password?.takeIf(String::isNotBlank),
        mapUrl = mapUrl?.takeIf(String::isNotBlank),
    )

internal data class SponsorAttribution(
    val role: SponsorRole,
    val name: String,
    val logoUrl: String,
)

internal fun sponsorAttributions(sponsors: List<EventSponsor>): List<SponsorAttribution> =
    sponsors.map { entry ->
        SponsorAttribution(entry.role, entry.sponsor.name, entry.sponsor.logoUrl)
    }

internal fun speakerSubtitle(speaker: Speaker): String? =
    listOfNotNull(speaker.headline, speaker.company)
        .filter(String::isNotBlank)
        .takeIf { it.isNotEmpty() }
        ?.joinToString(", ")

internal fun sponsorFallbackLabel(
    name: String,
    logoUrl: String?,
    logoUnavailable: Boolean,
): String? = name.takeIf { it.isNotBlank() && (logoUnavailable || logoUrl.isNullOrBlank()) }

internal data class EatDateTime(
    val date: String,
    val time: String,
)

internal fun formatEatDateTime(
    startsAt: Instant,
    endsAt: Instant,
): EatDateTime {
    val start = startsAt.toEatDateTime()
    val end = endsAt.toEatDateTime()
    val sameDate = start.date == end.date
    val endDate =
        if (sameDate) {
            ""
        } else {
            "${weekday(end.date.dayOfWeek.isoDayNumber)}, ${end.date.day} ${month(end.date.month)} ${end.date.year} · "
        }
    return EatDateTime(
        date = "${weekday(start.date.dayOfWeek.isoDayNumber)}, ${start.date.day} ${month(start.date.month)} ${start.date.year}",
        time = "$endDate${startsAt.formatEatClockTime()} – ${endsAt.formatEatClockTime()} EAT",
    )
}

internal fun eventShareText(event: Event): String =
    listOfNotNull(
        event.title,
        "${formatEatDateTime(event.startsAt, event.endsAt).date}, ${event.startsAt.formatEatClockTime()} EAT",
        inPersonVenue(event.location)?.name?.takeIf(String::isNotBlank),
        "Android254",
    ).joinToString(" · ")

internal fun checkInCardState(
    checkIn: EventCheckIn?,
    event: Event,
): OrganiserCheckInCardState? {
    val total = event.attendees.totalCount
    return when (checkIn?.phase) {
        null -> null
        CheckInPhase.BeforeDoors -> OrganiserCheckInCardState.BeforeDoors(event.doorsOpenAt.formatEatClockTime(), total)
        CheckInPhase.Open -> OrganiserCheckInCardState.Open(checkIn.checkedIn, total, checkIn.countFailed)
        CheckInPhase.Closed -> OrganiserCheckInCardState.Closed(checkIn.checkedIn, total, checkIn.countFailed)
    }
}
