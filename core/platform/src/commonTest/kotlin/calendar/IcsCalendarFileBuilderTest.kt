package ke.kotlinke.android254.core.platform.calendar

import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class IcsCalendarFileBuilderTest {
    private val clock =
        object : Clock {
            override fun now(): Instant = Instant.parse("2026-12-03T08:15:30Z")
        }
    private val builder = IcsCalendarFileBuilderImpl(clock)

    private fun eatEvent(
        id: String = "event-nairobi-2027-01",
        title: String = "Nairobi meetup",
        description: String = "A talk",
    ): Event =
        Fixtures.fullEvent.copy(
            id = EventId(id),
            title = title,
            description = description,
            startsAt = Instant.parse("2027-01-16T06:00:00Z"),
            endsAt = Instant.parse("2027-01-16T09:30:00Z"),
            doorsOpenAt = Instant.parse("2027-01-16T05:30:00Z"),
        )

    private fun lines(text: String): List<String> = text.removeSuffix("\r\n").split("\r\n")

    @Test
    fun `the document is a calendar holding one event`() {
        val text = builder.build(eatEvent())

        assertEquals(
            listOf(
                "BEGIN:VCALENDAR",
                "VERSION:2.0",
                "PRODID:-//Android254//Events//EN",
                "CALSCALE:GREGORIAN",
                "METHOD:PUBLISH",
                "BEGIN:VEVENT",
            ),
            lines(text).take(6),
        )
        assertEquals(listOf("END:VEVENT", "END:VCALENDAR"), lines(text).takeLast(2))
    }

    @Test
    fun `an event at 09 00 EAT starts at 06 00 UTC`() {
        val text = lines(builder.build(eatEvent()))

        assertTrue("DTSTART:20270116T060000Z" in text)
        assertTrue("DTEND:20270116T093000Z" in text)
        assertTrue("DTSTAMP:20261203T081530Z" in text)
    }

    @Test
    fun `the UID and URL carry the event id`() {
        val text = lines(builder.build(eatEvent(id = "event-abc")))

        assertTrue("UID:event-abc@android254.ke" in text)
        assertTrue("URL:android254://events/event-abc" in text)
    }

    @Test
    fun `special characters in the summary and description are escaped`() {
        val text =
            lines(
                builder.build(
                    eatEvent(title = "Kotlin, Compose; and \\ more", description = "Line one\nLine two, three"),
                ),
            )

        assertTrue("SUMMARY:Kotlin\\, Compose\\; and \\\\ more" in text)
        assertTrue("DESCRIPTION:Line one\\nLine two\\, three" in text)
    }

    @Test
    fun `an in person event shows the venue name and address`() {
        val text = lines(builder.build(eatEvent()).replace("\r\n ", ""))

        assertTrue("LOCATION:Kilimani Community Hall\\, Kilimani\\, Nairobi" in text)
    }

    @Test
    fun `an online event has the location Online`() {
        val text = lines(builder.build(Fixtures.onlineEvent))

        assertTrue("LOCATION:Online" in text)
    }

    @Test
    fun `every line ends in CRLF and long lines are folded within 75 octets`() {
        val text = builder.build(eatEvent(description = "Wordy description, with commas. ".repeat(20)))

        assertTrue(text.endsWith("\r\n"))
        assertEquals(text.count { it == '\n' }, text.count { it == '\r' })
        assertTrue(text.split("\r\n").dropLast(1).all { it.encodeToByteArray().size <= 75 })
        assertTrue(text.split("\r\n").any { it.startsWith(" ") })
    }

    @Test
    fun `unfolding a long description returns the escaped value`() {
        val description = "Wordy description. ".repeat(20).trim()
        val text = builder.build(eatEvent(description = description))

        val unfolded = text.replace("\r\n ", "")

        assertTrue("DESCRIPTION:$description" in unfolded.split("\r\n"))
    }

    @Test
    fun `folding multi-byte text never splits a character and unfolds to the original`() {
        val description = "Karibu 🎉 Nairobi ũ ñ 🇰🇪 ".repeat(15).trim()
        val text = builder.build(eatEvent(description = description))

        val lines = text.split("\r\n").dropLast(1)

        assertTrue(lines.all { it.encodeToByteArray().size <= 75 })
        assertTrue(lines.any { it.startsWith(" ") })
        assertTrue("DESCRIPTION:$description" in text.replace("\r\n ", "").split("\r\n"))
    }
}
