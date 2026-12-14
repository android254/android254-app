package ke.kotlinke.android254.feature.events.impl.session

import ke.kotlinke.android254.core.domain.events.SessionFormat
import ke.kotlinke.android254.core.domain.events.models.SessionResourceDomain
import ke.kotlinke.android254.core.domain.events.models.SessionResourceKindDomain
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.rules.Phase
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class SessionDetailPresentationTest {
    @Test
    fun `cancelled wins over every phase`() {
        assertEquals(SessionBadge.Cancelled, sessionBadge(Phase.Live, eventCancelled = true))
        assertEquals(SessionBadge.Cancelled, sessionBadge(Phase.Cancelled, eventCancelled = false))
    }

    @Test
    fun `badge follows the phase`() {
        assertEquals(SessionBadge.Upcoming, sessionBadge(Phase.Upcoming, eventCancelled = false))
        assertEquals(SessionBadge.Live, sessionBadge(Phase.Live, eventCancelled = false))
        assertEquals(SessionBadge.Ended, sessionBadge(Phase.Ended, eventCancelled = false))
    }

    @Test
    fun `numbering skips a break between two talks`() {
        val sessions = listOf(Fixtures.onDeviceTalk, Fixtures.teaBreak, Fixtures.openingTalk).sortedBy { it.startsAt }
        val talks = sessions.filter { it.format != SessionFormat.Break }
        assertEquals(1, sessionNumber(talks[0].id, sessions.reversed()))
        assertEquals(2, sessionNumber(talks[1].id, sessions))
        assertNull(sessionNumber(Fixtures.teaBreak.id, sessions))
        assertNull(sessionNumber(SessionId("missing"), sessions))
    }

    @Test
    fun `numbering breaks start ties by id`() {
        val a = Fixtures.openingTalk.copy(id = SessionId("a"))
        val b = Fixtures.openingTalk.copy(id = SessionId("b"))
        assertEquals(1, sessionNumber(a.id, listOf(b, a)))
        assertEquals(2, sessionNumber(b.id, listOf(b, a)))
    }

    @Test
    fun `range shows one period when both ends share it`() {
        val range = sessionTimeRange(Instant.parse("2027-01-23T06:45:00Z"), Instant.parse("2027-01-23T07:30:00Z"))
        assertEquals("9:45 – 10:30 AM EAT", range)
    }

    @Test
    fun `range across noon shows both periods`() {
        val range = sessionTimeRange(Instant.parse("2027-01-23T08:45:00Z"), Instant.parse("2027-01-23T09:30:00Z"))
        assertEquals("11:45 AM – 12:30 PM EAT", range)
    }

    @Test
    fun `ready count ignores missing and blank urls`() {
        val resources =
            listOf(
                SessionResourceDomain(SessionResourceKindDomain.Slides, "https://x.test/a", null),
                SessionResourceDomain(SessionResourceKindDomain.DemoRepo, " ", null),
                SessionResourceDomain(SessionResourceKindDomain.Recording, null, null),
            )
        assertEquals(1, readyCount(resources))
        assertEquals(0, readyCount(emptyList()))
    }

    @Test
    fun `share text includes the room`() {
        assertEquals(
            "Compose previews that earn their place · Sat, 23 Jan 2027, 9:15 AM EAT · Hall A · Android254",
            sessionShareText(Fixtures.openingTalk),
        )
    }

    @Test
    fun `share text drops a missing or blank room`() {
        val expected = "Compose previews that earn their place · Sat, 23 Jan 2027, 9:15 AM EAT · Android254"
        assertEquals(expected, sessionShareText(Fixtures.openingTalk.copy(room = null)))
        assertEquals(expected, sessionShareText(Fixtures.openingTalk.copy(room = "  ")))
    }
}
