package ke.kotlinke.android254.core.testing.fakes

import androidx.paging.testing.asSnapshot
import ke.kotlinke.android254.core.domain.attendance.CheckInResult
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.conditions.ViewerRole
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class FakeCheckInRepositoryTest {
    @Test
    fun `the first check-in of a ticket is CheckedIn and the second is AlreadyCheckedIn`() =
        runTest {
            val repository = FakeCheckInRepository(FakeSession())

            val first = repository.checkIn(Fixtures.meetup.id, Fixtures.meTicket.shortCode).valueOrFail()
            val second = repository.checkIn(Fixtures.meetup.id, Fixtures.meTicket.shortCode).valueOrFail()

            assertIs<CheckInResult.CheckedIn>(first)
            assertIs<CheckInResult.AlreadyCheckedIn>(second)
        }

    @Test
    fun `a ticket can also be checked in by its QR payload`() =
        runTest {
            val repository = FakeCheckInRepository(FakeSession())

            val result = repository.checkIn(Fixtures.meetup.id, Fixtures.meTicket.qrPayload).valueOrFail()

            assertEquals(Fixtures.meTicket.attendeeName, (result as CheckInResult.CheckedIn).attendeeName)
        }

    @Test
    fun `an unknown code is NotOnList`() =
        runTest {
            val repository = FakeCheckInRepository(FakeSession())

            assertEquals(
                DomainResult.Success(CheckInResult.NotOnList(scannedCode = "ZZZZZZ")),
                repository.checkIn(Fixtures.meetup.id, "ZZZZZZ"),
            )
        }

    @Test
    fun `a malformed code fails with Validation`() =
        runTest {
            val repository = FakeCheckInRepository(FakeSession())

            val result = repository.checkIn(Fixtures.meetup.id, "zz")

            assertIs<DomainError.Validation>((result as DomainResult.Failure).error)
        }

    @Test
    fun `observeSummary counts the check-in`() =
        runTest {
            val repository = FakeCheckInRepository(FakeSession())
            repository.checkIn(Fixtures.meetup.id, Fixtures.meTicket.shortCode)

            val summary = repository.observeSummary(Fixtures.meetup.id).first().valueOrFail()

            assertEquals(1, summary.checkedIn)
        }

    @Test
    fun `observeSummary fails with Forbidden for a non-organiser`() =
        runTest {
            val repository = FakeCheckInRepository(FakeSession(AuthDomain.SignedIn(Fixtures.brian.id)))

            assertEquals(
                DomainResult.Failure(DomainError.Forbidden),
                repository.observeSummary(Fixtures.meetup.id).first(),
            )
        }

    @Test
    fun `undoLastCheckIn returns that check-in and then Conflict`() =
        runTest {
            val repository = FakeCheckInRepository(FakeSession())
            val checkedIn = repository.checkIn(Fixtures.meetup.id, Fixtures.meTicket.shortCode)

            val undone = repository.undoLastCheckIn(Fixtures.meetup.id)
            val again = repository.undoLastCheckIn(Fixtures.meetup.id)

            assertEquals(checkedIn, undone)
            assertIs<DomainError.Conflict>((again as DomainResult.Failure).error)
        }

    @Test
    fun `a non-organiser gets Forbidden`() =
        runTest {
            val repository = FakeCheckInRepository(FakeSession(AuthDomain.SignedIn(Fixtures.brian.id)))

            assertEquals(
                DomainResult.Failure(DomainError.Forbidden),
                repository.checkIn(Fixtures.meetup.id, Fixtures.meTicket.shortCode),
            )
        }

    @Test
    fun `viewing as a member gets Forbidden`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(viewerRole = ViewerRole.Member))
            val repository = FakeCheckInRepository(FakeSession(), conditions = conditions)

            assertEquals(
                DomainResult.Failure(DomainError.Forbidden),
                repository.checkIn(Fixtures.meetup.id, Fixtures.meTicket.shortCode),
            )
            assertEquals(DomainResult.Failure(DomainError.Forbidden), repository.observeSummary(Fixtures.meetup.id).first())
        }

    @Test
    fun `a guest gets Unauthorized`() =
        runTest {
            val repository = FakeCheckInRepository(FakeSession(AuthDomain.Guest))

            assertEquals(
                DomainResult.Failure(DomainError.Unauthorized),
                repository.checkIn(Fixtures.meetup.id, Fixtures.meTicket.shortCode),
            )
        }

    @Test
    fun `an online event gets Conflict`() =
        runTest {
            val repository = FakeCheckInRepository(FakeSession())

            val result = repository.checkIn(Fixtures.onlineEvent.id, Fixtures.meTicket.shortCode)

            assertIs<DomainError.Conflict>((result as DomainResult.Failure).error)
        }

    @Test
    fun `observeRecentCheckIns lists the newest check-in first`() =
        runTest {
            val repository = FakeCheckInRepository(FakeSession())
            repository.checkIn(Fixtures.meetup.id, Fixtures.meTicket.shortCode)
            repository.checkIn(Fixtures.meetup.id, Fixtures.brianTicket.shortCode)

            val names =
                repository.observeRecentCheckIns(Fixtures.meetup.id).asSnapshot().map {
                    (it as CheckInResult.CheckedIn).attendeeName
                }

            assertEquals(listOf(Fixtures.brian.displayName, Fixtures.me.displayName), names)
        }

    @Test
    fun `observeSummary fails with the read failure while one is set`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(readFailure = DomainError.Network))
            val repository = FakeCheckInRepository(FakeSession(), conditions = conditions)

            assertEquals(
                DomainResult.Failure(DomainError.Network),
                repository.observeSummary(Fixtures.meetup.id).first(),
            )
        }

    @Test
    fun `checkIn fails with the write failure and checks nobody in`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.Network))
            val repository = FakeCheckInRepository(FakeSession(), conditions = conditions)

            assertEquals(
                DomainResult.Failure(DomainError.Network),
                repository.checkIn(Fixtures.meetup.id, Fixtures.meTicket.shortCode),
            )
            assertEquals(
                0,
                repository
                    .observeSummary(Fixtures.meetup.id)
                    .first()
                    .valueOrFail()
                    .checkedIn,
            )
        }

    @Test
    fun `checkIn fails with Network while offline and checks nobody in`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(offline = true))
            val repository = FakeCheckInRepository(FakeSession(), conditions = conditions)

            assertEquals(
                DomainResult.Failure(DomainError.Network),
                repository.checkIn(Fixtures.meetup.id, Fixtures.meTicket.shortCode),
            )
            assertEquals(
                0,
                repository
                    .observeSummary(Fixtures.meetup.id)
                    .first()
                    .valueOrFail()
                    .checkedIn,
            )
        }

    @Test
    fun `observeRecentCheckIns pages through the check-ins at page size one`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(pageSize = 1))
            val repository = FakeCheckInRepository(FakeSession(), conditions = conditions)
            repository.checkIn(Fixtures.meetup.id, Fixtures.meTicket.shortCode)
            repository.checkIn(Fixtures.meetup.id, Fixtures.brianTicket.shortCode)

            val names =
                repository.observeRecentCheckIns(Fixtures.meetup.id).asSnapshot { scrollTo(1) }.map {
                    (it as CheckInResult.CheckedIn).attendeeName
                }

            assertEquals(listOf(Fixtures.brian.displayName, Fixtures.me.displayName), names)
        }

    @Test
    fun `a check-in shows on the viewer's ticket until it is undone`() =
        runTest {
            val times = FakeCheckInTimes()
            val door = FakeCheckInRepository(FakeSession(), checkInTimes = times)
            val rsvps = FakeRsvpRepository(FakeSession(), checkInTimes = times)

            val checkedIn = door.checkIn(Fixtures.meetup.id, Fixtures.meTicket.shortCode).valueOrFail() as CheckInResult.CheckedIn
            val scanned = rsvps.observeTicket(Fixtures.meetup.id).first().valueOrFail()
            door.undoLastCheckIn(Fixtures.meetup.id)
            val undone = rsvps.observeTicket(Fixtures.meetup.id).first().valueOrFail()

            assertEquals(checkedIn.at, scanned.checkedInAt)
            assertEquals(null, undone.checkedInAt)
        }

    private fun <T> DomainResult<T>.valueOrFail(): T = (this as? DomainResult.Success)?.value ?: error("Expected Success but was $this")
}
