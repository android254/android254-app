package ke.kotlinke.android254.feature.home.impl.home.viewmodel

import ke.kotlinke.android254.core.domain.rules.CheckInPhase
import kotlin.time.Instant

data class HomeEventDay(
    val eventId: String,
    val doorsOpenAt: Instant,
    val ticket: HomeTicket?,
    val now: HomeAgendaItem?,
    val next: HomeAgendaItem?,
    val venue: HomeVenue,
    val host: HomeHost?,
    val isOrganiser: Boolean = false,
    val checkIn: HomeCheckIn? = null,
    val hall: String? = ticket?.hall,
    val floor: String? = ticket?.floor,
    val ended: Boolean = false,
)

data class HomeCheckIn(
    val phase: CheckInPhase,
    val checkedIn: Int?,
    val expected: Int,
    val countFailed: Boolean = false,
)

data class HomeTicket(
    val attendeeName: String,
    val qrPayload: String,
    val hall: String?,
    val floor: String?,
    val checkedInAt: Instant? = null,
)

data class HomeAgendaItem(
    val sessionId: String,
    val title: String,
    val startsAt: Instant,
    val endsAt: Instant,
    val speakerNames: List<String>,
    val opens: Boolean,
)

data class HomeVenue(
    val name: String,
    val address: String,
    val directions: String?,
    val mapUrl: String?,
    val wifi: HomeWifi?,
)

data class HomeWifi(
    val network: String,
    val password: String,
)

data class HomeHost(
    val name: String,
    val description: String?,
    val logoUrl: String,
    val websiteUrl: String?,
)
