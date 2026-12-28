package ke.kotlinke.android254.core.platform.calendar

import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.EventLocation
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

internal class IcsCalendarFileBuilderImpl(
    private val clock: Clock,
) : IcsCalendarFileBuilder {
    override fun build(event: Event): String {
        val eventId = event.id.value
        val lines =
            listOf(
                "BEGIN:VCALENDAR",
                "VERSION:2.0",
                "PRODID:-//Android254//Events//EN",
                "CALSCALE:GREGORIAN",
                "METHOD:PUBLISH",
                "BEGIN:VEVENT",
                "UID:$eventId@android254.ke",
                "DTSTAMP:${clock.now().toIcsUtc()}",
                "DTSTART:${event.startsAt.toIcsUtc()}",
                "DTEND:${event.endsAt.toIcsUtc()}",
                "SUMMARY:${event.title.escapeText()}",
                "LOCATION:${event.location.toText().escapeText()}",
                "DESCRIPTION:${event.description.escapeText()}",
                "URL:android254://events/$eventId",
                "END:VEVENT",
                "END:VCALENDAR",
            )
        return lines.joinToString(separator = "") { it.fold() + CRLF }
    }

    private fun EventLocation.toText(): String =
        when (this) {
            is EventLocation.InPerson -> "${venue.name}, ${venue.address}"
            is EventLocation.Online -> "Online"
        }

    private fun Instant.toIcsUtc(): String {
        val dateTime = toLocalDateTime(TimeZone.UTC)
        return buildString {
            append(dateTime.year.pad(4))
            append(dateTime.monthNumber.pad(2))
            append(dateTime.dayOfMonth.pad(2))
            append('T')
            append(dateTime.hour.pad(2))
            append(dateTime.minute.pad(2))
            append(dateTime.second.pad(2))
            append('Z')
        }
    }

    private fun Int.pad(length: Int): String = toString().padStart(length, '0')

    private fun String.escapeText(): String =
        buildString {
            var index = 0
            while (index < this@escapeText.length) {
                val char = this@escapeText[index]
                when (char) {
                    '\\' -> {
                        append("\\\\")
                    }

                    ';' -> {
                        append("\\;")
                    }

                    ',' -> {
                        append("\\,")
                    }

                    '\n' -> {
                        append("\\n")
                    }

                    '\r' -> {
                        append("\\n")
                        if (this@escapeText.getOrNull(index + 1) == '\n') {
                            index++
                        }
                    }

                    else -> {
                        append(char)
                    }
                }
                index++
            }
        }

    private fun String.fold(): String {
        if (utf8Length(this) <= MAX_LINE_OCTETS) {
            return this
        }
        val result = StringBuilder()
        var lineOctets = 0
        var index = 0
        while (index < length) {
            val codePointLength =
                if (this[index].isHighSurrogate() && index + 1 < length) {
                    2
                } else {
                    1
                }
            val piece = substring(index, index + codePointLength)
            val pieceOctets = utf8Length(piece)
            if (lineOctets + pieceOctets > MAX_LINE_OCTETS) {
                result.append(CRLF).append(' ')
                lineOctets = 1
            }
            result.append(piece)
            lineOctets += pieceOctets
            index += codePointLength
        }
        return result.toString()
    }

    private fun utf8Length(text: String): Int = text.encodeToByteArray().size

    private companion object {
        const val CRLF = "\r\n"
        const val MAX_LINE_OCTETS = 75
    }
}
