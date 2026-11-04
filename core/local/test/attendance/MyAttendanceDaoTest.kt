package ke.kotlinke.android254.core.local.attendance

import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.local.support.RobolectricTests
import ke.kotlinke.android254.core.local.support.inMemoryDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class MyAttendanceDaoTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private val dao = database.myAttendanceDao()

    private val rsvp =
        MyRsvpEntity(
            eventId = "event-1",
            status = "Going",
            waitlistPosition = null,
            updatedAt = Instant.fromEpochMilliseconds(1_774_000_000_000L),
        )

    private val ticket =
        MyTicketEntity(
            id = "ticket-1",
            eventId = "event-1",
            attendeeName = "Ada Lovelace",
            entryType = "Speaker",
            hall = "Hall A",
            floor = "2",
            qrPayload = "android254://ticket/ticket-1",
            shortCode = "AB12CD",
        )

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun upsertedRsvpReadsBackEqual() =
        runTest {
            dao.upsertRsvp(rsvp)

            assertEquals(rsvp, dao.observeRsvp(rsvp.eventId).first())
        }

    @Test
    fun upsertedTicketReadsBackEqual() =
        runTest {
            dao.upsertTicket(ticket)

            assertEquals(ticket, dao.observeTicket(ticket.eventId).first())
        }

    @Test
    fun reissuedTicketReplacesOldTicketForSameEvent() =
        runTest {
            dao.upsertTicket(ticket)

            val reissued = ticket.copy(id = "ticket-2", shortCode = "EF34GH")
            dao.upsertTicket(reissued)

            assertEquals(reissued, dao.observeTicket(ticket.eventId).first())
        }

    @Test
    fun deleteTicketRemovesOnlyThatEventsTicket() =
        runTest {
            val otherTicket = ticket.copy(id = "ticket-9", eventId = "event-2", shortCode = "ZZ99YY")
            dao.upsertTicket(ticket)
            dao.upsertTicket(otherTicket)
            dao.upsertRsvp(rsvp)

            dao.deleteTicket(ticket.eventId)

            assertNull(dao.observeTicket(ticket.eventId).first())
            assertEquals(otherTicket, dao.observeTicket(otherTicket.eventId).first())
            assertEquals(rsvp, dao.observeRsvp(rsvp.eventId).first())
        }

    @Test
    fun absentEventEmitsNullForRsvpAndTicket() =
        runTest {
            assertNull(dao.observeRsvp("unknown").first())
            assertNull(dao.observeTicket("unknown").first())
        }

    @Test
    fun secondRsvpReplacesStatusAndWaitlistPosition() =
        runTest {
            dao.upsertRsvp(rsvp)

            val waitlisted = rsvp.copy(status = "Waitlisted", waitlistPosition = 3)
            dao.upsertRsvp(waitlisted)

            assertEquals(waitlisted, dao.observeRsvp(rsvp.eventId).first())
        }

    @Test
    fun clearMineEmptiesRsvpAndTicket() =
        runTest {
            dao.upsertRsvp(rsvp)
            dao.upsertTicket(ticket)

            dao.clearMine()

            assertNull(dao.observeRsvp(rsvp.eventId).first())
            assertNull(dao.observeTicket(ticket.eventId).first())
        }
}
