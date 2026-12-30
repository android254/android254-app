package ke.kotlinke.android254.feature.home.impl.home.viewmodel

import ke.kotlinke.android254.core.domain.attendance.RsvpStatus
import ke.kotlinke.android254.core.domain.attendance.Ticket
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.EventLocation
import ke.kotlinke.android254.core.domain.events.EventSponsor
import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.events.SessionFormat
import ke.kotlinke.android254.core.domain.events.SponsorRole
import ke.kotlinke.android254.core.domain.events.Venue
import ke.kotlinke.android254.core.domain.events.WifiInfo
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.rules.Phase
import ke.kotlinke.android254.core.domain.rules.checkInPhase
import ke.kotlinke.android254.core.domain.rules.isEventDay
import ke.kotlinke.android254.core.domain.rules.sessionPhase
import ke.kotlinke.android254.core.domain.time.Eat
import ke.kotlinke.android254.core.domain.time.toEatDate
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlin.time.Instant

internal fun toHomeEventDay(
    event: Event,
    rsvp: RsvpStatus?,
    ticket: Ticket?,
    sessions: List<Session>,
    now: Instant,
    isOrganiser: Boolean = false,
    checkedIn: Int? = null,
    countFailed: Boolean = false,
): HomeEventDay? {
    val location = event.location as? EventLocation.InPerson ?: return null
    if ((!isOrganiser && rsvp != RsvpStatus.Going) || !isEventDay(event, now)) {
        return null
    }
    return HomeEventDay(
        eventId = event.id.value,
        doorsOpenAt = event.doorsOpenAt,
        ticket = ticket?.takeUnless { isOverForHome(event, now) }?.toHomeTicket(),
        now = sessions.filter { sessionPhase(it, now) == Phase.Live }.minByOrNull { it.startsAt }?.toHomeAgendaItem(),
        next = sessions.filter { sessionPhase(it, now) == Phase.Upcoming }.minByOrNull { it.startsAt }?.toHomeAgendaItem(),
        venue = location.venue.toHomeVenue(),
        host = event.sponsors.firstOrNull { it.role == SponsorRole.Host }?.toHomeHost(),
        isOrganiser = isOrganiser,
        checkIn =
            checkInPhase(event, now)
                ?.takeIf { isOrganiser }
                ?.let { HomeCheckIn(it, checkedIn, event.attendees.totalCount, countFailed) },
        hall = ticket?.hall,
        floor = ticket?.floor,
        ended = isOverForHome(event, now),
    )
}

internal fun HomeUiState.eventAwaitingCheckIn(): EventId? =
    eventDay
        ?.takeIf { day -> !offline && day.ticket != null && day.ticket.checkedInAt == null }
        ?.let { EventId(it.eventId) }

internal fun isOverForHome(
    event: Event,
    now: Instant,
): Boolean = now >= event.endsAt

internal fun nextEventDayChange(
    event: Event,
    sessions: List<Session>,
    now: Instant,
): Instant? {
    val dayStart = event.startsAt.toEatDate().atStartOfDayIn(Eat)
    val dayAfterEnd =
        event.endsAt
            .toEatDate()
            .plus(1, DateTimeUnit.DAY)
            .atStartOfDayIn(Eat)
    val moments = listOf(dayStart, dayAfterEnd, event.doorsOpenAt, event.endsAt) + sessions.flatMap { listOf(it.startsAt, it.endsAt) }
    return moments.filter { it > now }.minOrNull()
}

private fun Ticket.toHomeTicket(): HomeTicket =
    HomeTicket(
        attendeeName = attendeeName,
        qrPayload = qrPayload,
        hall = hall,
        floor = floor,
        checkedInAt = checkedInAt,
    )

private fun Session.toHomeAgendaItem(): HomeAgendaItem =
    HomeAgendaItem(
        sessionId = id.value,
        title = title,
        startsAt = startsAt,
        endsAt = endsAt,
        speakerNames = speakers.map { it.name },
        opens = format != SessionFormat.Break,
    )

private fun Venue.toHomeVenue(): HomeVenue = HomeVenue(name = name, address = address, directions = directions, mapUrl = mapUrl, wifi = wifi?.toHomeWifi())

private fun WifiInfo.toHomeWifi(): HomeWifi = HomeWifi(network = network, password = password)

private fun EventSponsor.toHomeHost(): HomeHost = HomeHost(name = sponsor.name, description = sponsor.description, logoUrl = sponsor.logoUrl, websiteUrl = sponsor.websiteUrl)
