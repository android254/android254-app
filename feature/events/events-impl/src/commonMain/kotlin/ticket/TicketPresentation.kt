package ke.kotlinke.android254.feature.events.impl.ticket

import ke.kotlinke.android254.core.domain.attendance.EntryType
import ke.kotlinke.android254.core.domain.time.formatEatClockTime
import ke.kotlinke.android254.core.domain.time.toEatDateTime
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.events.impl.month
import ke.kotlinke.android254.feature.events.impl.weekday
import kotlinx.datetime.isoDayNumber
import org.jetbrains.compose.resources.StringResource
import kotlin.time.Instant

internal fun ticketDay(startsAt: Instant): String {
    val date = startsAt.toEatDateTime().date
    return "${weekday(date.dayOfWeek.isoDayNumber)} ${date.day} ${month(date.month)}"
}

internal fun ticketDateLine(startsAt: Instant): String = "${ticketDay(startsAt)}, ${startsAt.formatEatClockTime()}"

internal fun ticketDetailLine(
    title: String,
    startsAt: Instant,
): String = "$title · ${ticketDateLine(startsAt)}"

internal fun entryTypeLabel(entryType: EntryType): StringResource =
    when (entryType) {
        EntryType.General -> Android254Strings.TicketEntryGeneral
        EntryType.Speaker -> Android254Strings.TicketEntrySpeaker
        EntryType.Organiser -> Android254Strings.TicketEntryOrganiser
        EntryType.Sponsor -> Android254Strings.TicketEntrySponsor
        EntryType.Volunteer -> Android254Strings.TicketEntryVolunteer
    }
