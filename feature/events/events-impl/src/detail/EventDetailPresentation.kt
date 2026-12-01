package ke.kotlinke.android254.feature.events.impl.detail

import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.EventLocation
import ke.kotlinke.android254.core.domain.events.EventSponsor
import ke.kotlinke.android254.core.domain.events.Speaker
import ke.kotlinke.android254.core.domain.events.SponsorRole
import ke.kotlinke.android254.core.domain.events.Venue
import ke.kotlinke.android254.core.domain.time.toEatDateTime
import kotlinx.datetime.Month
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

internal fun inPersonVenue(location: EventLocation): EventDetailVenue? =
    when (location) {
        is EventLocation.InPerson -> location.venue.toDetailVenue()
        is EventLocation.Online -> null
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
    val startHour =
        (start.hour % 12).let {
            if (it == 0) {
                12
            } else {
                it
            }
        }
    val endHour =
        (end.hour % 12).let {
            if (it == 0) {
                12
            } else {
                it
            }
        }
    val startPeriod =
        if (start.hour < 12) {
            "AM"
        } else {
            "PM"
        }
    val endPeriod =
        if (end.hour < 12) {
            "AM"
        } else {
            "PM"
        }
    val sameDate = start.date == end.date
    val endDate =
        if (sameDate) {
            ""
        } else {
            "${weekday(end.date.dayOfWeek.isoDayNumber)}, ${end.date.day} ${month(end.date.month)} ${end.date.year} · "
        }
    return EatDateTime(
        date = "${weekday(start.date.dayOfWeek.isoDayNumber)}, ${start.date.day} ${month(start.date.month)} ${start.date.year}",
        time = "$endDate$startHour:${start.minute.toString().padStart(2, '0')} $startPeriod – $endHour:${end.minute.toString().padStart(2, '0')} $endPeriod EAT",
    )
}

internal fun formatEatTime(instant: Instant): String {
    val value = instant.toEatDateTime()
    val hour =
        (value.hour % 12).let {
            if (it == 0) {
                12
            } else {
                it
            }
        }
    val period =
        if (value.hour < 12) {
            "AM"
        } else {
            "PM"
        }
    return "$hour:${value.minute.toString().padStart(2, '0')} $period"
}

private fun weekday(day: Int): String = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").getOrElse(day - 1) { "" }

private fun month(month: Month): String = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec").getOrElse(month.ordinal) { "" }
