package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.attendance.RsvpStatus
import ke.kotlinke.android254.core.domain.repository.AuthState
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FakeRsvpRepositoryTest {
    @Test
    fun `rsvp makes the observed RSVP going`() =
        runTest {
            val repository = FakeRsvpRepository(FakeSession())

            repository.rsvp(Fixtures.openEvent.id)

            assertEquals(RsvpStatus.Going, repository.observeRsvp(Fixtures.openEvent.id).first().status)
        }

    @Test
    fun `cancelRsvp makes the observed RSVP cancelled`() =
        runTest {
            val repository = FakeRsvpRepository(FakeSession())

            repository.cancelRsvp(Fixtures.meetup.id)

            assertEquals(RsvpStatus.Cancelled, repository.observeRsvp(Fixtures.meetup.id).first().status)
        }

    @Test
    fun `rsvp fails with Unauthorized for a guest`() =
        runTest {
            val repository = FakeRsvpRepository(FakeSession(AuthState.Guest))

            assertEquals(
                DomainResult.Failure(DomainError.Unauthorized),
                repository.rsvp(Fixtures.openEvent.id),
            )
        }

    @Test
    fun `rsvp fails with Conflict when the viewer is already going`() =
        runTest {
            val repository = FakeRsvpRepository(FakeSession())

            assertEquals(
                DomainResult.Failure(DomainError.Conflict(reason = "The viewer has already RSVP'd")),
                repository.rsvp(Fixtures.meetup.id),
            )
        }

    @Test
    fun `rsvp fails with Validation for a cancelled event`() =
        runTest {
            val repository = FakeRsvpRepository(FakeSession())

            assertEquals(
                DomainResult.Failure(DomainError.Validation(field = null, reason = "The event is cancelled")),
                repository.rsvp(Fixtures.cancelledEvent.id),
            )
        }

    @Test
    fun `rsvp succeeds again after the viewer cancelled`() =
        runTest {
            val repository = FakeRsvpRepository(FakeSession())
            repository.cancelRsvp(Fixtures.meetup.id)

            repository.rsvp(Fixtures.meetup.id)

            assertEquals(RsvpStatus.Going, repository.observeRsvp(Fixtures.meetup.id).first().status)
        }

    @Test
    fun `observeTicket issues a ticket once the viewer RSVPs to an in-person event`() =
        runTest {
            val repository = FakeRsvpRepository(FakeSession())

            repository.rsvp(Fixtures.openEvent.id)

            val ticket = (repository.observeTicket(Fixtures.openEvent.id).first() as DomainResult.Success).value
            assertEquals(Fixtures.openEvent.id, ticket.eventId)
            assertEquals(Fixtures.me.displayName, ticket.attendeeName)
            assertTrue(Regex("[A-Z0-9]{6}").matches(ticket.shortCode))
        }

    @Test
    fun `observeTicket emits the ticket for an in-person event the viewer is going to`() =
        runTest {
            val repository = FakeRsvpRepository(FakeSession())

            assertEquals(DomainResult.Success(Fixtures.meTicket), repository.observeTicket(Fixtures.meetup.id).first())
        }

    @Test
    fun `observeTicket fails with NotFound for an online event after an RSVP`() =
        runTest {
            val repository = FakeRsvpRepository(FakeSession())

            repository.rsvp(Fixtures.onlineEvent.id)

            assertEquals(
                DomainResult.Failure(DomainError.NotFound),
                repository.observeTicket(Fixtures.onlineEvent.id).first(),
            )
        }

    @Test
    fun `observeRsvp emits NotResponded and observeTicket fails while a read failure is set`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(readFailure = DomainError.Network))
            val repository = FakeRsvpRepository(FakeSession(), conditions = conditions)

            assertEquals(RsvpStatus.NotResponded, repository.observeRsvp(Fixtures.meetup.id).first().status)
            assertEquals(
                DomainResult.Failure(DomainError.Network),
                repository.observeTicket(Fixtures.meetup.id).first(),
            )
        }

    @Test
    fun `rsvp fails with the write failure and leaves the RSVP unchanged`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.Forbidden))
            val repository = FakeRsvpRepository(FakeSession(), conditions = conditions)

            assertEquals(DomainResult.Failure(DomainError.Forbidden), repository.rsvp(Fixtures.openEvent.id))
            assertEquals(RsvpStatus.NotResponded, repository.observeRsvp(Fixtures.openEvent.id).first().status)
        }

    @Test
    fun `rsvp fails with Network while offline and leaves the RSVP unchanged`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(offline = true))
            val repository = FakeRsvpRepository(FakeSession(), conditions = conditions)

            assertEquals(DomainResult.Failure(DomainError.Network), repository.rsvp(Fixtures.openEvent.id))
            assertEquals(RsvpStatus.NotResponded, repository.observeRsvp(Fixtures.openEvent.id).first().status)
        }
}
