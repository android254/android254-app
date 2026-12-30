package ke.kotlinke.android254.core.data.attendance

import ke.kotlinke.android254.core.domain.attendance.EntryType
import ke.kotlinke.android254.core.domain.attendance.Rsvp
import ke.kotlinke.android254.core.domain.attendance.RsvpStatus
import ke.kotlinke.android254.core.domain.attendance.Ticket
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.TicketId
import ke.kotlinke.android254.core.local.attendance.MyRsvpEntity
import ke.kotlinke.android254.core.local.attendance.MyTicketEntity
import ke.kotlinke.android254.core.network.attendance.RsvpDto
import ke.kotlinke.android254.core.network.attendance.RsvpStatusDto
import ke.kotlinke.android254.core.network.attendance.TicketDto
import ke.kotlinke.android254.core.network.attendance.EntryType as EntryTypeDto

// DTO → entity. Entities store the domain names (`Going`, `Waitlisted`, `General`), which the read mappers parse back.

/** Maps an RSVP reply to its row. Only a waitlisted RSVP keeps a position. */
internal fun RsvpDto.toEntity(): MyRsvpEntity =
    MyRsvpEntity(
        eventId = eventId,
        status = status.toEntityName(),
        waitlistPosition = (status as? RsvpStatusDto.Waitlisted)?.position,
        updatedAt = updatedAt,
    )

/** Maps a ticket reply to its row. */
internal fun TicketDto.toEntity(): MyTicketEntity =
    MyTicketEntity(
        id = id,
        eventId = eventId,
        attendeeName = attendeeName,
        entryType = entryType.toDomain().name,
        hall = hall,
        floor = floor,
        qrPayload = qrPayload,
        shortCode = shortCode,
        checkedInAt = checkedInAt,
    )

internal fun MyRsvpEntity.toDomain(): Rsvp = Rsvp(eventId = EventId(eventId), status = toStatus(), updatedAt = updatedAt)

internal fun MyTicketEntity.toDomain(): Ticket =
    Ticket(
        id = TicketId(id),
        eventId = EventId(eventId),
        attendeeName = attendeeName,
        entryType = EntryType.valueOf(entryType),
        hall = hall,
        floor = floor,
        qrPayload = qrPayload,
        shortCode = shortCode,
        checkedInAt = checkedInAt,
    )

private fun RsvpStatusDto.toEntityName(): String =
    when (this) {
        RsvpStatusDto.NotResponded -> "NotResponded"
        RsvpStatusDto.Going -> "Going"
        is RsvpStatusDto.Waitlisted -> "Waitlisted"
        RsvpStatusDto.Cancelled -> "Cancelled"
    }

private fun MyRsvpEntity.toStatus(): RsvpStatus =
    when (status) {
        "NotResponded" -> RsvpStatus.NotResponded
        "Going" -> RsvpStatus.Going
        "Waitlisted" -> RsvpStatus.Waitlisted(requireNotNull(waitlistPosition) { "A waitlisted RSVP has a position" })
        "Cancelled" -> RsvpStatus.Cancelled
        else -> error("Unknown RSVP status $status")
    }

internal fun EntryTypeDto.toDomain(): EntryType =
    when (this) {
        EntryTypeDto.GENERAL -> EntryType.General
        EntryTypeDto.SPEAKER -> EntryType.Speaker
        EntryTypeDto.ORGANISER -> EntryType.Organiser
        EntryTypeDto.SPONSOR -> EntryType.Sponsor
        EntryTypeDto.VOLUNTEER -> EntryType.Volunteer
    }
