package ke.kotlinke.android254.core.data.attendance

import ke.kotlinke.android254.core.data.support.RobolectricTests
import ke.kotlinke.android254.core.data.support.inMemoryDatabase
import ke.kotlinke.android254.core.domain.attendance.EntryType
import ke.kotlinke.android254.core.domain.attendance.Rsvp
import ke.kotlinke.android254.core.domain.attendance.RsvpStatus
import ke.kotlinke.android254.core.domain.attendance.Ticket
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.TicketId
import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.network.attendance.RsvpDto
import ke.kotlinke.android254.core.network.attendance.RsvpStatusDto
import ke.kotlinke.android254.core.network.attendance.TicketDto
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import ke.kotlinke.android254.core.network.attendance.EntryType as EntryTypeDto

class AttendanceMappersTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private val attendanceDao = database.myAttendanceDao()
    private val updatedAt = Instant.parse("2027-01-10T09:12:00Z")

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun everyRsvpStatusSurvivesARoomRoundTrip() =
        runTest {
            val cases =
                listOf(
                    RsvpStatusDto.NotResponded to RsvpStatus.NotResponded,
                    RsvpStatusDto.Going to RsvpStatus.Going,
                    RsvpStatusDto.Waitlisted(position = 3) to RsvpStatus.Waitlisted(position = 3),
                    RsvpStatusDto.Cancelled to RsvpStatus.Cancelled,
                )
            cases.forEachIndexed { index, (dtoStatus, expectedStatus) ->
                val eventId = "evt_$index"
                attendanceDao.upsertRsvp(RsvpDto(eventId, dtoStatus, updatedAt).toEntity())

                val stored = attendanceDao.observeRsvp(eventId).first()?.toDomain()

                assertEquals(Rsvp(EventId(eventId), expectedStatus, updatedAt), stored)
            }
        }

    @Test
    fun ticketWithHallAndFloorSurvivesARoomRoundTrip() =
        runTest {
            val ticket = ticketDto(hall = "Hall A", floor = "2")

            attendanceDao.upsertTicket(ticket.toEntity())

            assertEquals(domainTicket(hall = "Hall A", floor = "2"), attendanceDao.observeTicket(ticket.eventId).first()?.toDomain())
        }

    @Test
    fun ticketWithoutHallAndFloorSurvivesARoomRoundTrip() =
        runTest {
            val ticket = ticketDto(hall = null, floor = null)

            attendanceDao.upsertTicket(ticket.toEntity())

            assertEquals(domainTicket(hall = null, floor = null), attendanceDao.observeTicket(ticket.eventId).first()?.toDomain())
        }

    @Test
    fun ticketCheckInTimeSurvivesARoomRoundTrip() =
        runTest {
            val checkedInAt = Instant.parse("2027-01-23T06:41:00Z")
            val ticket = ticketDto(hall = null, floor = null).copy(checkedInAt = checkedInAt)

            attendanceDao.upsertTicket(ticket.toEntity())

            assertEquals(
                domainTicket(hall = null, floor = null).copy(checkedInAt = checkedInAt),
                attendanceDao.observeTicket(ticket.eventId).first()?.toDomain(),
            )
        }

    private fun ticketDto(
        hall: String?,
        floor: String?,
    ) = TicketDto(
        id = "tkt_9981",
        eventId = "evt_2701",
        attendeeName = "Zawadi Otieno",
        entryType = EntryTypeDto.GENERAL,
        hall = hall,
        floor = floor,
        qrPayload = "A254:tkt_9981:sig_3f9a",
        shortCode = "AB12CD",
    )

    private fun domainTicket(
        hall: String?,
        floor: String?,
    ) = Ticket(
        id = TicketId("tkt_9981"),
        eventId = EventId("evt_2701"),
        attendeeName = "Zawadi Otieno",
        entryType = EntryType.General,
        hall = hall,
        floor = floor,
        qrPayload = "A254:tkt_9981:sig_3f9a",
        shortCode = "AB12CD",
    )
}
