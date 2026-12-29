package ke.kotlinke.android254.core.data.attendance

import ke.kotlinke.android254.core.domain.attendance.CheckInResult
import ke.kotlinke.android254.core.domain.attendance.CheckInSummary
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.network.attendance.CheckInCodeDto
import ke.kotlinke.android254.core.network.attendance.CheckInResultDto
import ke.kotlinke.android254.core.network.attendance.CheckInSummaryDto

// DTO → domain for check-in replies, and the code a door scan or typed entry becomes on the wire.

/** Maps a check-in reply, whichever case it is, to its domain outcome. */
internal fun CheckInResultDto.toDomain(): CheckInResult =
    when (this) {
        is CheckInResultDto.CheckedIn -> {
            CheckInResult.CheckedIn(
                attendeeName = attendeeName,
                entryType = entryType.toDomain(),
                at = at,
                attendeeAvatarUrl = attendeeAvatarUrl,
            )
        }

        is CheckInResultDto.AlreadyCheckedIn -> {
            CheckInResult.AlreadyCheckedIn(
                attendeeName = attendeeName,
                firstCheckedInAt = firstCheckedInAt,
                attendeeAvatarUrl = attendeeAvatarUrl,
            )
        }

        is CheckInResultDto.NotOnList -> {
            CheckInResult.NotOnList(scannedCode = scannedCode)
        }
    }

/** Maps a summary reply to the domain summary. A `null` capacity stays `null`, meaning the event has no limit. */
internal fun CheckInSummaryDto.toDomain(): CheckInSummary = CheckInSummary(eventId = EventId(eventId), checkedIn = checkedIn, capacity = capacity)

/**
 * Picks the wire code for a scanned or typed value: six uppercase letters or digits is a short code, anything else is
 * a QR payload.
 */
internal fun String.toCheckInCodeDto(): CheckInCodeDto =
    if (SHORT_CODE.matches(this)) {
        CheckInCodeDto.ShortCode(value = this)
    } else {
        CheckInCodeDto.QrPayload(value = this)
    }

internal fun String.toTicketCode(): String = substringAfterLast('-').takeIf { SHORT_CODE.matches(it) } ?: this

private val SHORT_CODE = Regex("[A-Z0-9]{6}")
